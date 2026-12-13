package wtf.vexance.helpers.movement;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class SpeedHelper {
    public static final float ticksPerSecond = 20.0F;
    public static final float walkBlocksPerSecond = 4.317F;
    private static final double epsilon = 1.0E-6D;
    private static final double defaultGain = 0.35D;

    private SpeedHelper() {
    }

    public static double horizontalSpeed(Entity entity) {
        Vec3d velocity = entity.getVelocity();
        return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
    }

    public static double blocksPerSecond(Entity entity) {
        return horizontalSpeed(entity) * ticksPerSecond;
    }

    public static void setHorizontal(ClientPlayerEntity player, double directionX,
        double directionZ, double blocksPerTick) {
        double length = Math.sqrt(directionX * directionX + directionZ * directionZ);

        if (length <= epsilon) {
            return;
        }

        Vec3d velocity = player.getVelocity();
        player.setVelocity(directionX / length * blocksPerTick, velocity.y,
            directionZ / length * blocksPerTick);
    }

    public static void limitHorizontal(ClientPlayerEntity player, double maxBlocksPerTick) {
        Vec3d velocity = player.getVelocity();
        double speed = Math.hypot(velocity.x, velocity.z);

        if (speed <= maxBlocksPerTick || speed <= epsilon) {
            return;
        }

        double scale = maxBlocksPerTick / speed;
        player.setVelocity(velocity.x * scale, velocity.y, velocity.z * scale);
    }

    public static double accelerateToward(ClientPlayerEntity player, Vec3d target,
        double maxBlocksPerTick, double gain) {
        Vec3d delta = target.subtract(player.getEntityPos());
        double horizontal = delta.horizontalLength();

        if (horizontal <= epsilon) {
            return horizontalSpeed(player);
        }

        double current = horizontalSpeed(player);
        double speed = MathHelper.clamp(
            current + (maxBlocksPerTick - current) * gain, 0.0D, maxBlocksPerTick);
        setHorizontal(player, delta.x / horizontal, delta.z / horizontal, speed);
        return speed;
    }

    public static double accelerateToward(ClientPlayerEntity player, Vec3d target,
        double maxBlocksPerTick) {
        return accelerateToward(player, target, maxBlocksPerTick, defaultGain);
    }
}
