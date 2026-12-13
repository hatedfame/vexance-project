package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class AutoSoup extends Module {
    public static final AutoSoup instance = new AutoSoup();

    private static final String modeRage = "Rage";
    private static final String modeLegit = "Legit";
    private static final int modeSetting = 0;
    private static final int healthSetting = 1;
    private static final int delaySetting = 2;
    private static final int dropSetting = 3;
    private static final int inventorySetting = 4;

    private static final int stageIdle = 0;
    private static final int stageOpen = 1;
    private static final int stagePick = 2;
    private static final int stagePlace = 3;
    private static final int stageClose = 4;
    private static final int stageUse = 5;
    private static final int stageWait = 6;
    private static final int stageRestoreOpen = 7;
    private static final int stageRestorePick = 8;
    private static final int stageRestorePlace = 9;
    private static final int stageDrop = 10;
    private static final int stageFinish = 11;

    private static final int hotbarScreenOffset = PlayerInventory.MAIN_SIZE;
    private static final int eatTimeoutTicks = 60;
    private static final int heldButton = 0;
    private static final int throwAllButton = 1;

    private static final Item[] soups = {
        Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW
    };

    private int stage = stageIdle;
    private int stageTimer;
    private int originalSlot = -1;
    private int soupSlot = -1;
    private int hotbarSlot = -1;
    private int eatAge = -1;
    private int cooldownUntil;
    private ItemStack hotbarOriginal = ItemStack.EMPTY;
    private Screen inventoryScreen;

    public AutoSoup() {
        super(0, "AutoSoup", "Автоматически ест суп при низком здоровье", 0xE64C, false,
            Setting.choice("Режим", modeLegit, modeLegit, modeRage),
            Setting.slider("Здоровье", 4.0F, 20.0F, 1.0F, 10.0F, "HP"),
            Setting.slider("Задержка", 0.0F, 300.0F, 10.0F, 50.0F, "мс"),
            Setting.check("Выкидывать миски", true),
            Setting.check("Брать из инвентаря", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null
            || client.interactionManager == null) {
            cancel(client);
            return;
        }

        if (stage == stageIdle) {
            start(client, player);
            return;
        }

        if (stage != stageWait && stageTimer > 0) {
            stageTimer--;
            return;
        }

        advance(client, player);
    }

    private void start(MinecraftClient client, ClientPlayerEntity player) {
        if (player.getHealth() > settings.get(healthSetting).number || player.isDead()
            || player.isUsingItem() || player.age < cooldownUntil
            || client.currentScreen != null) {
            return;
        }

        int heldSoup = findSoup(player.getInventory(), 0, PlayerInventory.HOTBAR_SIZE);

        if (heldSoup >= 0) {
            originalSlot = player.getInventory().getSelectedSlot();
            hotbarSlot = heldSoup;
            soupSlot = -1;
            stage = stageUse;
            stageTimer = 0;
            return;
        }

        if (!settings.get(inventorySetting).checked) {
            return;
        }

        int storedSoup = findSoup(player.getInventory(), PlayerInventory.HOTBAR_SIZE,
            PlayerInventory.MAIN_SIZE);

        if (storedSoup < 0) {
            return;
        }

        int target = findEmptyHotbarSlot(player);

        if (target < 0) {
            target = player.getInventory().getSelectedSlot();
        }

        originalSlot = player.getInventory().getSelectedSlot();
        soupSlot = storedSoup;
        hotbarSlot = target;
        hotbarOriginal = player.getInventory().getStack(target).copy();
        stage = isLegit() ? stageOpen : stagePick;
        stageTimer = 0;
    }

    private void advance(MinecraftClient client, ClientPlayerEntity player) {
        switch (stage) {
            case stageOpen -> {
                if (client.currentScreen != null) {
                    cancel(client);
                    return;
                }

                inventoryScreen = new InventoryScreen(player);
                client.setScreen(inventoryScreen);
                stage = stagePick;
                stageTimer = delayTicks();
            }
            case stagePick -> {
                if (!screenReady(client)) {
                    cancel(client);
                    return;
                }

                clickSlot(client, player, soupSlot, heldButton, SlotActionType.PICKUP);
                stage = stagePlace;
                stageTimer = delayTicks();
            }
            case stagePlace -> {
                if (!screenReady(client)) {
                    cancel(client);
                    return;
                }

                clickSlot(client, player, hotbarScreenOffset + hotbarSlot, heldButton,
                    SlotActionType.PICKUP);
                stage = stageClose;
                stageTimer = delayTicks();
            }
            case stageClose -> {
                closeInventory(client);
                stage = stageUse;
                stageTimer = 0;
            }
            case stageUse -> {
                if (player.isUsingItem()) {
                    cancel(client);
                    return;
                }

                selectSlot(client, player, hotbarSlot);
                client.interactionManager.interactItem(player, Hand.MAIN_HAND);
                eatAge = player.age;
                stage = stageWait;
                stageTimer = eatTimeoutTicks;
            }
            case stageWait -> {
                if (player.isUsingItem() && player.age - eatAge < eatTimeoutTicks) {
                    return;
                }

                stage = soupSlot >= 0 ? stageRestoreOpen : stageDrop;
                stageTimer = 0;
            }
            case stageRestoreOpen -> {
                if (!isLegit()) {
                    stage = stageRestorePick;
                    return;
                }

                if (client.currentScreen != null) {
                    cancel(client);
                    return;
                }

                inventoryScreen = new InventoryScreen(player);
                client.setScreen(inventoryScreen);
                stage = stageRestorePick;
                stageTimer = delayTicks();
            }
            case stageRestorePick -> {
                if (!screenReady(client)) {
                    cancel(client);
                    return;
                }

                if (!ItemStack.areEqual(player.getInventory().getStack(soupSlot),
                    hotbarOriginal)) {
                    cancel(client);
                    return;
                }

                clickSlot(client, player, soupSlot, heldButton, SlotActionType.PICKUP);
                stage = stageRestorePlace;
                stageTimer = delayTicks();
            }
            case stageRestorePlace -> {
                if (!screenReady(client)) {
                    cancel(client);
                    return;
                }

                clickSlot(client, player, hotbarScreenOffset + hotbarSlot, heldButton,
                    SlotActionType.PICKUP);
                stage = stageDrop;
                stageTimer = delayTicks();
            }
            case stageDrop -> {
                closeInventory(client);

                if (settings.get(dropSetting).checked) {
                    int slot = soupSlot >= 0 ? soupSlot : hotbarScreenOffset + hotbarSlot;
                    clickSlot(client, player, slot, throwAllButton, SlotActionType.THROW);
                }

                stage = stageFinish;
                stageTimer = delayTicks();
            }
            case stageFinish -> {
                if (originalSlot >= 0) {
                    selectSlot(client, player, originalSlot);
                }

                cooldownUntil = player.age + delayTicks();
                reset();
            }
            default -> reset();
        }
    }

    private boolean screenReady(MinecraftClient client) {
        if (isLegit()) {
            return client.currentScreen == inventoryScreen;
        }

        return client.currentScreen == null;
    }

    private boolean isLegit() {
        return modeLegit.equals(settings.get(modeSetting).selected.get(0));
    }

    private void clickSlot(MinecraftClient client, ClientPlayerEntity player, int slot,
        int button, SlotActionType action) {
        client.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot, button,
            action, player);
    }

    private void selectSlot(MinecraftClient client, ClientPlayerEntity player, int slot) {
        if (player.getInventory().getSelectedSlot() == slot) {
            return;
        }

        player.getInventory().setSelectedSlot(slot);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }

    private void closeInventory(MinecraftClient client) {
        if (inventoryScreen != null && client.currentScreen == inventoryScreen) {
            client.setScreen(null);
        }

        inventoryScreen = null;
    }

    private void cancel(MinecraftClient client) {
        if (stage == stageIdle) {
            return;
        }

        closeInventory(client);

        if (originalSlot >= 0 && client.player != null) {
            selectSlot(client, client.player, originalSlot);
        }

        reset();
    }

    private void reset() {
        stage = stageIdle;
        stageTimer = 0;
        originalSlot = -1;
        soupSlot = -1;
        hotbarSlot = -1;
        eatAge = -1;
        hotbarOriginal = ItemStack.EMPTY;
    }

    private int delayTicks() {
        return Math.max(1, Math.round(settings.get(delaySetting).number / 50.0F));
    }

    private static int findSoup(PlayerInventory inventory, int from, int to) {
        for (int slot = from; slot < to; slot++) {
            ItemStack stack = inventory.getStack(slot);

            for (Item soup : soups) {
                if (stack.isOf(soup)) {
                    return slot;
                }
            }
        }

        return -1;
    }

    private static int findEmptyHotbarSlot(ClientPlayerEntity player) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (player.getInventory().getStack(slot).isEmpty()) {
                return slot;
            }
        }

        return -1;
    }
}
