package wtf.vexance.modules.impl.combat;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.FishEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.Vexance;
import wtf.vexance.combat.CombatHelper;
import wtf.vexance.combat.CritBrain;
import wtf.vexance.combat.CritClock;
import wtf.vexance.combat.RaycastUtil;
import wtf.vexance.combat.TargetLock;
import wtf.vexance.combat.Rotation;
import wtf.vexance.combat.RotationUtil;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.helpers.combat.ShardSecretRotationHelper;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.player.MissDetector;

public final class Aura extends Module {
    public static final Aura instance = new Aura();

    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private final Setting rotationMode;
    private final Setting range;
    private final Setting movementCorrection;
    private final Setting players;
    private final Setting mobs;
    private final Setting animals;
    private final Setting throughWalls;
    private final Setting onlyCriticals;
    private final Setting critMode;
    private final Setting attackWhileEating;
    private final Setting sprintReset;
    private final Setting cursorAim;

    private LivingEntity target;

    public LivingEntity getCurrentTarget() {
        return target;
    }
    private LivingEntity previousTarget;
    private final TargetLock targetLock = new TargetLock(140, 40.0D);
    private boolean wasEnabled;
    private int lastAttackTick = -1000;

    private LivingEntity shardTarget;
    private float shardOutputYaw;
    private float shardOutputPitch;
    private float shardSmYawSpeed;
    private float shardSmPitchSpeed;
    private boolean shardReady;
    private int shardTicks;
    private float shardBreath;
    private float shardYaw;
    private float shardPitch;
    private float shardYawVel;
    private float shardPitchVel;
    private float shardJitYaw;
    private float shardJitPitch;
    private float shardDriftX;
    private float shardDriftY;
    private float shardDriftZ;

    private LivingEntity grimTarget;
    private float grimYaw;
    private float grimPitch;
    private float grimAcc;
    private boolean grimBack;
    private boolean grimHit;
    private float grimSlow = 1.0F;
    private float grimOverYaw;
    private float grimOverPitch;

    private final SpookyTimeEngine spookyTimeEngine = new SpookyTimeEngine();
    private LivingEntity spookyTimeLastTarget;
    private ClientPlayerEntity spookyTimeLastPlayer;
    private int spookyTimeLastTick = -1;

    private LivingEntity serverTarget;
    private float serverYaw;
    private float serverPitch;
    private float serverYawSpeed;
    private float serverPitchSpeed;
    private int serverTicks;
    private float serverJitYaw;
    private float serverJitPitch;

    private Aura() {
        super(0, "Aura", "Бьёт цели рядом и держит ротацию под сервер", 0xE64C, false,
            Setting.choice("Ротация", "Обычная", "Обычная", "Плавная", "Shard", "ShardSecret", "Grim",
                "FT/RW", "Нейро", "SpookyTime"),
            Setting.slider("Радиус", 0.1F, 6.0F, 0.05F, 3.0F, ""),
            Setting.check("Коррекция движения", true),
            Setting.check("Игроки", true),
            Setting.check("Мобы", true),
            Setting.check("Животные", false),
            Setting.check("Сквозь стены", false),
            Setting.check("Только криты", true),
            Setting.choice("Режим крита", "Ваниль", "Ваниль", "Пакет", "Прыжок", "Лоу-хоп"),
            Setting.check("Бить во время еды", false),
            Setting.check("Сброс спринта", true),
            Setting.check("Курсорная наводка", false));

        rotationMode = settings.get(0);
        range = settings.get(1);
        movementCorrection = settings.get(2);
        players = settings.get(3);
        mobs = settings.get(4);
        animals = settings.get(5);
        throughWalls = settings.get(6);
        onlyCriticals = settings.get(7);
        critMode = settings.get(8);
        attackWhileEating = settings.get(9);
        sprintReset = settings.get(10);
        cursorAim = settings.get(11);
    }

    public boolean correctsMovement() {
        return enabled && movementCorrection.checked;
    }

    public boolean isCursorAim() {
        return cursorAim.checked;
    }

    public LivingEntity currentTarget() {
        return isValidEntity(target) ? target : null;
    }

