package wtf.vexance.helpers.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.helpers.combat.ReachHelper;

public final class PlaceHelper {
    private static final Direction[] placementOrder = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
        Direction.WEST, Direction.EAST
    };

    private PlaceHelper() {
    }

    public static boolean canPlace(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || position == null
            || !ReachHelper.withinBlockReach(position)) {
            return false;
        }

        BlockItem item = heldBlockItem(client.player);

        if (item == null) {
            return false;
        }

        BlockState state = item.getBlock().getDefaultState();
        return client.world.canPlace(state, position, ShapeContext.of(client.player));
    }

    public static Direction placementSide(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || position == null) {
            return null;
        }

        for (Direction direction : placementOrder) {
            BlockPos support = position.offset(direction);
            BlockState state = client.world.getBlockState(support);

            if (!state.isReplaceable() && state.isSolidBlock(client.world, support)) {
                return direction.getOpposite();
            }
        }

        return null;
    }

    public static BlockHitResult hitResult(BlockPos position) {
        Direction side = placementSide(position);

        if (side == null) {
            return null;
        }

        BlockPos support = position.offset(side.getOpposite());
        Vec3d hit = support.toCenterPos().add(Vec3d.of(side.getVector()).multiply(0.5D));
        return new BlockHitResult(hit, side, support, false);
    }

    public static boolean place(BlockPos position) {
        return place(position, Hand.MAIN_HAND);
    }

    public static boolean place(BlockPos position, Hand hand) {
        MinecraftClient client = MinecraftClient.getInstance();
        BlockHitResult hit = hitResult(position);

        if (hit == null || client.interactionManager == null || client.player == null) {
            return false;
        }

        ActionResult result = client.interactionManager.interactBlock(client.player, hand, hit);

        if (result.isAccepted()) {
            client.player.swingHand(hand);
            return true;
        }

        return false;
    }

    private static BlockItem heldBlockItem(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        return stack.getItem() instanceof BlockItem blockItem ? blockItem : null;
    }
}
