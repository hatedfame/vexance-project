package wtf.vexance.helpers.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.Rotation;
import wtf.vexance.combat.RotationUtil;
import wtf.vexance.combat.rotation.RotationManager;

public final class RotationHelper {
    public static final float minPitch = -89.0F;
    public static final float maxPitch = 89.0F;
    public static final float bodyHeightFraction = 0.6F;

    private RotationHelper() {
    }

    public static float normalizeYaw(float yaw) {
        return MathHelper.wrapDegrees(yaw);
    }

    public static float clampPitch(float pitch) {
        return MathHelper.clamp(pitch, minPitch, maxPitch);
    }

    public static float shortestDelta(float from, float to) {
        return MathHelper.wrapDegrees(to - from);
    }

    public static float limitStep(float delta, float maxStep) {
        return MathHelper.clamp(delta, -Math.abs(maxStep), Math.abs(maxStep));
    }

    public static float angularDistance(float yaw, float pitch, float targetYaw,
        float targetPitch) {
        return (float) Math.hypot(shortestDelta(yaw, targetYaw), targetPitch - pitch);
    }

    public static Rotation lookingAt(Vec3d from, Vec3d to) {
        return Rotation.lookingAt(from, to);
    }

    public static Rotation to(Vec3d point) {
        return RotationUtil.calculateAngle(point);
    }

    public static Rotation toEntity(LivingEntity entity) {
        return toEntity(entity, bodyHeightFraction);
    }

    public static Rotation toEntity(LivingEntity entity, float heightFraction) {
        return to(aimPoint(entity.getBoundingBox(), heightFraction));
    }

    public static Vec3d aimPoint(Box box, float heightFraction) {
        return new Vec3d((box.minX + box.maxX) * 0.5D,
            box.minY + (box.maxY - box.minY) * MathHelper.clamp(heightFraction, 0.0F, 1.0F),
            (box.minZ + box.maxZ) * 0.5D);
    }

    public static float fovTo(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || entity == null) {
            return Float.MAX_VALUE;
        }

        Vec3d toTarget = aimPoint(entity.getBoundingBox(), bodyHeightFraction)
            .subtract(client.player.getEyePos());
        double length = toTarget.length();

        if (length <= 1.0E-6D) {
            return 0.0F;
        }

        Vec3d view = Vec3d.fromPolar(client.player.getPitch(), client.player.getYaw());
        float alignment = MathHelper.clamp(
            (float) (toTarget.dotProduct(view) / length), -1.0F, 1.0F);
        return (float) Math.toDegrees(Math.acos(alignment));
    }

    public static boolean isLookingAt(Entity entity, float fieldOfView) {
        return fovTo(entity) <= fieldOfView;
    }

    public static void set(float yaw, float pitch) {
        RotationManager.get().set(normalizeYaw(yaw), clampPitch(pitch));
    }

    public static void stepToward(float targetYaw, float targetPitch, float maxStep) {
        RotationManager manager = RotationManager.get();
        set(manager.getYaw() + limitStep(shortestDelta(manager.getYaw(), targetYaw), maxStep),
            manager.getPitch() + limitStep(targetPitch - manager.getPitch(), maxStep));
    }

    public static float applyGcd(float target, float previous) {
        return Rotation.applyGCD(target, previous);
    }
}
