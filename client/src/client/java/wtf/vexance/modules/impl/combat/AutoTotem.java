package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.Modules;

public final class AutoTotem extends Module {
    public static final AutoTotem instance = new AutoTotem();

    private static final int icon = 0xE588;
    private static final int modeSetting = 0;
    private static final int healthCheckSetting = 1;
    private static final int healthSetting = 2;
    private static final int damageCheckSetting = 3;
    private static final int combatCheckSetting = 4;
    private static final int sourceSetting = 5;
    private static final int restoreSetting = 6;
    private static final int delaySetting = 7;
    private static final int stopMovementSetting = 8;

    private static final String modeRage = "Rage";
    private static final String modeLegit = "Legit";
    private static final String sourceAny = "Любой слот";
    private static final String sourceHotbar = "Хотбар";
    private static final String sourceInventory = "Инвентарь";

    private static final int stageIdle = 0;
    private static final int stageOpen = 1;
    private static final int stageClick = 2;
    private static final int stageClose = 3;

    private static final int offhandSwapButton = 40;
    private static final int hotbarScreenOffset = PlayerInventory.MAIN_SIZE;
    private static final int tickMillis = 50;
    private static final int damageMemoryTicks = 60;
    private static final int combatMemoryTicks = 100;
    private static final int swapTimeoutTicks = 20;

    private int stage = stageIdle;
    private int stageEndsAt;
    private int stageSlot = -1;
    private boolean stageRestoring;
    private Screen legitScreen;
    private int pendingUntil;
    private boolean pendingSwap;
    private boolean pendingRestore;
    private Item pendingItem;
    private int lastDamageAge = -1000;
    private int lastAttackAge = -1000;
    private float lastHealth = -1.0F;
    private Item restoreItem;

    private AutoTotem() {
        super(0, "AutoTotem", "Берет тотем во вторую руку и возвращает прошлый предмет", icon,
            false,
            Setting.choice("Режим", modeRage, modeRage, modeLegit),
            Setting.check("По здоровью", true),
            Setting.slider("Здоровье", 1.0F, 20.0F, 0.5F, 12.0F, "hp"),
            Setting.check("При уроне", false),
            Setting.check("Только в бою", false),
            Setting.choice("Источник", sourceAny, sourceAny, sourceHotbar, sourceInventory),
            Setting.check("Возвращать предмет", true),
            Setting.slider("Задержка", 0.0F, 300.0F, 25.0F, 50.0F, "мс"),
            Setting.check("Стоп движение", true));

        settings.get(2).visibleWhen(() -> settings.get(healthCheckSetting).checked);
        settings.get(7).visibleWhen(() -> settings.get(modeSetting).selected.contains(modeLegit));
        settings.get(8).visibleWhen(() -> settings.get(modeSetting).selected.contains(modeLegit));
    }

    public static boolean movementFrozen() {
        return instance.enabled
            && instance.isLegit()
            && instance.stage != stageIdle
            && instance.settings.get(stopMovementSetting).checked;
    }

