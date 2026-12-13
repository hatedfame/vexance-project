package wtf.vexance.helpers.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class BlockHelper {
    public static final Direction[] faces = Direction.values();

    private BlockHelper() {
    }

    public static List<BlockPos> nearby(BlockPos center, int radius, Predicate<BlockState> filter) {
        List<BlockPos> found = new ArrayList<>();
        MinecraftClient client = MinecraftClient.getInstance();

        if (center == null || client.world == null) {
            return found;
        }

        for (BlockPos position : BlockPos.iterateOutwards(center, radius, radius, radius)) {
            BlockPos target = position.toImmutable();
            BlockState state = client.world.getBlockState(target);

            if (filter.test(state)) {
                found.add(target);
            }
        }

        return found;
    }

    public static List<BlockPos> nearby(BlockPos center, int radius, Block block) {
        return nearby(center, radius, state -> state.isOf(block));
    }

    public static boolean is(BlockPos position, Block block) {
        MinecraftClient client = MinecraftClient.getInstance();
        return position != null && client.world != null
            && client.world.getBlockState(position).isOf(block);
    }

    public static boolean isAir(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();
        return position != null && client.world != null
            && client.world.getBlockState(position).isAir();
    }

    public static List<BlockPos> neighbors(BlockPos position) {
        List<BlockPos> neighbors = new ArrayList<>(faces.length);

        for (Direction face : faces) {
            neighbors.add(position.offset(face));
        }

        return neighbors;
    }

    public static Direction facing(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || position == null) {
            return Direction.UP;
        }

        return Direction.getFacing(client.player.getEyePos().subtract(position.toCenterPos()));
    }
}
