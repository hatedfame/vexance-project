package wtf.vexance.helpers.combat;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

public final class TargetHelper {
    public static final float defaultBodyHeight = 0.6F;
    private static final float lockFovScale = 2.0F;

    private TargetHelper() {
    }

    public static boolean isValid(LivingEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        return entity != null && client.player != null && client.world != null
            && entity != client.player && !(entity instanceof FakePlayerEntity)
            && entity.isAlive() && !entity.isRemoved()
            && entity.getEntityWorld() == client.world;
    }

    public static boolean isFighter(LivingEntity entity) {
        return entity instanceof PlayerEntity || entity instanceof MobEntity;
    }

    public static List<LivingEntity> around(double range, Predicate<LivingEntity> filter) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return List.of();
        }

        Box area = client.player.getBoundingBox().expand(range);
        return client.world.getEntitiesByClass(LivingEntity.class, area,
            entity -> isValid(entity) && (filter == null || filter.test(entity)));
    }

    public static LivingEntity nearest(double range, Predicate<LivingEntity> filter) {
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (LivingEntity entity : around(range, filter)) {
            double distance = ReachHelper.distanceTo(entity);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entity;
            }
        }

        return nearest;
    }

    public static LivingEntity nearestPlayer(double range) {
        return nearest(range, entity -> entity instanceof PlayerEntity);
    }

    public static LivingEntity bestByAngle(double range, float fieldOfView,
        Predicate<LivingEntity> filter) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player == null) {
            return null;
        }

        LivingEntity best = null;
        float bestAngle = Float.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;

        for (LivingEntity entity : around(range, filter)) {
            if (!canSee(entity)) {
                continue;
            }

            float angle = RotationHelper.fovTo(entity);

            if (angle > fieldOfView) {
                continue;
            }

            double distance = entity.distanceTo(player);

            if (angle < bestAngle || (angle == bestAngle && distance < bestDistance)) {
                best = entity;
                bestAngle = angle;
                bestDistance = distance;
            }
        }

        return best;
    }

    public static LivingEntity resolve(LivingEntity preferred, double nearbyRange) {
        if (isValid(preferred) && isFighter(preferred)) {
            return preferred;
        }

        return nearest(nearbyRange, TargetHelper::isFighter);
    }

    public static Vec3d aimPoint(LivingEntity entity) {
        return aimPoint(entity, defaultBodyHeight);
    }

    public static Vec3d aimPoint(LivingEntity entity, float heightFraction) {
        return RotationHelper.aimPoint(entity.getBoundingBox(), heightFraction);
    }

    public static boolean canSee(Entity entity) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && entity != null && player.canSee(entity);
    }

    public static boolean inRange(Entity entity, double range) {
        return entity != null && ReachHelper.distanceTo(entity) <= range;
    }

    public static boolean inLockFov(LivingEntity entity, float fieldOfView) {
        return RotationHelper.fovTo(entity) <= fieldOfView * lockFovScale;
    }

    public static float angleTo(Entity entity) {
        return RotationHelper.fovTo(entity);
    }
}