    private boolean isValidEntity(LivingEntity entity) {
        return enabled && entity != null && entity.isAlive() && mc.player != null
            && entity != mc.player && entity.squaredDistanceTo(mc.player) < 128.0D * 128.0D;
    }

    @Override
    public void tick(MinecraftClient client) {
        boolean active = enabled;
        boolean justEnabled = active && !wasEnabled;
        boolean justDisabled = !active && wasEnabled;
        wasEnabled = active;

        if (justEnabled) {
            lastAttackTick = -1000;
        }

        if (!active) {
            targetLock.clear();

            if (justDisabled) {
                if (target != null) {
                    releaseTarget(true);
                } else {
                    RotationManager.get().smoothReturn(240L, true);
                }
            }
            target = null;
            previousTarget = null;
            return;
        }

        if (mc.player == null || mc.world == null) {
            target = null;
            previousTarget = null;
            targetLock.clear();
            RotationManager rm = RotationManager.get();
            if (rm.isControlling() && !rm.isResetting()) {
                rm.smoothReturn(200L);
            } else if (!rm.isControlling()) {
                rm.stopRotation();
            }
        }
    }

    @Override
    public void preTick(MinecraftClient client) {
        boolean neuro = Vexance.neuroAuraEnabled
            && "Нейро".equals(rotationMode.selected.get(0));
        NeuroAura.setVisible(enabled && neuro);

        if (!enabled || mc.player == null || mc.world == null) {
            return;
        }

        CritClock.get().update(mc.player);

        target = updateTarget();
        if (target == null) {
            if (previousTarget != null) {
                releaseTarget(false);
            }
            previousTarget = null;
            return;
        }
        previousTarget = target;

        rotateToTarget();

        if (reachDistance(target) > Math.min(range.number, 6.0F)
            || (!attackWhileEating.checked && mc.player.isUsingItem())) {
            return;
        }

        RotationManager rm = RotationManager.get();
        boolean onlyCrits = onlyCriticals.checked;
        float cooldown = mc.player.getAttackCooldownProgress(0.5F);

        if (lastAttackTick > mc.player.age) {
            lastAttackTick = -1000;
        }
        if (mc.player.age - lastAttackTick < 10) {
            return;
        }
        if (rm.ticksSinceHit() < 1) {
            return;
        }

        CritBrain.Mode critKind = CritBrain.modeOf(critMode.selected.get(0));
        CritBrain.Verdict verdict;
        if (critKind == CritBrain.Mode.vanilla) {
            CombatHelper.Plan plan = CombatHelper.plan(target, Math.min(range.number, 6.0F),
                onlyCrits, mc.options.jumpKey.isPressed());
            if (plan.hit == CombatHelper.Hit.wait) {
                return;
            }
            verdict = CritBrain.Verdict.hit;
        } else {
            if (cooldown <= 0.9F) {
                return;
            }
            if (!onlyCrits) {
                verdict = CritBrain.Verdict.hit;
            } else {
                CritBrain.Input input = new CritBrain.Input();
                input.mode = critKind;
                input.strict = onlyCrits;
                input.cooldown = cooldown;
                input.needFall = 0.0F;
                float effRange = Math.min(range.number, 6.0F);
                input.attackReady = mc.player.distanceTo(target) <= effRange;
                input.rangeEdge = false;
                input.canHitWhileUsing = attackWhileEating.checked;
                verdict = CritBrain.evaluate(input);
                if (verdict == CritBrain.Verdict.wait) {
                    return;
                }
                if (verdict == CritBrain.Verdict.jump) {
                    CritBrain.doMotionJump(input.mode);
                    return;
                }
            }
        }

        if (verdict == CritBrain.Verdict.hitPacket) {
            verdict = CritBrain.Verdict.hit;
        }

        float sentYaw = rm.getYaw();
        float sentPitch = rm.getPitch();

        if (!throughWalls.checked && !RaycastUtil.rayTraceEntity(sentYaw, sentPitch,
            Math.min(range.number, 6.0F), target, false)) {
            return;
        }

        if ("ShardSecret".equals(rotationMode.selected.get(0)) && !ShardSecretRotationHelper.isReadyToAttack()) {
            return;
        }

        attack(verdict);
    }

