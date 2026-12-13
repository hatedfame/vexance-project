package wtf.vexance.modules.impl.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class AutoEat extends Module {
    public static final AutoEat instance = new AutoEat();

    private static final int hotbarSlots = 9;
    private static final int inventorySlots = 27;
    private static final int hotbarSlotOffset = 36;

    private int lastUseAge = -100;

    public AutoEat() {
        super(3, "AutoEat", "Автоматически ест еду при низком голоде", 0xE313, false,
            Setting.slider("Голод", 0.0F, 20.0F, 1.0F, 10.0F, "ед."),
            Setting.slider("Здоровье", 0.0F, 20.0F, 1.0F, 12.0F, "HP"),
            Setting.slider("Задержка", 0.0F, 300.0F, 10.0F, 100.0F, "мс"),
            Setting.check("Искать в инвентаре", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || client.interactionManager == null
            || client.currentScreen != null) {
            return;
        }

        if (player.getHungerManager().getFoodLevel() > settings.get(0).number
            && player.getHealth() > settings.get(1).number) {
            return;
        }

        if (player.age - lastUseAge < Math.max(1, Math.round(settings.get(2).number / 50.0F))) {
            return;
        }

        int slot = bestFoodSlot(player);

        if (slot < 0) {
            return;
        }

        if (slot >= hotbarSlots) {
            int target = emptyHotbarSlot(player);

            if (target < 0) {
                return;
            }

            client.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot,
                hotbarSlotOffset + target, SlotActionType.SWAP, player);
            slot = target;
        }

        player.getInventory().setSelectedSlot(slot);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        lastUseAge = player.age;
    }

    private int bestFoodSlot(ClientPlayerEntity player) {
        int bestSlot = -1;
        int bestNutrition = 0;
        int limit = settings.get(3).checked ? hotbarSlots + inventorySlots : hotbarSlots;

        for (int slot = 0; slot < limit; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            FoodComponent food = stack.get(DataComponentTypes.FOOD);

            if (food == null || food.nutrition() <= bestNutrition) {
                continue;
            }

            bestNutrition = food.nutrition();
            bestSlot = slot;
        }

        return bestSlot;
    }

    private static int emptyHotbarSlot(ClientPlayerEntity player) {
        for (int slot = 0; slot < hotbarSlots; slot++) {
            if (player.getInventory().getStack(slot).isEmpty()) {
                return slot;
            }
        }

        return -1;
    }
}
