package wtf.vexance.modules.impl.combat;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.RaycastUtil;
import wtf.vexance.combat.Rotation;
import wtf.vexance.combat.RotationUtil;
import wtf.vexance.combat.TargetLock;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.helpers.combat.ReachHelper;
import wtf.vexance.helpers.combat.TargetHelper;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.player.MissDetector;
import wtf.vexance.ui.Modules;

public final class ElytraTarget extends Module {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private static final String modeLegit = "Legit";
    private static final String modeRage = "Rage";

    private static final int modeSetting = 0;
    private static final int speedSetting = 1;
    private static final int distanceSetting = 2;
    private static final int fireworksSetting = 3;
    private static final int smoothnessSetting = 4;
    private static final int targetDistanceSetting = 5;
    private static final int saveModeSetting = 6;
    private static final int minHealthSetting = 7;
    private static final int disableOnDeathSetting = 8;

    private static final int handIdle = 0;
    private static final int handEquip = 1;
    private static final int handUse = 2;
    private static final int handRestore = 3;

    private static final float attackCooldownGate = 0.9F;
    private static final float legitStepMinimum = 6.0F;
    private static final float legitStepMaximum = 15.0F;
    private static final float rageStepMinimum = 35.0F;
    private static final float rageStepMaximum = 45.0F;
    private static final float legitPitchRatio = 0.45F;
    private static final float ragePitchRatio = 0.7F;
    private static final float legitAimTolerance = 7.0F;
    private static final float rageAimTolerance = 4.0F;
    private static final float fireworkAimFieldOfView = 32.0F;
    private static final float fireworkDistanceMargin = 1.5F;
    private static final float escapePitch = -12.0F;
    private static final float maximumPitch = 89.0F;
    private static final float rotationRampTicks = 8.0F;
    private static final double targetMemoryRange = 50.0D;
    private static final int targetMemoryTicks = 80;
    private static final int aimShiftMinimumTicks = 8;
    private static final int aimShiftMaximumTicks = 28;
    private static final int closeFireworkCooldownTicks = 15;
    private static final int mediumFireworkCooldownTicks = 6;
    private static final int farFireworkCooldownTicks = 4;
    private static final long lostTargetReturnMilliseconds = 220L;
    private static final long disablingReturnMilliseconds = 380L;

    private final Setting mode;
    private final Setting speed;
    private final Setting distance;
    private final Setting fireworks;
    private final Setting smoothness;
    private final Setting targetDistance;
    private final Setting saveMode;
    private final Setting minHealth;
    private final Setting disableOnDeath;

    private final TargetLock targetLock = new TargetLock(targetMemoryTicks, targetMemoryRange);
    private LivingEntity target;

    private float aimOffsetX;
    private float aimOffsetY;
    private float aimOffsetZ;
    private float jitterYaw;
    private float jitterPitch;
    private int aimShiftTicks;
    private int reactionTicks;
    private int aimTicks;
    private int attackReadyAge;
    private int fireworkReadyAge;
    private int lastTargetId = -1;

    private int handStage = handIdle;
    private int handTimer;
    private int fireworkSlot = -1;
    private int weaponSlot = -1;
    private int restoreSlot = -1;

    private boolean flightControlled;
    private boolean wasActive;

    public ElytraTarget() {
        super(0, "ElytraTarget", "Держит цель в прицеле на элитрах и подлетает к ней", 0xE277, false,
            Setting.choice("Режим", modeLegit, modeLegit, modeRage),
            Setting.slider("Скорость", 1.0F, 10.0F, 0.5F, 6.0F, ""),
            Setting.slider("Дистанция", 1.0F, 6.0F, 0.5F, 3.0F, "блоков"),
            Setting.check("Фейерверки", true),
            Setting.slider("Плавность", 0.05F, 1.0F, 0.05F, 0.5F, ""),
            Setting.slider("Дистанция цели", 5.0F, 50.0F, 1.0F, 32.0F, "блоков"),
            Setting.check("Save Mode", true),
            Setting.slider("Мин HP", 1.0F, 20.0F, 0.5F, 8.0F, "hp"),
            Setting.check("Выключать при смерти", true));

        settings.get(7).visibleWhen(() -> settings.get(saveModeSetting).checked);

        mode = settings.get(modeSetting);
        speed = settings.get(speedSetting);
        distance = settings.get(distanceSetting);
        fireworks = settings.get(fireworksSetting);
        smoothness = settings.get(smoothnessSetting);
        targetDistance = settings.get(targetDistanceSetting);
        saveMode = settings.get(saveModeSetting);
        minHealth = settings.get(minHealthSetting);
        disableOnDeath = settings.get(disableOnDeathSetting);
    }