    private void attack(CritBrain.Verdict verdict) {
        boolean wasSprinting = sprintReset.checked && CombatHelper.stopSprint(true);

        mc.interactionManager.attackEntity(mc.player, target);
        MissDetector.attack(target);
        mc.player.swingHand(Hand.MAIN_HAND);
        mc.player.resetTicksSinceLastAttack();
        lastAttackTick = mc.player.age;
        RotationManager.get().markHit();
        grimOnAttack();
        if ("Нейро".equals(rotationMode.selected.get(0))) {
            NeuroAura.onAttackPerformed();
        }
        CombatHelper.resumeSprint(wasSprinting);
    }

    private double reachDistance(LivingEntity entity) {
        if (mc.player == null || entity == null) {
            return Double.MAX_VALUE;
        }
        Vec3d base = entity.getEntityPos();
        double half = entity.getWidth() / 2.0D;
        double yMin = base.y;
        double yMax = base.y + entity.getHeight();
        double eyeY = mc.player.getEyeY();
        double best = Double.MAX_VALUE;
        for (int i = 0; i <= 10; i++) {
            double y = yMin + (yMax - yMin) * (i / 10.0D);
            double xOff = MathHelper.clamp(mc.player.getX() - base.x, -half, half);
            double zOff = MathHelper.clamp(mc.player.getZ() - base.z, -half, half);
            double dx = base.x - mc.player.getX() + xOff;
            double dy = y - eyeY;
            double dz = base.z - mc.player.getZ() + zOff;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < best) {
                best = len;
            }
        }
        return best;
    }

    private void rotateToTarget() {
        Vec3d aimPoint = target.getEntityPos().add(
            0.0D, MathHelper.clamp(target.getHeight() * 0.7D, 0.0D, 2.0D), 0.0D);
        Rotation aim = RotationUtil.calculateAngle(aimPoint);

        float yawTarget = aim.getYaw();
        float pitchTarget = MathHelper.clamp(aim.getPitch(), -90.0F, 90.0F);
        RotationManager rm = RotationManager.get();

        switch (rotationMode.selected.get(0)) {
            case "Обычная" -> rm.set(yawTarget, pitchTarget);
            case "Плавная" -> rm.setSmooth(yawTarget, pitchTarget, 0.8F, 45.0F, 15.0F, true);
            case "Shard" -> shardRotation(target, aimPoint);
            case "ShardSecret" -> shardSecretRotation(aim);
            case "Grim" -> grimRotation(target, aimPoint);
            case "FT/RW" -> serverRotation(target, aimPoint);
            case "Нейро" -> {
                if (Vexance.neuroAuraEnabled) {
                    NeuroAura.step(target);
                } else {
                    rm.set(yawTarget, pitchTarget);
                }
            }
            case "SpookyTime" -> spookyTimeRotation(target, aimPoint);
        }
    }

    private void releaseTarget(boolean disabling) {
        RotationManager rm = RotationManager.get();

        if ("Нейро".equals(rotationMode.selected.get(0))) {
            NeuroAura.reset();
        }

        if (!rm.isControlling()) {
            rm.stopRotation();
            return;
        }
        if (rm.isResetting()) {
            return;
        }
        switch (rotationMode.selected.get(0)) {
            case "Обычная" -> rm.smoothReturn(disabling ? 260L : 140L, disabling);
            case "Плавная" -> rm.smoothReturn(disabling ? 380L : 200L, disabling);
            case "Shard" -> {
                shardReset();
                rm.smoothReturn(disabling ? 420L : 280L, disabling);
            }
            case "ShardSecret" -> {
                ShardSecretRotationHelper.reset();
                rm.smoothReturn(disabling ? 320L : 180L, disabling);
            }
            case "Grim" -> {
                grimReset();
                rm.smoothReturn(disabling ? 700L : 400L, disabling);
            }
            case "FT/RW" -> {
                serverTarget = null;
                rm.smoothReturn(disabling ? 420L : 260L, disabling);
            }
            case "Нейро" -> {
                NeuroAura.reset();
                rm.smoothReturn(disabling ? 380L : 200L, disabling);
            }
            case "SpookyTime" -> {
                spookyTimeReset();
                rm.smoothReturn(disabling ? 380L : 200L, disabling);
            }
        }
    }

    private void shardSecretRotation(Rotation aim) {
        RotationManager rm = RotationManager.get();
        Rotation current = new Rotation(rm.getYaw(), rm.getPitch());
        float cooldown = mc.player.getAttackCooldownProgress(0.5F);
        int ticksToAttack = cooldown >= 0.92F ? 0 : Math.max(1, Math.round((1.0F - cooldown) * 12.0F));
        boolean inRange = reachDistance(target) <= Math.min(range.number, 6.0F);
        Rotation result = ShardSecretRotationHelper.calculate(current, aim, ticksToAttack, inRange);
        rm.set(result.getYaw(), result.getPitch());
    }

    private void serverRotation(LivingEntity entity, Vec3d aimPoint) {
        if (serverTarget != entity) {
            serverTarget = entity;
            serverYaw = mc.player.getYaw();
            serverPitch = mc.player.getPitch();
            serverYawSpeed = 0.0F;
            serverPitchSpeed = 0.0F;
            serverTicks = 0;
            serverJitYaw = 0.0F;
            serverJitPitch = 0.0F;
        }

        serverTicks++;

        Rotation aim = RotationUtil.calculateAngle(aimPoint);
        float aimYaw = aim.getYaw();
        float aimPitch = MathHelper.clamp(aim.getPitch(), -89.0F, 89.0F);
        float yawDelta = Math.abs(MathHelper.wrapDegrees(aimYaw - serverYaw));
        float pitchDelta = Math.abs(aimPitch - serverPitch);

        float yawCap = yawDelta > 90.0F ? 30.0F : yawDelta > 45.0F ? 20.0F
            : yawDelta > 15.0F ? 11.0F : 4.5F;
        float pitchCap = pitchDelta > 30.0F ? 14.0F : pitchDelta > 10.0F ? 7.5F : 3.0F;
        serverYawSpeed += (yawCap - serverYawSpeed) * 0.35F;
        serverPitchSpeed += (pitchCap - serverPitchSpeed) * 0.35F;

        float yawMove = MathHelper.clamp(MathHelper.wrapDegrees(aimYaw - serverYaw) * 0.42F,
            -serverYawSpeed, serverYawSpeed);
        float pitchMove = MathHelper.clamp((aimPitch - serverPitch) * 0.42F,
            -serverPitchSpeed, serverPitchSpeed);

        if (serverTicks <= 2) {
            yawMove *= 0.4F * serverTicks;
            pitchMove *= 0.4F * serverTicks;
        }

        float gcd = Rotation.gcd();

        if (gcd > 1.0E-6F) {
            yawMove = Math.round(yawMove / gcd) * gcd;
            pitchMove = Math.round(pitchMove / gcd) * gcd;
        }

        float slow = Math.max(0.15F, 1.0F - Math.abs(yawMove) / 8.0F);
        serverJitYaw = serverJitYaw * 0.85F + (float) (Math.random() - 0.5F) * gcd * 0.9F * slow;
        serverJitPitch = serverJitPitch * 0.85F
            + (float) (Math.random() - 0.5F) * gcd * 0.6F * slow;
        yawMove += serverJitYaw;
        pitchMove += serverJitPitch;

        if (gcd > 1.0E-6F) {
            yawMove = Math.round(yawMove / gcd) * gcd;
            pitchMove = Math.round(pitchMove / gcd) * gcd;
        }

        serverYaw += yawMove;
        serverPitch = MathHelper.clamp(serverPitch + pitchMove, -89.0F, 89.0F);
        RotationManager.get().set(serverYaw, serverPitch);
    }

    private void shardRotation(LivingEntity entity, Vec3d aimPoint) {
        if (mc.player.isBlocking()) {
            shardOutputYaw = mc.player.getYaw();
            shardOutputPitch = mc.player.getPitch();
            shardReady = false;
            return;
        }
        if (!shardReady || shardTarget != entity) {
            shardTarget = entity;
            shardOutputYaw = mc.player.getYaw();
            shardOutputPitch = mc.player.getPitch();
            shardYaw = shardOutputYaw;
            shardPitch = shardOutputPitch;
            shardYawVel = 0.0F;
            shardPitchVel = 0.0F;
            shardSmYawSpeed = 0.0F;
            shardSmPitchSpeed = 0.0F;
            shardTicks = 0;
            shardReady = true;
        }

        shardTicks++;
        shardBreath = (float) (Math.sin(shardTicks * 0.27) * 0.08 * 0.5);

        shardDriftX = MathHelper.clamp(shardDriftX * 0.9F
            + (float) (Math.random() - 0.5) * 0.16F, -0.33F, 0.33F);
        shardDriftZ = MathHelper.clamp(shardDriftZ * 0.9F
            + (float) (Math.random() - 0.5) * 0.16F, -0.33F, 0.33F);
        shardDriftY = MathHelper.clamp(shardDriftY * 0.94F
            + (float) (Math.random() - 0.5) * 0.02F, -0.06F, 0.06F);
        Rotation rot = RotationUtil.calculateAngle(aimPoint.add(shardDriftX, shardDriftY, shardDriftZ));
        float aimYaw = rot.getYaw();
        float aimPitch = MathHelper.clamp(rot.getPitch(), -90.0F, 90.0F);

        float yawDelta = Math.abs(MathHelper.wrapDegrees(aimYaw - shardOutputYaw));
        float pitchDelta = Math.abs(aimPitch - shardOutputPitch);

        float yawCap = mc.player.isGliding() ? 0.38F : 0.28F;
        if (yawDelta > 90.0F) {
            yawCap += 0.22F;
        } else if (yawDelta > 45.0F) {
            yawCap += 0.13F;
        } else if (yawDelta > 20.0F) {
            yawCap += 0.06F;
        }
        float yawGain;
        if (yawDelta > 60.0F) {
            yawGain = yawCap;
        } else if (yawDelta > 30.0F) {
            yawGain = yawCap * 0.8F;
        } else if (yawDelta > 10.0F) {
            yawGain = yawCap * 0.6F;
        } else {
            yawGain = yawCap * 0.4F;
        }
        shardSmYawSpeed += (yawGain - shardSmYawSpeed) * 0.45F;
        float yawStep = MathHelper.clamp(shardSmYawSpeed, 0.0F, yawCap);

        float pitchCap = mc.player.isGliding() ? 0.24F : 0.18F;
        float pitchGain;
        if (pitchDelta > 15.0F) {
            pitchGain = pitchCap;
        } else if (pitchDelta > 6.0F) {
            pitchGain = pitchCap * 0.6F;
        } else {
            pitchGain = pitchCap * 0.3F;
        }
        shardSmPitchSpeed += (pitchGain - shardSmPitchSpeed) * 0.35F;
        float pitchStep = MathHelper.clamp(shardSmPitchSpeed, 0.0F, pitchCap);

        if (shardTicks <= 3) {
            yawStep *= 0.2F * shardTicks;
            pitchStep *= 0.2F * shardTicks;
        }

        float yawDiff = tanhClamp(MathHelper.wrapDegrees(aimYaw - shardYaw),
            (mc.player.isGliding() ? 150.0F : 120.0F) * (0.9F + (float) Math.random() * 0.2F));
        float pitchDiff = tanhClamp(aimPitch - shardPitch,
            (mc.player.isGliding() ? 24.0F : 18.0F) * (0.9F + (float) Math.random() * 0.2F));

        boolean gate = System.currentTimeMillis() % 500L >= 350L;
        float gateValue = gate ? 0.0F : 1.0F;
        float yawVelTarget = yawDiff * yawStep * (0.95F + shardBreath * 0.4F) * gateValue * 1.4F;
        float pitchVelTarget = pitchDiff * pitchStep * 0.55F * gateValue;

        float yawProximity = Math.abs(yawDiff) < 3.0F ? 0.5F + 0.5F * (Math.abs(yawDiff) / 3.0F) : 1.0F;
        float pitchProximity = Math.abs(pitchDiff) < 3.0F ? 0.5F + 0.5F * (Math.abs(pitchDiff) / 3.0F) : 1.0F;
        float yawPull = (0.25F + (float) Math.random() * 0.08F) * yawProximity;
        float pitchPull = (0.30F + (float) Math.random() * 0.10F) * pitchProximity;
        shardYawVel += (yawVelTarget - shardYawVel) * yawPull;
        shardPitchVel += (pitchVelTarget - shardPitchVel) * pitchPull;

        if (yawDelta < 15.0F && pitchDelta < 10.0F && mc.player.getAttackCooldownProgress(1.0F) > 0.8F) {
            shardYawVel *= 0.75F;
            shardPitchVel *= 0.75F;
            shardYawVel = tanhClamp(shardYawVel, 22.0F);
            shardPitchVel = tanhClamp(shardPitchVel, 11.0F);
        } else {
            shardYawVel = tanhClamp(shardYawVel, 38.0F);
            shardPitchVel = tanhClamp(shardPitchVel, 22.0F);
        }

        shardYaw += shardYawVel;
        shardPitch = MathHelper.clamp(shardPitch + shardPitchVel, -89.0F, 89.0F);

        float gcd = Rotation.gcd();
        float baseGcd = gcd > 0.0F ? gcd : 0.005F;
        float speedYaw = Math.max(0.1F, 1.0F - Math.abs(shardYawVel) / 5.0F);
        float speedPitch = Math.max(0.1F, 1.0F - Math.abs(shardPitchVel) / 2.0F);
        shardJitYaw = shardJitYaw * 0.88F
            + (float) (ThreadLocalRandom.current().nextGaussian() * baseGcd * 0.16 * speedYaw) * 0.12F;
        shardJitPitch = shardJitPitch * 0.88F
            + (float) (ThreadLocalRandom.current().nextGaussian() * baseGcd * 0.12 * speedPitch) * 0.12F;

        float outYaw = shardYaw + shardJitYaw;
        float outPitch = shardPitch + shardJitPitch;
        if (mc.player.getAttackCooldownProgress(1.0F) > 0.85F) {
            outYaw += (Math.random() * 2.0F - 1.0F) * baseGcd * 0.12F;
            outPitch += (Math.random() * 2.0F - 1.0F) * baseGcd * 0.08F;
        }
        outYaw += epochWave((0.4F + (float) Math.random() * 0.1F) * gateValue, false, 19.0F);
        outPitch += epochWave(0.05F * gateValue, false, 32.0F);

        if (gcd > 0.0F) {
            int stepsYaw = Math.round((outYaw - shardOutputYaw) / gcd);
            int pitchLimit = Math.max(1, Math.round(22.0F / gcd));
            int stepsPitch = MathHelper.clamp(Math.round((outPitch - shardOutputPitch) / gcd),
                -pitchLimit, pitchLimit);
            outYaw = shardOutputYaw + stepsYaw * gcd;
            outPitch = shardOutputPitch + stepsPitch * gcd;
        }
        outPitch = MathHelper.clamp(outPitch, -89.0F, 89.0F);
        if (gcd > 0.0F) {
            if (Math.abs(MathHelper.wrapDegrees(shardYaw - outYaw)) > gcd * 4.0F) {
                shardYaw = outYaw;
                shardYawVel *= 0.92F;
            }
            if (Math.abs(shardPitch - outPitch) > gcd * 4.0F) {
                shardPitch = outPitch;
                shardPitchVel *= 0.92F;
            }
        }

        RotationManager.get().set(outYaw, outPitch);
        shardOutputYaw = outYaw;
        shardOutputPitch = outPitch;
    }

    private void shardReset() {
        shardTarget = null;
        shardReady = false;
        shardTicks = 0;
        shardYawVel = 0.0F;
        shardPitchVel = 0.0F;
        shardJitYaw = 0.0F;
        shardJitPitch = 0.0F;
        shardDriftX = 0.0F;
        shardDriftY = 0.0F;
        shardDriftZ = 0.0F;
        if (mc.player != null) {
            shardOutputYaw = mc.player.getYaw();
            shardOutputPitch = mc.player.getPitch();
            shardYaw = shardOutputYaw;
            shardPitch = shardOutputPitch;
        }
    }

    private void grimRotation(LivingEntity entity, Vec3d aimPoint) {
        if (grimTarget != entity) {
            grimTarget = entity;
            grimYaw = mc.player.getYaw();
            grimPitch = mc.player.getPitch();
            grimAcc = 0.0F;
            grimBack = false;
            grimHit = false;
            grimSlow = 1.0F;
            grimOverYaw = 0.0F;
            grimOverPitch = 0.0F;
        }

        Rotation aim = RotationUtil.calculateAngle(aimPoint);
        float aimYaw = aim.getYaw();
        float aimPitch = MathHelper.clamp(aim.getPitch(), -89.0F, 89.0F);

        boolean rayHit = RaycastUtil.rayTraceEntity(grimYaw, grimPitch,
            Math.min(range.number, 6.0F), entity, false);
        float yawDiff = MathHelper.wrapDegrees(aimYaw - grimYaw);
        float pitchDiff = aimPitch - grimPitch;

        boolean ready = mc.player.getAttackCooldownProgress(0.5F) >= 0.65F
            || !mc.player.isOnGround() && mc.player.getVelocity().y < 0.0 && mc.player.fallDistance > 0.0F;
        if (grimHit && ready) {
            grimHit = false;
            grimBack = false;
            grimAcc = 0.0F;
        }

        float slow = boxSlow(entity.getBoundingBox());
        float outYaw;
        float outPitch;
        if (grimHit && !ready) {
            grimAcc = Math.min(grimAcc, 0.0F);
            float gain = Math.max(grimAcc, 0.10F) * slow * 1.2F;
            outYaw = grimYaw + yawDiff * Math.min(gain * 1.8F, 1.0F);
            outPitch = grimPitch + pitchDiff * Math.min(gain * 0.4F, 1.0F);
        } else if (rayHit) {
            float gain = Math.max(grimAcc, 0.12F) * slow * 1.05F;
            outYaw = grimYaw + yawDiff * Math.min(gain * 1.8F, 1.0F);
            outPitch = grimPitch + pitchDiff * Math.min(gain * 0.4F, 1.0F);
        } else {
            if (grimBack) {
                float rate = Math.abs(yawDiff) > 30.0F ? 0.036F : 0.066F;
                if (grimAcc >= -0.1F) {
                    grimAcc -= rate;
                }
                if (grimAcc <= -0.1F) {
                    grimBack = false;
                }
            } else {
                grimAcc += 0.011F + Math.abs(yawDiff) * 0.004F;
                if (grimAcc >= 0.24F || rayHit) {
                    grimBack = true;
                }
            }
            float gain = Math.max(grimAcc, 0.0F) * slow;
            outYaw = grimYaw + yawDiff * Math.min(Math.max(gain * 5.4F, 0.0F), 1.0F);
            outPitch = grimPitch + pitchDiff * Math.min(Math.max(gain * 1.2F, 0.0F), 1.0F);
        }

        if (Math.abs(yawDiff) > 18.0F && Math.abs(grimAcc) > 0.08F) {
            grimOverYaw = Math.signum(yawDiff) * Math.min(Math.abs(yawDiff) * 0.06F, 1.2F) * 0.9F;
            grimOverPitch = Math.signum(pitchDiff) * Math.min(Math.abs(pitchDiff) * 0.04F, 0.8F) * 0.9F;
        } else {
            grimOverYaw *= 0.28F;
            grimOverPitch *= 0.28F;
        }
        outYaw += grimOverYaw;
        outPitch = MathHelper.clamp(outPitch + grimOverPitch, -89.0F, 89.0F);

        outYaw = grimYaw + MathHelper.clamp(MathHelper.wrapDegrees(outYaw - grimYaw), -30.0F, 30.0F);
        outPitch = grimPitch + MathHelper.clamp(outPitch - grimPitch, -12.0F, 12.0F);

        RotationManager.get().set(outYaw, outPitch);
        grimYaw = outYaw;
        grimPitch = outPitch;
    }

    private float boxSlow(Box box) {
        Vec3d eye = mc.player.getEyePos();
        boolean inside = box.expand(-0.3D).contains(eye) || box.expand(0.3D).contains(eye);
        grimSlow += ((inside ? 0.05F : 1.0F) - grimSlow) * (inside ? 1.0F : 0.03F);
        return MathHelper.clamp(grimSlow, 0.05F, 1.0F);
    }

    private void grimOnAttack() {
        grimHit = true;
        grimBack = true;
        grimAcc = -0.04F;
    }

    private void grimReset() {
        grimTarget = null;
        grimHit = false;
        grimBack = false;
        grimAcc = 0.0F;
        grimSlow = 1.0F;
        grimOverYaw = 0.0F;
        grimOverPitch = 0.0F;
        if (mc.player != null) {
            grimYaw = mc.player.getYaw();
            grimPitch = mc.player.getPitch();
        }
    }

    private void spookyTimeRotation(LivingEntity entity, Vec3d aimPoint) {
        ClientPlayerEntity player = mc.player;
        if (player == null || entity == null || !entity.isAlive()) {
            spookyTimeReset();
            return;
        }

        RotationManager rm = RotationManager.get();

        if (spookyTimeLastPlayer == player && spookyTimeLastTick == player.age
            && spookyTimeLastTarget == entity && spookyTimeEngine.isSeeded()) {
            rm.set(spookyTimeEngine.getYaw(), spookyTimeEngine.getPitch());
            return;
        }

        if (spookyTimeLastPlayer != player || spookyTimeLastTarget != entity || !spookyTimeEngine.isSeeded()
            || player.age < spookyTimeLastTick || player.age - spookyTimeLastTick > 2) {
            float startYaw;
            float startPitch;
            if (rm.isControlling() && rm.hasServerAngle()) {
                startYaw = rm.serverYaw();
                startPitch = rm.serverPitch();
            } else if (rm.isControlling()) {
                startYaw = rm.getYaw();
                startPitch = rm.getPitch();
            } else {
                startYaw = player.getYaw();
                startPitch = player.getPitch();
            }
            spookyTimeEngine.seed(startYaw, startPitch);
            spookyTimeLastTarget = entity;
            spookyTimeLastPlayer = player;
        }
        spookyTimeLastTick = player.age;

        if (mc.options != null) {
            spookyTimeEngine.setMouseSensitivity(mc.options.getMouseSensitivity().getValue());
        }

        Vec3d eye = player.getEyePos();
        Box box = entity.getBoundingBox();
        Vec3d targetDelta = new Vec3d(entity.getX() - entity.lastX, entity.getY() - entity.lastY,
            entity.getZ() - entity.lastZ);
        spookyTimeEngine.setMaxDistance(eye.distanceTo(box.getCenter()) + 3.5D);
        boolean attackLikely = mc.attackCooldown <= 0;
        spookyTimeEngine.tickUpdate(eye, box, targetDelta, aimPoint, player.isOnGround(), attackLikely);
        rm.set(spookyTimeEngine.getYaw(), spookyTimeEngine.getPitch());
    }

    private void spookyTimeReset() {
        spookyTimeEngine.reset();
        spookyTimeLastTarget = null;
        spookyTimeLastPlayer = null;
        spookyTimeLastTick = -1;
    }

    private static float tanhClamp(float value, float limit) {
        if (limit <= 0.0F) {
            return 0.0F;
        }
        return limit * (float) Math.tanh(value / limit);
    }

    private static float epochWave(float amplitude, boolean cosine, float period) {
        float phase = (System.currentTimeMillis() % 1000L) / period;
        return (cosine ? (float) Math.cos(phase) : (float) Math.sin(phase)) * amplitude;
    }

    private LivingEntity updateTarget() {
        return targetLock.update(target, this::isValid, this::findTarget);
    }

    private LivingEntity findTarget() {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        List<LivingEntity> candidates = mc.world.getEntitiesByClass(LivingEntity.class,
            mc.player.getBoundingBox().expand(range.number + 0.4F), this::isValid);
        for (LivingEntity entity : candidates) {
            double distance = reachDistance(entity);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    private boolean isValid(LivingEntity entity) {
        if (entity == null || entity == mc.player
            || !entity.isAlive() || entity.getHealth() <= 0.0F) {
            return false;
        }
        if (!(entity instanceof PlayerEntity) && !(entity instanceof HostileEntity)
            && !(entity instanceof PassiveEntity)) {
            return false;
        }
        if (entity instanceof PlayerEntity) {
            if (!players.checked || entity.age < 10) {
                return false;
            }
        } else if ((entity instanceof PassiveEntity || entity instanceof FishEntity)
            && !(entity instanceof HostileEntity)) {
            if (!animals.checked) {
                return false;
            }
        } else if (!mobs.checked) {
            return false;
        }
        return reachDistance(entity) <= range.number + 0.4F;
    }
}