    @Override
    public void preTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null) {
            cancelSequence(client);
            return;
        }

        trackHealth(player);
        updatePending(player);

        if (stage != stageIdle) {
            runSequence(client, player);
            return;
        }

        if (client.currentScreen != null || client.interactionManager == null) {
            return;
        }

        if (player.currentScreenHandler != player.playerScreenHandler) {
            return;
        }

        if (!player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) && shouldTake(player)) {
            int totemSlot = findTotem(player.getInventory());

            if (totemSlot >= 0 && !pendingSwap) {
                beginSwap(client, player, toScreenSlot(totemSlot), false);
                return;
            }
        }

        if (shouldRestore(player) && !pendingSwap) {
            int restoreSlot = findRestoreSlot(player.getInventory());

            if (restoreSlot >= 0) {
                beginSwap(client, player, toScreenSlot(restoreSlot), true);
            } else {
                restoreItem = null;
            }
        }
    }

    @Override
    public void onAttack(Entity entity) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player != null) {
            lastAttackAge = player.age;
        }
    }

    private boolean isLegit() {
        return modeLegit.equals(settings.get(modeSetting).selected.get(0));
    }

    private void trackHealth(ClientPlayerEntity player) {
        float health = player.getHealth();

        if (lastHealth >= 0.0F && health < lastHealth) {
            lastDamageAge = player.age;
        }

        lastHealth = health;
    }

    private void updatePending(ClientPlayerEntity player) {
        if (!pendingSwap) {
            return;
        }

        boolean finished = pendingRestore
            ? pendingItem != null && player.getOffHandStack().isOf(pendingItem)
            : player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);

        if (finished || player.age >= pendingUntil) {
            pendingSwap = false;
            pendingItem = null;
        }
    }

    private void beginSwap(MinecraftClient client, ClientPlayerEntity player, int screenSlot,
        boolean restoring) {
        if (isLegit()) {
            stage = stageOpen;
            stageEndsAt = player.age;
            stageSlot = screenSlot;
            stageRestoring = restoring;
            return;
        }

        performSwap(client, player, screenSlot, restoring);
    }

    private void performSwap(MinecraftClient client, ClientPlayerEntity player, int screenSlot,
        boolean restoring) {
        if (!restoring) {
            rememberOffhand(player);
        }

        Item expected = restoring ? restoreItem : null;
        client.interactionManager.clickSlot(player.currentScreenHandler.syncId, screenSlot,
            offhandSwapButton, SlotActionType.SWAP, player);
        pendingSwap = true;
        pendingRestore = restoring;
        pendingItem = expected;
        pendingUntil = player.age + swapTimeoutTicks;

        if (restoring) {
            restoreItem = null;
        }
    }

    private void rememberOffhand(ClientPlayerEntity player) {
        ItemStack offhand = player.getOffHandStack();

        if (!offhand.isEmpty() && !offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            restoreItem = offhand.getItem();
        }
    }

    private void runSequence(MinecraftClient client, ClientPlayerEntity player) {
        if (player.age < stageEndsAt) {
            return;
        }

        if (stage == stageOpen) {
            if (client.currentScreen != null) {
                cancelSequence(client);
                return;
            }

            legitScreen = new InventoryScreen(player);
            client.setScreen(legitScreen);
            stage = stageClick;
            stageEndsAt = player.age + delayTicks();
            return;
        }

        if (stage == stageClick) {
            if (!(client.currentScreen instanceof InventoryScreen) || client.interactionManager == null) {
                cancelSequence(client);
                return;
            }

            if (!slotMatches(player, stageSlot, stageRestoring)) {
                stage = stageClose;
                stageEndsAt = player.age;
                return;
            }

            performSwap(client, player, stageSlot, stageRestoring);
            stage = stageClose;
            stageEndsAt = player.age + delayTicks();
            return;
        }

        if (stage == stageClose) {
            if (client.currentScreen == legitScreen) {
                client.setScreen(null);
            }

            stage = stageIdle;
            legitScreen = null;
            stageSlot = -1;
            stageRestoring = false;
        }
    }

    private void cancelSequence(MinecraftClient client) {
        if (legitScreen != null && client.currentScreen == legitScreen) {
            client.setScreen(null);
        }

        stage = stageIdle;
        legitScreen = null;
        stageEndsAt = 0;
        stageSlot = -1;
        stageRestoring = false;
    }

    private int delayTicks() {
        return Math.max(0, Math.round(settings.get(delaySetting).number / tickMillis));
    }

    private boolean slotMatches(ClientPlayerEntity player, int screenSlot, boolean restoring) {
        if (screenSlot < 0 || screenSlot >= player.currentScreenHandler.slots.size()) {
            return false;
        }

        ItemStack stack = player.currentScreenHandler.getSlot(screenSlot).getStack();

        if (restoring) {
            return restoreItem != null && !stack.isEmpty() && stack.isOf(restoreItem);
        }

        return stack.isOf(Items.TOTEM_OF_UNDYING);
    }

    private boolean shouldTake(ClientPlayerEntity player) {
        if (settings.get(combatCheckSetting).checked && !inCombat(player)) {
            return false;
        }

        boolean healthCheck = settings.get(healthCheckSetting).checked;
        boolean damageCheck = settings.get(damageCheckSetting).checked;

        if (!healthCheck && !damageCheck) {
            return true;
        }

        if (healthCheck && player.getHealth() <= settings.get(healthSetting).number) {
            return true;
        }

        return damageCheck && player.age - lastDamageAge <= damageMemoryTicks;
    }

    private boolean shouldRestore(ClientPlayerEntity player) {
        if (!settings.get(restoreSetting).checked || restoreItem == null) {
            return false;
        }

        ItemStack offhand = player.getOffHandStack();

        if (offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            return dangerChecksEnabled() && !dangerActive(player);
        }

        return offhand.isEmpty() || (dangerChecksEnabled() && !dangerActive(player));
    }

    private boolean dangerChecksEnabled() {
        return settings.get(healthCheckSetting).checked
            || settings.get(damageCheckSetting).checked;
    }

    private boolean dangerActive(ClientPlayerEntity player) {
        if (settings.get(healthCheckSetting).checked
            && player.getHealth() <= settings.get(healthSetting).number) {
            return true;
        }

        return settings.get(damageCheckSetting).checked
            && player.age - lastDamageAge <= damageMemoryTicks;
    }

    private boolean inCombat(ClientPlayerEntity player) {
        if (Modules.aura instanceof Aura aura && aura.enabled && aura.currentTarget() != null) {
            return true;
        }

        return player.age - lastAttackAge <= combatMemoryTicks;
    }

    private int findRestoreSlot(PlayerInventory inventory) {
        int slot = findItem(inventory, 0, PlayerInventory.HOTBAR_SIZE, restoreItem);

        if (slot >= 0) {
            return slot;
        }

        return findItem(inventory, PlayerInventory.HOTBAR_SIZE, PlayerInventory.MAIN_SIZE,
            restoreItem);
    }

    private int findTotem(PlayerInventory inventory) {
        String source = settings.get(sourceSetting).selected.get(0);

        if (sourceHotbar.equals(source)) {
            return findItem(inventory, 0, PlayerInventory.HOTBAR_SIZE, Items.TOTEM_OF_UNDYING);
        }

        if (sourceInventory.equals(source)) {
            return findItem(inventory, PlayerInventory.HOTBAR_SIZE, PlayerInventory.MAIN_SIZE,
                Items.TOTEM_OF_UNDYING);
        }

        int hotbar = findItem(inventory, 0, PlayerInventory.HOTBAR_SIZE, Items.TOTEM_OF_UNDYING);
        return hotbar >= 0 ? hotbar
            : findItem(inventory, PlayerInventory.HOTBAR_SIZE, PlayerInventory.MAIN_SIZE,
                Items.TOTEM_OF_UNDYING);
    }

    private static int findItem(PlayerInventory inventory, int from, int to, Item item) {
        for (int slot = from; slot < to; slot++) {
            if (inventory.getStack(slot).isOf(item)) {
                return slot;
            }
        }

        return -1;
    }

    private static int toScreenSlot(int inventorySlot) {
        return inventorySlot < PlayerInventory.HOTBAR_SIZE
            ? hotbarScreenOffset + inventorySlot
            : inventorySlot;
    }
}
