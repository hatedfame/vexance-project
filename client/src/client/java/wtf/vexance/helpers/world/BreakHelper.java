package wtf.vexance.helpers.world;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import wtf.vexance.combat.Rotation;
import wtf.vexance.helpers.combat.ReachHelper;
import wtf.vexance.helpers.combat.RotationHelper;

public final class BreakHelper {
    private BreakHelper() {
    }

    public static boolean canBreak(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || position == null) {
            return false;
        }

        BlockState state = client.world.getBlockState(position);
        return !state.isAir() && state.getFluidState().isEmpty()
            && state.getHardness(client.world, position) >= 0.0F
            && ReachHelper.withinBlockReach(position);
    }

    public static float progressPerTick(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || position == null) {
            return 0.0F;
        }

        return client.world.getBlockState(position)
            .calcBlockBreakingDelta(client.player, client.world, position);
    }

    public static int ticksToBreak(BlockPos position) {
        float progress = progressPerTick(position);
        return progress <= 0.0F ? Integer.MAX_VALUE : Math.max(1, MathHelper.ceil(1.0F / progress));
    }

    public static int bestToolSlot(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || position == null) {
            return PlayerInventory.NOT_FOUND;
        }

        BlockState state = client.world.getBlockState(position);
        PlayerInventory inventory = client.player.getInventory();
        int best = PlayerInventory.NOT_FOUND;
        float bestSpeed = 1.0F;

        for (int slot = 0; slot < inventory.size(); slot++) {
            float speed = inventory.getStack(slot).getMiningSpeedMultiplier(state);

            if (speed > bestSpeed) {
                bestSpeed = speed;
                best = slot;
            }
        }

        return best;
    }

    public static boolean canHarvest(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || position == null) {
            return false;
        }

        return client.player.canHarvest(client.world.getBlockState(position));
    }

    public static Direction facing(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || position == null) {
            return Direction.UP;
        }

        return Direction.getFacing(client.player.getEyePos().subtract(position.toCenterPos()));
    }

    public static float[] angles(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || position == null) {
            return new float[]{0.0F, 0.0F};
        }

        Rotation rotation = RotationHelper.lookingAt(client.player.getEyePos(),
            position.toCenterPos());
        return new float[]{rotation.getYaw(), rotation.getPitch()};
    }

    public static boolean startBreaking(BlockPos position, Direction face) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.interactionManager == null || position == null || face == null) {
            return false;
        }

        return client.interactionManager.updateBlockBreakingProgress(position, face);
    }

    public static void cancelBreaking() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.interactionManager != null) {
            client.interactionManager.cancelBlockBreaking();
        }
    }
}
