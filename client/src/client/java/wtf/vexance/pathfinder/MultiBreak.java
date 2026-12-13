package wtf.vexance.pathfinder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;

public final class MultiBreak {
    private static final double reach = 4.5D;
    private static final float aimSmooth = 0.45F;
    private static final float aimMaxYawStep = 25.0F;
    private static final float aimMaxPitchStep = 20.0F;
    private static final float aimTolerance = 1.2F;
    private static final int armTicksDuration = 2;

    private static final List<BlockPos> targets = new ArrayList<>();

    private static ClientWorld world;
    private static BlockPos currentTarget;
    private static Direction currentFace = Direction.UP;
    private static float poseYaw;
    private static float posePitch;
    private static boolean hasPose;
    private static boolean breaking;
    private static boolean aiming;
    private static int armTicks;
    private static boolean running;

    private MultiBreak() {
    }

    public static void start(List<BlockPos> positions) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        stop();
        world = client.world;
        int limit = Math.max(1, (int) BaritoneTweaks.multiBreakLimit.number);

        for (BlockPos position : positions) {
            if (targets.size() >= limit) {
                break;
            }

            BlockPos target = position.toImmutable();

            if (!targets.contains(target) && breakable(client, target)) {
                targets.add(target);
            }
        }

        running = !targets.isEmpty();
    }

    public static void startAround(BlockPos center, int radius, Predicate<BlockState> filter) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        List<BlockPos> found = new ArrayList<>();

        for (BlockPos position : BlockPos.iterateOutwards(center, radius, radius, radius)) {
            BlockPos target = position.toImmutable();
            BlockState state = client.world.getBlockState(target);

            if (filter.test(state) && breakable(client, target)) {
                found.add(target);
            }
        }

        start(found);
    }

    public static void tick(MinecraftClient client) {
        if (!running) {
            return;
        }

        if (client == null || client.player == null || client.world == null
            || client.interactionManager == null || client.world != world
            || !client.player.isAlive() || client.player.getHealth() <= 0.0F) {
            stop();
            return;
        }

        targets.removeIf(target -> !breakable(client, target));

        if (targets.isEmpty()) {
            stop();
            return;
        }

        boolean switching = currentTarget == null || !targets.contains(currentTarget)
            || !reachable(client, currentTarget);

        if (switching) {
            currentTarget = select(client);

            if (currentTarget == null) {
                return;
            }

            currentFace = faceToward(client, currentTarget);
            client.interactionManager.cancelBlockBreaking();
            breaking = false;
            aiming = true;
            armTicks = 0;
            poseFor(client, currentTarget);
        }

        if (aiming) {
            RotationManager.get().setSmooth(poseYaw, posePitch, aimSmooth, aimMaxYawStep,
                aimMaxPitchStep, true);

            if (!aimed()) {
                return;
            }

            aiming = false;
            armTicks = armTicksDuration;
        }

        if (!breaking) {
            if (armTicks > 0) {
                armTicks--;
                RotationManager.get().set(poseYaw, posePitch);
                return;
            }

            breaking = true;
            client.player.swingHand(Hand.MAIN_HAND);
        }

        RotationManager.get().set(poseYaw, posePitch);
        client.interactionManager.updateBlockBreakingProgress(currentTarget, currentFace);

        if (!breakable(client, currentTarget)) {
            targets.remove(currentTarget);
            currentTarget = null;
        }
    }

    public static boolean isRunning() {
        return running;
    }

    public static void stop() {
        if (breaking) {
            MinecraftClient client = MinecraftClient.getInstance();

            if (client.interactionManager != null) {
                client.interactionManager.cancelBlockBreaking();
            }
        }

        if (hasPose) {
            RotationManager.get().stopRotation();
        }

        targets.clear();
        currentTarget = null;
        currentFace = Direction.UP;
        poseYaw = 0.0F;
        posePitch = 0.0F;
        hasPose = false;
        breaking = false;
        aiming = false;
        armTicks = 0;
        running = false;
        world = null;
    }

    public static int remaining() {
        return targets.size();
    }

    private static BlockPos select(MinecraftClient client) {
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        Vec3d eyes = client.player.getEyePos();

        for (BlockPos target : targets) {
            if (!reachable(client, target)) {
                continue;
            }

            double distance = target.toCenterPos().squaredDistanceTo(eyes);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = target;
            }
        }

        return nearest;
    }

    private static void poseFor(MinecraftClient client, BlockPos target) {
        float[] angles = angles(client.player.getEyePos(), target.toCenterPos());
        poseYaw = angles[0];
        posePitch = angles[1];
        hasPose = true;
    }

    private static boolean aimed() {
        RotationManager manager = RotationManager.get();
        return Math.abs(MathHelper.wrapDegrees(manager.getYaw() - poseYaw)) <= aimTolerance
            && Math.abs(manager.getPitch() - posePitch) <= aimTolerance;
    }

    private static float[] angles(Vec3d eyes, Vec3d point) {
        Vec3d delta = point.subtract(eyes);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        return new float[] {yaw, pitch};
    }

    private static Direction faceToward(MinecraftClient client, BlockPos target) {
        Vec3d delta = client.player.getEyePos().subtract(target.toCenterPos());
        return Direction.getFacing(delta.x, delta.y, delta.z);
    }

    private static boolean reachable(MinecraftClient client, BlockPos target) {
        return new Box(target).squaredMagnitude(client.player.getEyePos()) <= reach * reach;
    }

    private static boolean breakable(MinecraftClient client, BlockPos target) {
        BlockState state = client.world.getBlockState(target);
        return !state.isAir() && !state.isLiquid()
            && !state.isOf(Blocks.BEDROCK) && !state.isOf(Blocks.BARRIER)
            && state.getHardness(client.world, target) >= 0.0F;
    }
}
