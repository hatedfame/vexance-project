package wtf.vexance.modules.impl.player;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.ShulkerPreviewConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RoundRect;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;

public final class ShulkerPreview extends Module {
    private static final int columns = 9;
    private static final int rows = 3;
    private static final int slotSize = 18;
    private static final int padding = 6;
    private static final int titleHeight = 16;
    private static final int cursorGap = 12;
    private static final int hotbarOffset = 26;
    private static final int panelRound = 8;
    private static final int slotRound = 3;

    public ShulkerPreview() {
        super(3, "ShulkerPreview", "Показывает содержимое шалкера при наведении", 0xE599, false,
            Setting.check("Только с Shift", true),
            Setting.check("Показывать название", true),
            Setting.check("Показывать в мире", true));
    }

    @Override
    protected void sync() {
        ShulkerPreviewConfig.enabled = enabled;
        ShulkerPreviewConfig.onlyWithShift = settings.get(0).checked;
        ShulkerPreviewConfig.showName = settings.get(1).checked;
        ShulkerPreviewConfig.inWorld = settings.get(2).checked;
    }

    public static void drawHover(DrawContext context, ItemStack stack, int mouseX, int mouseY) {
        if (!canShow(stack)) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        int x = mouseX + cursorGap;
        int y = mouseY + cursorGap;

        if (x + panelWidth > width) {
            x = mouseX - panelWidth - cursorGap;
        }

        if (y + panelHeight > height) {
            y = mouseY - panelHeight - cursorGap;
        }

        drawPanel(context, stack, clamp(x, width, panelWidth), clamp(y, height, panelHeight));
    }

    public static void drawWorld(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;

        if (!ShulkerPreviewConfig.enabled || !ShulkerPreviewConfig.inWorld || player == null
            || client.currentScreen != null) {
            return;
        }

        ItemStack stack = player.getMainHandStack();

        if (!canShow(stack)) {
            stack = player.getOffHandStack();
        }

        if (!canShow(stack)) {
            return;
        }

        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        int x = (width - panelWidth) / 2;
        int y = height - hotbarOffset - panelHeight;
        drawPanel(context, stack, clamp(x, width, panelWidth), clamp(y, height, panelHeight));
    }

    private static int clamp(int value, int limit, int panelSize) {
        return Math.max(0, Math.min(limit - panelSize, value));
    }

    private static boolean canShow(ItemStack stack) {
        return ShulkerPreviewConfig.enabled && isShulker(stack) && hasContents(stack)
            && (!ShulkerPreviewConfig.onlyWithShift || isShiftDown());
    }

    public static boolean isShulker(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
            && blockItem.getBlock() instanceof ShulkerBoxBlock;
    }

    public static boolean hasContents(ItemStack stack) {
        for (ItemStack stored : contents(stack)) {
            if (!stored.isEmpty()) {
                return true;
            }
        }

        return false;
    }

    public static DefaultedList<ItemStack> contents(ItemStack stack) {
        DefaultedList<ItemStack> stored = DefaultedList.ofSize(columns * rows, ItemStack.EMPTY);
        ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);

        if (container != null) {
            container.copyTo(stored);
        }

        return stored;
    }

    private static void drawPanel(DrawContext context, ItemStack stack, int x, int y) {
        TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
        int width = panelWidth();
        int height = panelHeight();
        int header = ShulkerPreviewConfig.showName ? titleHeight : 0;

        RoundRect.draw(context, x - 1, y - 1, width + 2, height + 2, panelRound + 1,
            Ui.withAlpha(Theme.accent(), 70));
        RoundRect.draw(context, x, y, width, height, panelRound,
            Ui.withAlpha(0xFF0C0E14, 242));

        if (ShulkerPreviewConfig.showName) {
            String name = stack.getName().getString();
            RoundRect.draw(context, x + padding, y + 6, 3, 3, 1.5F, Theme.accent());
            context.drawText(renderer, name, x + padding + 7, y + padding,
                Ui.withAlpha(Theme.textColor(), 235), false);
        }

        DefaultedList<ItemStack> stored = contents(stack);
        int gridX = x + padding;
        int gridY = y + padding + header;

        for (int index = 0; index < stored.size(); index++) {
            int slotX = gridX + (index % columns) * slotSize;
            int slotY = gridY + (index / columns) * slotSize;
            RoundRect.draw(context, slotX, slotY, slotSize - 1, slotSize - 1, slotRound,
                Ui.withAlpha(0xFF05060A, 190));

            ItemStack storedStack = stored.get(index);

            if (!storedStack.isEmpty()) {
                context.drawItem(storedStack, slotX + 1, slotY + 1);
                context.drawStackOverlay(renderer, storedStack, slotX + 1, slotY + 1);
            }
        }
    }

    private static int panelWidth() {
        return padding * 2 + columns * slotSize - 1;
    }

    private static int panelHeight() {
        int header = ShulkerPreviewConfig.showName ? titleHeight : 0;
        return padding * 2 + header + rows * slotSize - 1;
    }

    private static boolean isShiftDown() {
        MinecraftClient client = MinecraftClient.getInstance();
        long handle = client.getWindow().getHandle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
            || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }
}
