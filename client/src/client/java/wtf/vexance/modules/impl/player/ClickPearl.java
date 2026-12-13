package wtf.vexance.modules.impl.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.PlayerConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class ClickPearl extends Module {
    private static final int icon = 0xE301;
    private static final int defaultButton = -4;
    private static final int modeSetting = 1;
    private static final String modeRage = "Rage";
    private static final String modeLegit = "Legit";

    private static final int stageIdle = 0;
    private static final int stageOpen = 1;
    private static final int stagePick = 2;
    private static final int stagePlace = 3;
    private static final int stageClose = 4;
    private static final int stageUse = 5;
    private static final int stageReopen = 6;
    private static final int stageBackPick = 7;
    private static final int stageBackPlace = 8;
    private static final int stageRestore = 9;
    private static final int stageFinish = 10;

    private static final int hotbarScreenOffset = PlayerInventory.MAIN_SIZE;
    private static final int screenStepTicks = 1;
    private static final int serverStepTicks = 2;
    private static final int useTicks = 1;

    private boolean useHeld;
    private int stage = stageIdle;
    private int stageTimer;
    private int originalSlot = -1;
    private int pearlSlot = -1;
    private int hotbarTarget = -1;
    private boolean inventorySequence;
    private Screen legitScreen;

    public ClickPearl() {
        super(3, "ClickPearl", "Кидает жемчуг Эндера по своей кнопке", icon,
            PlayerConfig.clickPearlEnabled,
            Setting.bind("Кнопка", defaultButton),
            Setting.choice("Режим", modeRage, modeRage, modeLegit));
    }

    @Override
    protected void sync() {
        PlayerConfig.clickPearlEnabled = enabled;
    }

    @Override
    public void preTick(MinecraftClient client) {
        boolean held = isHeld(client, settings.get(0).code);
        boolean pressed = held && !useHeld;
        useHeld = held;

        if (!enabled) {
            if (stage != stageIdle) {
                cancelSequence(client);
            }

            return;
        }

        if (stage != stageIdle || !pressed) {
            return;
        }

        start(client);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (stage == stageIdle) {
            return;
        }

        if (!enabled || player == null || client.world == null || client.interactionManager == null) {
            cancelSequence(client);
            return;
        }

        if (stageTimer > 0) {
            stageTimer--;
            return;
        }

        advance(client, player);
    }

    private void start(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (client.currentScreen != null || client.interactionManager == null
            || client.getNetworkHandler() == null) {
            return;
        }

        if (player.currentScreenHandler != player.playerScreenHandler) {
            return;
        }

        PlayerInventory inventory = player.getInventory();
        ItemStack pearl = new ItemStack(Items.ENDER_PEARL);

        if (player.getItemCooldownManager().isCoolingDown(pearl)) {
            return;
        }

        if (inventory.getStack(inventory.getSelectedSlot()).isOf(Items.ENDER_PEARL)) {
            return;
        }

        if (isLegit()) {
            beginLegit(client, player, inventory);
        } else {
            rageUse(client, player, inventory);
        }
    }

    private boolean isLegit() {
        return modeLegit.equals(settings.get(modeSetting).selected.get(0));
    }

    private void rageUse(MinecraftClient client, ClientPlayerEntity player, PlayerInventory inventory) {
        int current = inventory.getSelectedSlot();
        int pearl = findItem(inventory, 0, PlayerInventory.HOTBAR_SIZE, Items.ENDER_PEARL);

        if (pearl < 0) {
            return;
        }

        selectSlot(client, player, pearl);
        usePearl(client, player);
        selectSlot(client, player, current);
    }

    private void beginLegit(MinecraftClient client, ClientPlayerEntity player,
        PlayerInventory inventory) {
        originalSlot = inventory.getSelectedSlot();
        int hotbarPearl = findItem(inventory, 0, PlayerInventory.HOTBAR_SIZE, Items.ENDER_PEARL);

        if (hotbarPearl >= 0) {
            selectSlot(client, player, hotbarPearl);
            stage = stageUse;
            stageTimer = useTicks;
            return;
        }

        pearlSlot = findItem(inventory, PlayerInventory.HOTBAR_SIZE, PlayerInventory.MAIN_SIZE,
            Items.ENDER_PEARL);
        hotbarTarget = findEmptyHotbar(inventory);

        if (pearlSlot < 0 || hotbarTarget < 0) {
            originalSlot = -1;
            return;
        }

        inventorySequence = true;
        stage = stageOpen;
        stageTimer = 0;
    }

    private void advance(MinecraftClient client, ClientPlayerEntity player) {
        switch (stage) {
            case stageOpen -> {
                legitScreen = new InventoryScreen(player);
                client.setScreen(legitScreen);
                stage = stagePick;
                stageTimer = screenStepTicks;
            }
            case stagePick -> {
                if (!(client.currentScreen instanceof InventoryScreen)) {
                    cancelSequence(client);
                    return;
                }

                clickSlot(client, player, pearlSlot);
                stage = stagePlace;
                stageTimer = screenStepTicks;
            }
            case stagePlace -> {
                clickSlot(client, player, hotbarTarget);
                stage = stageClose;
                stageTimer = screenStepTicks;
            }
            case stageClose -> {
                closeInventory(client);
                selectSlot(client, player, hotbarTarget);
                stage = stageUse;
                stageTimer = serverStepTicks;
            }
            case stageUse -> {
                usePearl(client, player);
                stage = inventorySequence ? stageReopen : stageRestore;
                stageTimer = useTicks;
            }
            case stageReopen -> {
                legitScreen = new InventoryScreen(player);
                client.setScreen(legitScreen);
                stage = stageBackPick;
                stageTimer = screenStepTicks;
            }
            case stageBackPick -> {
                if (!(client.currentScreen instanceof InventoryScreen)) {
                    cancelSequence(client);
                    return;
                }

                clickSlot(client, player, hotbarTarget);
                stage = stageBackPlace;
                stageTimer = screenStepTicks;
            }
            case stageBackPlace -> {
                clickSlot(client, player, pearlSlot);
                stage = stageRestore;
                stageTimer = screenStepTicks;
            }
            case stageRestore -> {
                closeInventory(client);
                restoreSlot(client, player);
                stage = stageFinish;
                stageTimer = serverStepTicks;
            }
            case stageFinish -> {
                closeInventory(client);
                resetSequence();
            }
            default -> resetSequence();
        }
    }

    private void closeInventory(MinecraftClient client) {
        if (legitScreen != null && client.currentScreen == legitScreen) {
            client.setScreen(null);
        }

        legitScreen = null;
    }

    private void clickSlot(MinecraftClient client, ClientPlayerEntity player, int inventorySlot) {
        client.interactionManager.clickSlot(player.currentScreenHandler.syncId,
            toScreenSlot(inventorySlot), 0, SlotActionType.PICKUP, player);
    }

    private void selectSlot(MinecraftClient client, ClientPlayerEntity player, int slot) {
        player.getInventory().setSelectedSlot(slot);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }

    private void usePearl(MinecraftClient client, ClientPlayerEntity player) {
        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        player.swingHand(Hand.MAIN_HAND);
    }

    private void restoreSlot(MinecraftClient client, ClientPlayerEntity player) {
        if (originalSlot >= 0) {
            selectSlot(client, player, originalSlot);
        }
    }

    private void cancelSequence(MinecraftClient client) {
        closeInventory(client);
        resetSequence();
    }

    private void resetSequence() {
        stage = stageIdle;
        stageTimer = 0;
        originalSlot = -1;
        pearlSlot = -1;
        hotbarTarget = -1;
        inventorySequence = false;
        legitScreen = null;
    }

    private static boolean isHeld(MinecraftClient client, int code) {
        if (code > 0) {
            return InputUtil.isKeyPressed(client.getWindow(), code);
        }

        if (code < 0) {
            return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), -1 - code)
                == GLFW.GLFW_PRESS;
        }

        return false;
    }

    private static int findEmptyHotbar(PlayerInventory inventory) {
        for (int slot = 0; slot < PlayerInventory.HOTBAR_SIZE; slot++) {
            if (inventory.getStack(slot).isEmpty()) {
                return slot;
            }
        }

        return -1;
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
