package wtf.vexance.combat.neuro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class NeuroTargetTracker {
    private int targetId = Integer.MIN_VALUE;
    private boolean primed;
    private boolean hasVelocity;
    private double previousX;
    private double previousY;
    private double previousZ;
    private float previousVelocityX;
    private float previousVelocityY;
    private float previousVelocityZ;
    private float previousTargetYaw;
    private float previousTargetPitch;

    public void reset() {
        this.targetId = Integer.MIN_VALUE;
        this.primed = false;
        this.hasVelocity = false;
    }

    public NeuroSnapshot sample(ClientPlayerEntity player, LivingEntity target, float yaw,
        float pitch, float ticksSinceAttack) {
        Vec3d eye = player.getEyePos();
        Box box = target.getBoundingBox();
        Vec3d center = box.getCenter();
        Vec3d offset = center.subtract(eye);
        float targetYaw = yawTo(offset);
        float targetPitch = pitchTo(offset);
        float yawError = MathHelper.wrapDegrees(targetYaw - yaw);
        float pitchError = targetPitch - pitch;

        boolean sameTarget = this.primed && target.getId() == this.targetId;
        float velocityX = 0.0F;
        float velocityY = 0.0F;
        float velocityZ = 0.0F;
        float accelerationX = 0.0F;
        float accelerationY = 0.0F;
        float accelerationZ = 0.0F;
        float targetYawRate = 0.0F;
        float targetPitchRate = 0.0F;

        if (sameTarget) {
            velocityX = (float) (target.getX() - this.previousX);
            velocityY = (float) (target.getY() - this.previousY);
            velocityZ = (float) (target.getZ() - this.previousZ);

            if (this.hasVelocity) {
                accelerationX = velocityX - this.previousVelocityX;
                accelerationY = velocityY - this.previousVelocityY;
                accelerationZ = velocityZ - this.previousVelocityZ;
            }

            targetYawRate = MathHelper.wrapDegrees(targetYaw - this.previousTargetYaw);
            targetPitchRate = targetPitch - this.previousTargetPitch;
        }

        this.targetId = target.getId();
        this.primed = true;
        this.hasVelocity = sameTarget;
        this.previousX = target.getX();
        this.previousY = target.getY();
        this.previousZ = target.getZ();
        this.previousVelocityX = velocityX;
        this.previousVelocityY = velocityY;
        this.previousVelocityZ = velocityZ;
        this.previousTargetYaw = targetYaw;
        this.previousTargetPitch = targetPitch;

        Vec3d playerVelocity = player.getVelocity();
        return new NeuroSnapshot(
            (float) distanceToBox(eye, box),
            yawError,
            pitchError,
            targetYawRate,
            targetPitchRate,
            (float) Math.hypot(velocityX, velocityZ),
            velocityY,
            (float) Math.hypot(accelerationX, accelerationZ),
            accelerationY,
            (float) Math.hypot(playerVelocity.x, playerVelocity.z),
            (float) playerVelocity.y,
            (float) player.fallDistance,
            MathHelper.clamp(player.getAttackCooldownProgress(0.0F), 0.0F, 1.0F),
            ticksSinceAttack,
            player.isOnGround(),
            player.isSprinting(),
            player.isTouchingWater() || player.isInLava(),
            jumpPressed(),
            target.getHealth(),
            target.hurtTime
        );
    }

    public static float yawTo(Vec3d offset) {
        return (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0D);
    }

    public static float pitchTo(Vec3d offset) {
        return (float) MathHelper.wrapDegrees(
            Math.toDegrees(-Math.atan2(offset.y, Math.hypot(offset.x, offset.z))));
    }

    public static double distanceToBox(Vec3d eye, Box box) {
        double dx = Math.max(Math.max(box.minX - eye.x, 0.0D), eye.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - eye.y, 0.0D), eye.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - eye.z, 0.0D), eye.z - box.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean jumpPressed() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.options != null && client.options.jumpKey.isPressed();
    }
}
