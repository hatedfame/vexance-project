package wtf.vexance.pathfinder;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.pathing.goals.GoalXZ;
import baritone.api.process.ICustomGoalProcess;
import baritone.api.process.IFollowProcess;
import baritone.api.utils.BlockOptionalMetaLookup;
import baritone.api.utils.interfaces.IGoalRenderPos;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Pathfinder {
    private static boolean missing;

    private Pathfinder() {
    }

    private static IBaritone primary() {
        if (missing) {
            return null;
        }

        try {
            return BaritoneAPI.getProvider().getPrimaryBaritone();
        } catch (Throwable throwable) {
            missing = true;
            return null;
        }
    }

    public static boolean available() {
        return primary() != null;
    }

    public static boolean pathTo(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            ICustomGoalProcess process = baritone.getCustomGoalProcess();

            if (process.isActive() && process.getGoal() instanceof GoalBlock block
                && pos.equals(block.getGoalPos())) {
                return true;
            }

            process.setGoalAndPath(new GoalBlock(pos.getX(), pos.getY(), pos.getZ()));
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean pathNear(BlockPos pos, int radius) {
        if (pos == null) {
            return false;
        }

        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            ICustomGoalProcess process = baritone.getCustomGoalProcess();
            GoalNear goal = new GoalNear(pos, Math.max(1, radius));

            if (process.isActive() && goal.equals(process.getGoal())) {
                return true;
            }

            process.setGoalAndPath(goal);
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean tunnelTo(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            ICustomGoalProcess process = baritone.getCustomGoalProcess();
            GoalXZ goal = new GoalXZ(pos.getX(), pos.getZ());

            if (process.isActive() && goal.equals(process.getGoal())) {
                return true;
            }

            process.setGoalAndPath(goal);
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean follow(Entity entity) {
        return entity != null && follow(entity.getUuid());
    }

    public static boolean follow(UUID uuid) {
        if (uuid == null) {
            return false;
        }

        return followWhere(entity -> uuid.equals(entity.getUuid()));
    }

    public static boolean followPlayer(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }

        return followWhere(entity -> entity instanceof PlayerEntity player
            && player.getName().getString().equalsIgnoreCase(name.trim()));
    }

    private static boolean followWhere(Predicate<Entity> filter) {
        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            IFollowProcess process = baritone.getFollowProcess();

            if (process.isActive() && process.following().stream().anyMatch(filter)) {
                return true;
            }

            process.follow(filter);
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean mine(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            BlockState state = baritone.getPlayerContext().world().getBlockState(pos);

            if (state.isAir()) {
                return false;
            }

            baritone.getMineProcess().mine(1, new BlockOptionalMetaLookup(state.getBlock()));
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean mineArea(BlockPos center, int radius) {
        if (center == null || radius < 0) {
            return false;
        }

        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            World world = baritone.getPlayerContext().world();
            BlockState centerState = world.getBlockState(center);

            if (centerState.isAir()) {
                return false;
            }

            Block target = centerState.getBlock();
            int quantity = countBlocks(world, center, radius, target);

            if (quantity == 0) {
                return false;
            }

            baritone.getMineProcess().mine(quantity, new BlockOptionalMetaLookup(target));
            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static int countBlocks(World world, BlockPos center, int radius, Block target) {
        int rangeSquared = radius * radius;
        int count = 0;
        BlockPos.Mutable cursor = new BlockPos.Mutable();

        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
            for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                    if (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > rangeSquared) {
                        continue;
                    }

                    cursor.set(center.getX() + offsetX, center.getY() + offsetY, center.getZ() + offsetZ);

                    if (world.getBlockState(cursor).getBlock() == target) {
                        count++;
                    }
                }
            }
        }

        return count;
    }

    public static boolean isActive() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            return baritone.getCustomGoalProcess().isActive();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean isPathing() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return false;
        }

        try {
            return baritone.getPathingBehavior().isPathing();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static BlockPos currentGoal() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return null;
        }

        try {
            Goal goal = baritone.getPathingBehavior().getGoal();

            return goal instanceof IGoalRenderPos renderGoal
                ? renderGoal.getGoalPos()
                : goalPosition(baritone.getCustomGoalProcess().getGoal());
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static BlockPos goalPosition(Goal goal) {
        return goal instanceof IGoalRenderPos renderGoal ? renderGoal.getGoalPos() : null;
    }

    public static OptionalDouble estimatedTicks() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return OptionalDouble.empty();
        }

        try {
            Optional<Double> ticks = baritone.getPathingBehavior().estimatedTicksToGoal();
            return ticks.isPresent() ? OptionalDouble.of(ticks.get()) : OptionalDouble.empty();
        } catch (Throwable throwable) {
            return OptionalDouble.empty();
        }
    }

    public static void cancelMine() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return;
        }

        try {
            baritone.getMineProcess().cancel();
        } catch (Throwable throwable) {
        }
    }

    public static void cancelFollow() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return;
        }

        try {
            baritone.getFollowProcess().cancel();
        } catch (Throwable throwable) {
        }
    }

    public static void stop() {
        IBaritone baritone = primary();

        if (baritone == null) {
            return;
        }

        try {
            baritone.getPathingBehavior().cancelEverything();
        } catch (Throwable throwable) {
        }
    }
}
