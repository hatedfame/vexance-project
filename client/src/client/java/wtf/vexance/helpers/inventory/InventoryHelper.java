package wtf.vexance.helpers.inventory;

import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;

public final class InventoryHelper {
    public static final int throwOneButton = 0;
    public static final int throwAllButton = 1;
    public static final int offhandSwapButton = 40;

    private InventoryHelper() {
    }

    public static int findItem(PlayerInventory inventory, Item item) {
        return findItem(inventory, 0, inventory.size(), item);
    }

    public static int findItem(PlayerInventory inventory, int from, int to, Item item) {
        return findStack(inventory, from, to, stack -> stack.isOf(item));
    }

    public static int findStack(PlayerInventory inventory, int from, int to,
        Predicate<ItemStack> filter) {
        int end = Math.min(to, inventory.size());

        for (int slot = Math.max(0, from); slot < end; slot++) {
            if (filter.test(inventory.getStack(slot))) {
                return slot;
            }
        }

        return PlayerInventory.NOT_FOUND;
    }

    public static int count(PlayerInventory inventory, Item item) {
        int total = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (stack.isOf(item)) {
                total += stack.getCount();
            }
        }

        return total;
    }

    public static boolean contains(PlayerInventory inventory, Item item) {
        return findItem(inventory, item) >= 0;
    }

    public static int findEmptySlot(PlayerInventory inventory, int from, int to) {
        return findStack(inventory, from, to, ItemStack::isEmpty);
    }

    public static int findEmptyHotbarSlot(PlayerInventory inventory) {
        return findEmptySlot(inventory, 0, PlayerInventory.HOTBAR_SIZE);
    }

    public static int selectedSlot(ClientPlayerEntity player) {
        return player.getInventory().getSelectedSlot();
    }

    public static boolean selectSlot(MinecraftClient client, ClientPlayerEntity player,
        int hotbarSlot) {
        if (hotbarSlot < 0 || hotbarSlot >= PlayerInventory.HOTBAR_SIZE) {
            return false;
        }

        if (player.getInventory().getSelectedSlot() == hotbarSlot) {
            return true;
        }

        player.getInventory().setSelectedSlot(hotbarSlot);

        if (client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(hotbarSlot));
        }

        return true;
    }

    public static boolean clickSlot(MinecraftClient client, ClientPlayerEntity player,
        int screenSlot, int button, SlotActionType action) {
        if (client.interactionManager == null || player.currentScreenHandler == null
            || screenSlot < 0) {
            return false;
        }

        client.interactionManager.clickSlot(player.currentScreenHandler.syncId, screenSlot, button,
            action, player);
        return true;
    }

    public static boolean drop(MinecraftClient client, ClientPlayerEntity player, int screenSlot,
        boolean all) {
        return clickSlot(client, player, screenSlot,
            all ? throwAllButton : throwOneButton, SlotActionType.THROW);
    }

    public static boolean swapWithOffhand(MinecraftClient client, ClientPlayerEntity player,
        int screenSlot) {
        return clickSlot(client, player, screenSlot, offhandSwapButton, SlotActionType.SWAP);
    }

    public static boolean swapToHotbar(MinecraftClient client, ClientPlayerEntity player,
        int inventorySlot, int hotbarSlot) {
        if (inventorySlot < PlayerInventory.HOTBAR_SIZE
            || hotbarSlot < 0 || hotbarSlot >= PlayerInventory.HOTBAR_SIZE) {
            return false;
        }

        return clickSlot(client, player, SlotHelper.toScreenSlot(inventorySlot), hotbarSlot,
            SlotActionType.SWAP);
    }
}
