package wtf.vexance.modules.impl.pve;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.Module;
import wtf.vexance.render.hud.Notifications;

public final class ClanUpgrade extends Module {
    private static final int icon = 0xE72D;
    private static final int noticeColor = 0xFFDE6B7E;
    private static final float targetPitch = 89.9F;
    private static final double reach = 6.0D;
    private static final int swapHotbarSlot = 4;

    private boolean aiming;

    public ClanUpgrade() {
        super(6, "ClanUpgrade", "Автоматически прокачивает клан с помощью редстоуна", icon, false);
    }

    @Override
    public void preTick(MinecraftClient client) {
        if (!enabled) {
            if (aiming) {
                aiming = false;
                RotationManager.get().smoothReturn(200L, true);
            }
            return;
        }

        ClientPlayerEntity player = client.player;

        if (player == null || client.world == null || client.interactionManager == null
            || client.currentScreen != null
            || player.currentScreenHandler != player.playerScreenHandler) {
            return;
        }

        if (!keepBlockInHand(client, player)) {
            enabled = false;
            return;
        }

        RotationManager rotations = RotationManager.get();
        rotations.set(player.getYaw(), targetPitch);
        aiming = true;

        BlockHitResult hit = aimRaycast(client, player, rotations);

        if (hit == null) {
            return;
        }

        cycle(client, player, hit, rotations);
    }

    private void cycle(MinecraftClient client, ClientPlayerEntity player, BlockHitResult hit,
        RotationManager rotations) {
        BlockState targeted = client.world.getBlockState(hit.getBlockPos());

        if (targeted.getBlock() == heldBlock(player)) {
            breakAt(client, player, hit.getBlockPos(), hit.getSide());
            return;
        }

        if (rotations.getPitch() < 89.5F) {
            return;
        }

        if (client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit).isAccepted()) {
            player.swingHand(Hand.MAIN_HAND);

            BlockPos placed = hit.getBlockPos().offset(hit.getSide());

            if (client.world.getBlockState(placed).getBlock() == heldBlock(player)) {
                breakAt(client, player, placed, hit.getSide());
            }
        }
    }

    private static BlockHitResult aimRaycast(MinecraftClient client, ClientPlayerEntity player,
        RotationManager rotations) {
        Vec3d eyePos = player.getEyePos();
        Vec3d direction = Vec3d.fromPolar(rotations.getPitch(), rotations.getYaw());
        Vec3d end = eyePos.add(direction.multiply(reach));

        HitResult result = client.world.raycast(new RaycastContext(eyePos, end,
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));

        return result instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK
            ? blockHit
            : null;
    }

    private static void breakAt(MinecraftClient client, ClientPlayerEntity player, BlockPos pos,
        Direction side) {
        if (client.interactionManager.attackBlock(pos, side)) {
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    private boolean keepBlockInHand(MinecraftClient client, ClientPlayerEntity player) {
        if (isUpgradeBlock(client, player.getMainHandStack())) {
            return true;
        }

        PlayerInventory inventory = player.getInventory();

        for (int slot = 0; slot < PlayerInventory.MAIN_SIZE; slot++) {
            if (!isUpgradeBlock(client, inventory.getStack(slot))) {
                continue;
            }

            if (slot < PlayerInventory.HOTBAR_SIZE) {
                if (inventory.getSelectedSlot() != slot) {
                    selectSlot(client, player, slot);
                }
            } else {
                int screenSlot = slot + PlayerInventory.MAIN_SIZE;
                client.interactionManager.clickSlot(player.currentScreenHandler.syncId, screenSlot,
                    swapHotbarSlot, SlotActionType.SWAP, player);
                selectSlot(client, player, swapHotbarSlot);
            }

            return true;
        }

        Notifications.post((char) icon, noticeColor, "Нет блока для прокачки в инвентаре");
        return false;
    }

    private static boolean isUpgradeBlock(MinecraftClient client, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }

        BlockState state = blockItem.getBlock().getDefaultState();
        return state.getHardness(client.world, BlockPos.ORIGIN) == 0.0F;
    }

    private static Block heldBlock(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        return stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
    }

    private static void selectSlot(MinecraftClient client, ClientPlayerEntity player, int slot) {
        player.getInventory().setSelectedSlot(slot);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }
}
