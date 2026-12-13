package wtf.vexance.helpers.baritone;

import java.util.OptionalDouble;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import wtf.vexance.pathfinder.Pathfinder;

public final class BaritoneHelper {
    private static final int entityGoalRadius = 1;
    private static final double ticksPerSecond = 20.0D;

    private BaritoneHelper() {
    }

    public static boolean available() {
        return Pathfinder.available();
    }

    public static boolean pathTo(BlockPos position) {
        return Pathfinder.pathTo(position);
    }

    public static boolean pathNear(BlockPos position, int radius) {
        return Pathfinder.pathNear(position, radius);
    }

    public static boolean pathToEntity(Entity entity) {
        return entity != null && Pathfinder.pathNear(entity.getBlockPos(), entityGoalRadius);
    }

    public static boolean follow(Entity entity) {
        return Pathfinder.follow(entity);
    }

    public static boolean followPlayer(String name) {
        return Pathfinder.followPlayer(name);
    }

    public static boolean mine(BlockPos position) {
        return Pathfinder.mine(position);
    }

    public static boolean tunnelTo(BlockPos position) {
        return Pathfinder.tunnelTo(position);
    }

    public static boolean isActive() {
        return Pathfinder.isActive();
    }

    public static boolean isPathing() {
        return Pathfinder.isPathing();
    }

    public static boolean isBusy() {
        return isActive() || isPathing();
    }

    public static BlockPos goal() {
        return Pathfinder.currentGoal();
    }

    public static OptionalDouble estimatedTicks() {
        return Pathfinder.estimatedTicks();
    }

    public static double estimatedSeconds() {
        OptionalDouble ticks = estimatedTicks();
        return ticks.isPresent() ? ticks.getAsDouble() / ticksPerSecond : -1.0D;
    }

    public static String status() {
        if (!available()) {
            return "Баритон недоступен";
        }

        if (!isBusy()) {
            return "Простой";
        }

        BlockPos goal = goal();
        OptionalDouble ticks = estimatedTicks();
        String goalText = goal == null ? "без цели"
            : goal.getX() + " " + goal.getY() + " " + goal.getZ();

        if (ticks.isPresent()) {
            return "Путь: " + goalText + ", "
                + Math.round(ticks.getAsDouble() / ticksPerSecond) + " с";
        }

        return "Путь: " + goalText;
    }

    public static void stop() {
        Pathfinder.stop();
    }
}
