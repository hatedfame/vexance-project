package wtf.vexance.modules.impl.combat;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.Rotation;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.combat.RotationUtil;
import wtf.vexance.combat.TargetLock;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class AimAssist extends Module {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final float pitchStepRatio = 0.6F;
    private static final float mouseBreakDegrees = 1.5F;
    private static final float lockFovScale = 2.0F;
    private static final float bodyHeightFraction = 0.6F;
    private static final long frameGuardNanos = 8_000_000L;
    private static final int reactionFrames = 5;

    private final Setting horizontalAssist;
    private final Setting verticalAssist;
    private final Setting rotationSpeed;
    private final Setting smoothness;
    private final Setting fieldOfView;
    private final Setting aimRange;
    private final Setting playersOnly;
    private final Setting cursorAim;

    private final TargetLock targetLock = new TargetLock(120, 32.0D);
    private LivingEntity lockedTarget;
    private int reactionLeft;
    private float lastAppliedYaw;
    private float lastAppliedPitch;
    private long lastFrameNanos;
    private boolean hasApplied;
    private float frameDelta = 0.016F;

    public AimAssist() {
        super(0, "AimAssist", "Плавно подводит камеру к цели, пока включён", 0xE45D, false,
            Setting.slider("Помощь по горизонтали", 0.0F, 100.0F, 1.0F, 90.0F, "%"),
            Setting.slider("Помощь по вертикали", 0.0F, 100.0F, 1.0F, 70.0F, "%"),
            Setting.slider("Скорость", 2.0F, 30.0F, 1.0F, 10.0F, ""),
            Setting.slider("Плавность", 0.05F, 1.0F, 0.05F, 0.25F, ""),
            Setting.slider("FOV", 10.0F, 180.0F, 1.0F, 90.0F, ""),
            Setting.slider("Дальность", 1.0F, 6.0F, 0.5F, 4.5F, "блоков"),
            Setting.check("Только игроки", false),
            Setting.check("Курсорная наводка", false));

        horizontalAssist = settings.get(0);
        verticalAssist = settings.get(1);
        rotationSpeed = settings.get(2);
        smoothness = settings.get(3);
        fieldOfView = settings.get(4);
        aimRange = settings.get(5);
        playersOnly = settings.get(6);
        cursorAim = settings.get(7);
    }

    public boolean isCursorAim() {
        return cursorAim.checked;
    }

    public LivingEntity currentTarget() {
        if (!enabled || lockedTarget == null || !lockedTarget.isAlive()) {
            return null;
        }

        return lockedTarget;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled) {
            targetLock.clear();
            lockedTarget = null;
            hasApplied = false;
            lastFrameNanos = 0L;
        }
    }

    @Override
    public void preTick(MinecraftClient client) {
        if (System.nanoTime() - lastFrameNanos > 40_000_000L) {
            frameAssist();
        }
    }

    public void frameAssist() {
        if (!enabled || mc.player == null || mc.world == null) {
            targetLock.clear();
            lockedTarget = null;
            lastFrameNanos = 0L;
            return;
        }

        long now = System.nanoTime();

        if (now - lastFrameNanos < frameGuardNanos) {
            return;
        }

        float delta = lastFrameNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;
        this.frameDelta = delta;

        LivingEntity previous = lockedTarget;
        lockedTarget = targetLock.update(lockedTarget, this::isValidTarget, this::findTarget);

        if (lockedTarget != null && lockedTarget != previous) {
            reactionLeft = reactionFrames;
            lastAppliedYaw = mc.player.getYaw();
            lastAppliedPitch = mc.player.getPitch();
            hasApplied = false;
        }

        if (lockedTarget == null) {
            return;
        }

        if (reactionLeft > 0) {
            reactionLeft--;
            return;
        }

        Rotation aim = RotationUtil.calculateAngle(aimPoint(lockedTarget));
        boolean silentRotation = cursorAim.checked;
        RotationManager rotationManager = RotationManager.get();
        float yaw = silentRotation ? rotationManager.getYaw() : mc.player.getYaw();
        float pitch = silentRotation ? rotationManager.getPitch() : mc.player.getPitch();
        float deltaYaw = MathHelper.wrapDegrees(aim.getYaw() - yaw);
        float deltaPitch = aim.getPitch() - pitch;

        if (Math.abs(deltaYaw) < 0.02F && Math.abs(deltaPitch) < 0.02F) {
            return;
        }

        float response = 4.0F + 30.0F * (1.0F - smoothness.number);
        float pull = 1.0F - (float) Math.exp(-response * delta);
        float mouseScale = playerMovedMouse() ? 0.5F : 1.0F;
        float maxStep = rotationSpeed.number * 20.0F * delta;
        float stepYaw = MathHelper.clamp(
            deltaYaw * pull * horizontalAssist.number / 100.0F * mouseScale,
            -maxStep, maxStep);
        float stepPitch = MathHelper.clamp(
            deltaPitch * pull * verticalAssist.number / 100.0F * mouseScale,
            -maxStep * pitchStepRatio, maxStep * pitchStepRatio);

        if (Math.abs(stepYaw) < 1.0E-4F && Math.abs(stepPitch) < 1.0E-4F) {
            return;
        }

        applyToCamera(yaw + stepYaw, MathHelper.clamp(pitch + stepPitch, -89.0F, 89.0F));
    }

    private void applyToCamera(float yaw, float pitch) {
        if (cursorAim.checked) {
            RotationManager.get().set(yaw, pitch);
        } else {
            float smooth = Math.max(0.08F, Math.min(1.0F, smoothness.number));
            float maxYaw = Math.max(1.0F, rotationSpeed.number * 35.0F * frameDelta);
            float maxPitch = maxYaw * pitchStepRatio;
            float curYaw = mc.player.getYaw();
            float curPitch = mc.player.getPitch();
            float stepYaw = MathHelper.clamp(MathHelper.wrapDegrees(yaw - curYaw) * smooth, -maxYaw, maxYaw);
            float stepPitch = MathHelper.clamp((pitch - curPitch) * smooth, -maxPitch, maxPitch);
            float nextYaw = curYaw + stepYaw;
            float nextPitch = MathHelper.clamp(curPitch + stepPitch, -89.0F, 89.0F);
            mc.player.setYaw(nextYaw);
            mc.player.lastYaw = nextYaw;
            mc.player.setPitch(nextPitch);
            mc.player.lastPitch = nextPitch;
            yaw = nextYaw;
            pitch = nextPitch;
        }

        lastAppliedYaw = yaw;
        lastAppliedPitch = pitch;
        hasApplied = true;
    }

    private Vec3d aimPoint(LivingEntity target) {
        Box box = target.getBoundingBox();
        double height = box.maxY - box.minY;
        return new Vec3d((box.minX + box.maxX) * 0.5D,
            box.minY + height * bodyHeightFraction, (box.minZ + box.maxZ) * 0.5D);
    }

    private boolean playerMovedMouse() {
        if (!hasApplied) {
            return false;
        }

        float yaw = Math.abs(MathHelper.wrapDegrees(mc.player.getYaw() - lastAppliedYaw));
        float pitch = Math.abs(mc.player.getPitch() - lastAppliedPitch);
        return yaw + pitch > mouseBreakDegrees;
    }

    private float angleTo(LivingEntity entity) {
        Vec3d eyePosition = mc.player.getEyePos();
        Vec3d viewDirection = Vec3d.fromPolar(mc.player.getPitch(), mc.player.getYaw());
        Vec3d toTarget = aimPoint(entity).subtract(eyePosition);
        double distance = toTarget.length();

        if (distance <= 0.0) {
            return 0.0F;
        }

        float alignment = MathHelper.clamp(
            (float) (toTarget.dotProduct(viewDirection) / distance), -1.0F, 1.0F);
        return (float) Math.toDegrees(Math.acos(alignment));
    }

    private LivingEntity findTarget() {
        LivingEntity bestTarget = null;
        float bestAngle = Float.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;
        List<LivingEntity> candidates = mc.world.getEntitiesByClass(LivingEntity.class,
            mc.player.getBoundingBox().expand(aimRange.number), this::isValidTarget);

        for (LivingEntity entity : candidates) {
            float angle = angleTo(entity);

            if (angle > fieldOfView.number || !mc.player.canSee(entity)) {
                continue;
            }

            double distance = mc.player.distanceTo(entity);

            if (angle < bestAngle || (angle == bestAngle && distance < bestDistance)) {
                bestTarget = entity;
                bestAngle = angle;
                bestDistance = distance;
            }
        }

        return bestTarget;
    }

    private boolean isValidTarget(LivingEntity entity) {
        if (entity == null || entity == mc.player || !entity.isAlive()) {
            return false;
        }

        if (playersOnly.checked && !(entity instanceof PlayerEntity)) {
            return false;
        }

        if (mc.player.distanceTo(entity) > aimRange.number) {
            return false;
        }

        return angleTo(entity) <= fieldOfView.number * lockFovScale;
    }
}