    public static boolean correctsFlight() {
        return Modules.elytraTarget instanceof ElytraTarget module
            && module.enabled && module.flightControlled;
    }

    @Override
    public void preTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        boolean usable = enabled && player != null && client.world != null
            && client.interactionManager != null && client.currentScreen == null
            && player.isGliding();

        if (!usable) {
            stopControl(true);
            return;
        }

        if (disableOnDeath.checked && (player.isDead() || player.getHealth() <= 0.0F)) {
            enabled = false;
            stopControl(true);
            return;
        }

        target = targetLock.update(target, this::isValidTarget, this::findTarget);

        if (target == null) {
            stopControl(false);
            return;
        }

        if (target.getId() != lastTargetId) {
            beginTarget(player);
        }

        wasActive = true;
        rotateToTarget(player);
        flightControlled = true;

        if (handStage != handIdle) {
            advanceHandState(client, player);
            return;
        }

        boolean retreating = isRetreating(player);

        if (shouldUseFirework(player, retreating)) {
            beginFireworkSequence(client, player);
            return;
        }

        if (!retreating) {
            tryAttack(player);
        }
    }

    private void rotateToTarget(ClientPlayerEntity player) {
        RotationManager rotationManager = RotationManager.get();

        if (isRetreating(player)) {
            float escapeYaw = horizontalTargetYaw(target) + 180.0F;
            float step = isLegit() ? legitStep() : rageStep();
            rotationManager.setSmooth(escapeYaw, escapePitch, 0.3F, step, step * legitPitchRatio,
                true);
            aimTicks++;
            return;
        }

        if (reactionTicks > 0) {
            reactionTicks--;
            rotationManager.setSmooth(rotationManager.getYaw(), rotationManager.getPitch(),
                1.0F, 0.0F, 0.0F, false);
            return;
        }

        updateAimOffset(player);
        Rotation desired = RotationUtil.calculateAngle(aimPoint());
        float yawTarget = desired.getYaw() + updateJitterYaw();
        float pitchTarget = MathHelper.clamp(desired.getPitch() + updateJitterPitch(),
            -maximumPitch, maximumPitch);

        boolean legit = isLegit();
        float gain = legit
            ? (0.22F + (1.0F - smoothness.number) * 0.28F) * rotationRamp()
            : 0.7F * rotationRamp();
        float yawStep = legit ? legitStep() : rageStep();
        float pitchRatio = legit ? legitPitchRatio : ragePitchRatio;

        rotationManager.setSmooth(yawTarget, pitchTarget, MathHelper.clamp(gain, 0.05F, 1.0F),
            yawStep, yawStep * pitchRatio, true);
        aimTicks++;
    }

    private float rotationRamp() {
        return MathHelper.clamp(aimTicks / rotationRampTicks, 0.3F, 1.0F);
    }

    private float legitStep() {
        float base = MathHelper.lerp(smoothness.number, legitStepMaximum, legitStepMinimum);
        float speedFactor = 0.7F + MathHelper.clamp(speed.number / 10.0F, 0.0F, 1.0F) * 0.6F;
        return MathHelper.clamp(base * speedFactor, legitStepMinimum, legitStepMaximum);
    }

    private float rageStep() {
        float base = MathHelper.lerp(smoothness.number, rageStepMaximum, rageStepMinimum);
        float speedFactor = 0.75F + MathHelper.clamp(speed.number / 10.0F, 0.0F, 1.0F) * 0.5F;
        return MathHelper.clamp(base * speedFactor, rageStepMinimum, rageStepMaximum);
    }

    private float updateJitterYaw() {
        jitterYaw = jitterYaw * 0.55F + nextGaussian() * 0.06F;
        return MathHelper.clamp(jitterYaw, -0.25F, 0.25F);
    }

    private float updateJitterPitch() {
        jitterPitch = jitterPitch * 0.55F + nextGaussian() * 0.04F;
        return MathHelper.clamp(jitterPitch, -0.18F, 0.18F);
    }

    private void beginTarget(ClientPlayerEntity player) {
        lastTargetId = target.getId();
        reactionTicks = isLegit() ? 2 + randomInt(5) : 0;
        aimTicks = 0;
        aimShiftTicks = 0;
        jitterYaw = 0.0F;
        jitterPitch = 0.0F;
        updateAimOffset(player);
    }

    private void stopControl(boolean disabling) {
        if (flightControlled || wasActive) {
            RotationManager rotationManager = RotationManager.get();

            if (rotationManager.isControlling() && !rotationManager.isResetting()) {
                rotationManager.smoothReturn(disabling
                    ? disablingReturnMilliseconds : lostTargetReturnMilliseconds, disabling);
            } else if (!rotationManager.isControlling()) {
                rotationManager.stopRotation();
            }
        }

        if (disabling) {
            targetLock.clear();
            lastTargetId = -1;
            reactionTicks = 0;
            aimTicks = 0;
        }

        flightControlled = false;
        wasActive = false;
        target = null;

        if (handStage != handIdle) {
            restoreSelectedSlot(mc);
        }
    }

    private void tryAttack(ClientPlayerEntity player) {
        if (!canAttack(player)) {
            return;
        }

        ensureWeapon(mc, player);
        performAttack(player);
        attackReadyAge = player.age + (isLegit() ? 2 + randomInt(4) : 1);
    }

    private boolean canAttack(ClientPlayerEntity player) {
        if (player.age < attackReadyAge || player.isUsingItem()) {
            return false;
        }

        if (!ReachHelper.canAttack(target) || ReachHelper.distanceTo(target) > distance.number) {
            return false;
        }

        if (!TargetHelper.canSee(target)) {
            return false;
        }

        if (player.getAttackCooldownProgress(0.5F) < attackCooldownGate) {
            return false;
        }

        RotationManager rotationManager = RotationManager.get();

        if (!rotationManager.isControlling() || rotationManager.isResetting()) {
            return false;
        }

        if (!aimedAtTarget(isLegit() ? legitAimTolerance : rageAimTolerance)) {
            return false;
        }

        return RaycastUtil.rayTraceEntity(rotationManager.getYaw(), rotationManager.getPitch(),
            (float) ReachHelper.attackReach(), target, true);
    }

    private boolean aimedAtTarget(float tolerance) {
        Rotation desired = RotationUtil.calculateAngle(aimPoint());
        return angleError(desired) <= tolerance;
    }

    private float angleError(Rotation desired) {
        RotationManager rotationManager = RotationManager.get();
        float yawError = Math.abs(MathHelper.wrapDegrees(
            desired.getYaw() - rotationManager.getYaw()));
        float pitchError = Math.abs(desired.getPitch() - rotationManager.getPitch());
        return (float) Math.hypot(yawError, pitchError);
    }

    private void performAttack(ClientPlayerEntity player) {
        mc.interactionManager.attackEntity(player, target);
        MissDetector.attack(target);
        player.swingHand(Hand.MAIN_HAND);
        player.resetTicksSinceLastAttack();
        RotationManager.get().markHit();
    }

    private void ensureWeapon(MinecraftClient client, ClientPlayerEntity player) {
        int slot = findWeaponSlot(player);

        if (slot >= 0) {
            selectSlot(client, player, slot);
        }
    }

    private boolean shouldUseFirework(ClientPlayerEntity player, boolean escaping) {
        if (!fireworks.checked || target == null || !player.isGliding()) {
            return false;
        }

        if (player.age < fireworkReadyAge || player.isUsingItem()) {
            return false;
        }

        if (player.getItemCooldownManager().isCoolingDown(new ItemStack(Items.FIREWORK_ROCKET))) {
            return false;
        }

        if (findFireworkSlot(player) < 0) {
            return false;
        }

        double targetDistanceValue = player.distanceTo(target);

        if (!escaping) {
            if (targetDistanceValue <= distance.number + fireworkDistanceMargin) {
                return false;
            }

            if (!aimedAtHorizon(horizontalTargetYaw(target), fireworkAimFieldOfView)) {
                return false;
            }
        }

        return true;
    }

    private boolean aimedAtHorizon(float desiredYaw, float tolerance) {
        RotationManager rotationManager = RotationManager.get();

        if (!rotationManager.isControlling() || rotationManager.isResetting()) {
            return false;
        }

        return Math.abs(MathHelper.wrapDegrees(desiredYaw - rotationManager.getYaw()))
            <= tolerance;
    }

    private void beginFireworkSequence(MinecraftClient client, ClientPlayerEntity player) {
        fireworkSlot = findFireworkSlot(player);

        if (fireworkSlot < 0) {
            return;
        }

        weaponSlot = findWeaponSlot(player);
        restoreSlot = player.getInventory().getSelectedSlot();
        selectSlot(client, player, fireworkSlot);
        handStage = handEquip;
        handTimer = 1 + randomInt(2);
    }

    private void advanceHandState(MinecraftClient client, ClientPlayerEntity player) {
        if (handTimer > 0) {
            handTimer--;
            return;
        }

        switch (handStage) {
            case handEquip -> {
                if (!player.getInventory().getStack(fireworkSlot).isOf(Items.FIREWORK_ROCKET)) {
                    handStage = handRestore;
                    handTimer = 0;
                    return;
                }

                selectSlot(client, player, fireworkSlot);
                useFirework(client, player);
                handStage = handUse;
                handTimer = 1 + randomInt(2);
            }
            case handUse -> {
                selectSlot(client, player, weaponSlot >= 0 ? weaponSlot : restoreSlot);
                handStage = handRestore;
                handTimer = 1 + randomInt(2);
            }
            case handRestore -> {
                handStage = handIdle;
                double remaining = target == null
                    ? targetMemoryRange : player.distanceTo(target);
                fireworkReadyAge = player.age + fireworkCooldownTicks(remaining);
                attackReadyAge = player.age + 2 + randomInt(4);
            }
            default -> handStage = handIdle;
        }
    }

    private int fireworkCooldownTicks(double targetDistanceValue) {
        if (targetDistanceValue > 24.0D) {
            return farFireworkCooldownTicks + randomInt(2);
        }

        if (targetDistanceValue > 12.0D) {
            return mediumFireworkCooldownTicks + randomInt(2);
        }

        return closeFireworkCooldownTicks + randomInt(4);
    }

    private void useFirework(MinecraftClient client, ClientPlayerEntity player) {
        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
    }

    private void restoreSelectedSlot(MinecraftClient client) {
        if (client.player != null && restoreSlot >= 0) {
            selectSlot(client, client.player, restoreSlot);
        }

        handStage = handIdle;
        handTimer = 0;
        fireworkSlot = -1;
        weaponSlot = -1;
        restoreSlot = -1;
    }

    private void selectSlot(MinecraftClient client, ClientPlayerEntity player, int slot) {
        if (slot < 0 || slot >= PlayerInventory.HOTBAR_SIZE
            || player.getInventory().getSelectedSlot() == slot) {
            return;
        }

        player.getInventory().setSelectedSlot(slot);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }

    private void updateAimOffset(ClientPlayerEntity player) {
        if (aimShiftTicks > 0) {
            aimShiftTicks--;
            return;
        }

        aimShiftTicks = aimShiftMinimumTicks
            + randomInt(aimShiftMaximumTicks - aimShiftMinimumTicks + 1);

        Box box = target.getBoundingBox();
        float halfWidth = (float) (box.maxX - box.minX) * 0.5F;
        float height = (float) (box.maxY - box.minY);
        float scale = aimErrorScale(player);

        aimOffsetX = signedSpread(halfWidth * scale);
        aimOffsetZ = signedSpread(halfWidth * scale);
        aimOffsetY = (random(0.3F, 0.7F) - 0.5F) * height * scale;
    }

    private float aimErrorScale(ClientPlayerEntity player) {
        double targetSpeed = target.getVelocity().horizontalLength();
        float distanceFactor = MathHelper.clamp((float) player.distanceTo(target) / 12.0F,
            0.3F, 1.0F);
        float speedFactor = 1.0F + (float) Math.min(1.0D, targetSpeed) * 0.4F;
        return MathHelper.clamp(distanceFactor * speedFactor, 0.3F, 1.0F);
    }

    private float signedSpread(float extent) {
        float magnitude = extent * random(0.2F, 0.8F);
        return randomBoolean() ? magnitude : -magnitude;
    }

    private Vec3d aimPoint() {
        Box box = target.getBoundingBox();
        return new Vec3d(
            (box.minX + box.maxX) * 0.5D + aimOffsetX,
            (box.minY + box.maxY) * 0.5D + aimOffsetY,
            (box.minZ + box.maxZ) * 0.5D + aimOffsetZ);
    }

    private boolean isRetreating(ClientPlayerEntity player) {
        return saveMode.checked && player.getHealth() <= minHealth.number;
    }

    private LivingEntity findTarget() {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        double searchRange = targetDistance.number;
        List<LivingEntity> candidates = mc.world.getEntitiesByClass(LivingEntity.class,
            mc.player.getBoundingBox().expand(searchRange), this::isValidTarget);

        for (LivingEntity entity : candidates) {
            double entityDistance = mc.player.distanceTo(entity);

            if (entityDistance < bestDistance) {
                bestDistance = entityDistance;
                best = entity;
            }
        }

        return best;
    }

    private boolean isValidTarget(LivingEntity entity) {
        double searchRange = targetDistance.number;
        return TargetHelper.isValid(entity)
            && mc.player.squaredDistanceTo(entity) <= searchRange * searchRange;
    }

    private float horizontalTargetYaw(LivingEntity entity) {
        Vec3d delta = entity.getBoundingBox().getCenter().subtract(mc.player.getEyePos());

        if (delta.horizontalLengthSquared() < 1.0E-6D) {
            return mc.player.getYaw();
        }

        return (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0D);
    }

    private boolean isLegit() {
        return modeLegit.equals(mode.selected.get(0));
    }

    private static int findFireworkSlot(ClientPlayerEntity player) {
        return findHotbarItem(player.getInventory(), Items.FIREWORK_ROCKET);
    }

    private static int findWeaponSlot(ClientPlayerEntity player) {
        PlayerInventory inventory = player.getInventory();

        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (inventory.getStack(slot).contains(DataComponentTypes.WEAPON)) {
                return slot;
            }
        }

        return -1;
    }

    private static int findHotbarItem(PlayerInventory inventory, Item item) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (inventory.getStack(slot).isOf(item)) {
                return slot;
            }
        }

        return -1;
    }

    private static float random(float min, float max) {
        return min + ThreadLocalRandom.current().nextFloat() * (max - min);
    }

    private static int randomInt(int bound) {
        return ThreadLocalRandom.current().nextInt(bound);
    }

    private static boolean randomBoolean() {
        return ThreadLocalRandom.current().nextBoolean();
    }

    private static float nextGaussian() {
        return (float) ThreadLocalRandom.current().nextGaussian();
    }
}
