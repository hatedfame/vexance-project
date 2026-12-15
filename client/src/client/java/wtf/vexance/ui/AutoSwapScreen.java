package wtf.vexance.ui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.impl.player.AutoSwap;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.shape.ShapePipeline;

public final class AutoSwapScreen extends Screen {
    private static final int dimColor = 0x99000000;
    private static final int sectorAlpha = 225;
    private static final int hoveredAlpha = 240;
    private static final int innerRadius = 26;
    private static final int arcStepsPerSector = 16;
    private static final float iconScale = 3.0F;
    private static final int centerIconScale = 3;
    private static final float hoverAnimSpeed = 3.5F;
    private static final float openDuration = 0.28F;
    private static final float sectorAppearDuration = 0.25F;
    private static final long staggerNanos = 45_000_000L;
    private static final long ghostDurationNanos = 180_000_000L;
    private static final long addCloseNanos = 280_000_000L;
    private static final long swapCloseNanos = 190_000_000L;
    private static final int hintColor = 0xFFAAAAAA;

    private record Ghost(ItemStack stack, double startDegrees, double endDegrees,
        long startedAtNanos) {
    }

    private final AutoSwap module;
    private final float[] hoverBlends = new float[AutoSwap.maxEntries];
    private final long[] appearStarts = new long[AutoSwap.maxEntries];
    private final List<Ghost> ghosts = new ArrayList<>();
    private int hovered = -1;
    private long openAtNanos;
    private long lastNanos;
    private long closingStartedAt;
    private long closeDurationNanos;

    public AutoSwapScreen(AutoSwap module) {
        super(Text.literal("AutoSwap"));
        this.module = module;
    }

    @Override
    protected void init() {
        super.init();
        openAtNanos = System.nanoTime();

        for (int index = 0; index < module.entries().size(); index++) {
            appearStarts[index] = openAtNanos + index * staggerNanos;
        }

        GLFW.glfwSetInputMode(MinecraftClient.getInstance().getWindow().getHandle(),
            GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(MinecraftClient.getInstance().getWindow().getHandle(),
            GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        super.removed();
    }

    @Override
    public void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();

        if (closingStartedAt != 0L) {
            if (now - closingStartedAt >= closeDurationNanos) {
                client.setScreen(null);
            }

            return;
        }

        if (!module.bindHeld(client)) {
            boolean deleteMode = InputUtil.isKeyPressed(client.getWindow(),
                GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
            boolean wasAdd = hovered < 0 || module.entryAt(hovered) == null;

            if (deleteMode && hovered >= 0) {
                spawnGhost(hovered);
            }

            module.confirmSelection(hovered, deleteMode);

            if (wasAdd && !deleteMode) {
                int added = module.entries().size() - 1;

                if (added >= 0 && added < appearStarts.length) {
                    appearStarts[added] = now;
                }
            }

            closingStartedAt = now;
            closeDurationNanos = wasAdd ? addCloseNanos : swapCloseNanos;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && hovered >= 0
            && module.entryAt(hovered) != null) {
            spawnGhost(hovered);
            module.removeEntry(hovered);
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_DELETE && hovered >= 0
            && module.entryAt(hovered) != null) {
            spawnGhost(hovered);
            module.removeEntry(hovered);
            return true;
        }

        return super.keyPressed(input);
    }

    private void spawnGhost(int index) {
        AutoSwap.WheelEntry entry = module.entryAt(index);

        if (entry == null) {
            return;
        }

        int count = Math.max(1, module.entries().size());
        double span = 360.0 / count;
        double start = -90.0 + index * span;
        ItemStack stack = module.representativeStack(entry).copy();
        ghosts.add(new Ghost(stack, start, start + span, System.nanoTime()));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float frameDelta = lastNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        int centerX = width / 2;
        int centerY = height / 2;
        double offsetX = mouseX - centerX;
        double offsetY = mouseY - centerY;
        int count = Math.max(1, module.entries().size());
        hovered = Math.hypot(offsetX, offsetY) < innerRadius ? -1 : sectorAt(offsetX, offsetY, count);

        for (int index = 0; index < hoverBlends.length; index++) {
            float target = index == hovered ? 1.0F : 0.0F;
            float current = hoverBlends[index];
            hoverBlends[index] = target + (current - target)
                * (float) Math.exp(-hoverAnimSpeed * frameDelta);
        }

        float openElapsed = openAtNanos == 0L ? 1.0F : (now - openAtNanos) / 1.0E9F;
        float openProgress = Math.min(1.0F, openElapsed / openDuration);
        float openX = openProgress - 1.0F;
        float openEase = 1.0F + 2.70158F * openX * openX * openX + 1.70158F * openX * openX;
        float closeScale = 1.0F;
        float closeAlpha = 1.0F;

        if (closingStartedAt != 0L) {
            float closing = Math.min(1.0F,
                (now - closingStartedAt) / (float) closeDurationNanos);
            closeScale = 1.0F - 0.2F * closing;
            closeAlpha = 1.0F - closing;
        }

        int animatedRadius = (int) (wheelRadius() * (0.55F + 0.45F * openEase) * closeScale);
        float openAlpha = Math.max(0.0F, Math.min(1.0F, openEase)) * closeAlpha;
        int hoveredCopy = hovered;
        int countCopy = count;
        List<Ghost> ghostCopy = new ArrayList<>(ghosts);
        RenderUtil.submit(() -> drawWheel(centerX, centerY, countCopy, hoveredCopy,
            animatedRadius, openAlpha, ghostCopy, now));
        RenderUtil.flush(false);
        drawIcons(context, centerX, centerY, count, animatedRadius, now);
        drawGhostIcons(context, centerX, centerY, now);
        drawTopName(context, centerX, centerY);
        drawBottomText(context, centerX);
    }

    private float sectorFactor(int sector, long now) {
        long start = appearStarts[sector];

        if (start == 0L) {
            return 1.0F;
        }

        float progress = Math.min(1.0F, Math.max(0.0F,
            (now - start) / 1.0E9F / sectorAppearDuration));
        float inverse = 1.0F - progress;
        return 1.0F - inverse * inverse * inverse;
    }

    private int sectorRadius(int sector, int radius, long now) {
        float factor = sectorFactor(sector, now);
        return innerRadius + (int) ((radius - innerRadius) * factor);
    }

    private void drawWheel(int centerX, int centerY, int count, int hoveredIndex, int radius,
        float openAlpha, List<Ghost> ghostList, long now) {
        Matrix4f matrix = RenderUtil.projection();
        ShapePipeline.quadRect(matrix, 0.0F, 0.0F, width, height, dimColor);
        double span = 360.0 / count;

        if (count == 1) {
            int singleColor = Ui.withAlpha(
                Ui.mix(Theme.hudSurfaceTop(), Theme.accent(), 0.18F),
                Math.round(sectorAlpha * openAlpha));
            ShapePipeline.circle(matrix, centerX, centerY, radius, singleColor);
        }

        for (int sector = 0; sector < count; sector++) {
            float factor = sectorFactor(sector, now);

            if (factor <= 0.01F) {
                continue;
            }

            double start = -90.0 + sector * span;
            int surface = sector % 2 == 0 ? Theme.hudSurfaceTop() : Theme.hudSurfaceBottom();
            int baseColor = Ui.mix(surface, Theme.accent(), sector % 2 == 0 ? 0.08F : 0.30F);
            float blend = hoveredIndex == sector ? hoverBlends[sector] : 0.0F;
            int color = Ui.mix(Ui.withAlpha(baseColor, sectorAlpha), Theme.accent(),
                blend * 0.6F);
            int alpha = Math.round((sectorAlpha + (hoveredAlpha - sectorAlpha) * blend)
                * openAlpha);
            color = Ui.withAlpha(color & 0xFFFFFF, alpha);
            drawSector(matrix, centerX, centerY, sectorRadius(sector, radius, now),
                start, start + span, color);
        }

        for (Ghost ghost : ghostList) {
            float progress = Math.min(1.0F,
                (now - ghost.startedAtNanos()) / (float) ghostDurationNanos);
            int ghostRadius = innerRadius + (int) ((radius - innerRadius)
                * (1.0F - 0.45F * progress));
            int ghostColor = Ui.withAlpha(Ui.mix(Theme.hudKeyBg(), 0xFFFF5555, 0.55F),
                Math.round(200.0F * (1.0F - progress) * openAlpha));
            drawSector(matrix, centerX, centerY, ghostRadius, ghost.startDegrees(),
                ghost.endDegrees(), ghostColor);
        }

        ShapePipeline.ring(matrix, centerX, centerY, radius, 2.0F,
            Ui.withAlpha(Theme.hudBorder(), Math.round(200.0F * openAlpha)));
        int centerColor = hoveredIndex < 0 ? Theme.accent() : Theme.hudKeyBg();
        ShapePipeline.circle(matrix, centerX, centerY, innerRadius,
            Ui.withAlpha(centerColor, Math.round((hoveredIndex < 0 ? 235 : sectorAlpha) * openAlpha)));
    }

    private void drawSector(Matrix4f matrix, int centerX, int centerY, int radius,
        double startDegrees, double endDegrees, int color) {
        float overlap = 0.015F;
        ShapePipeline.pie(matrix, centerX, centerY, radius,
            (float) Math.toRadians(startDegrees) - overlap,
            (float) Math.toRadians(endDegrees) + overlap, color);
    }

    private void drawIcons(DrawContext context, int centerX, int centerY, int count, int radius,
        long now) {
        MinecraftClient client = MinecraftClient.getInstance();
        double span = 360.0 / count;

        for (int sector = 0; sector < count; sector++) {
            float factor = sectorFactor(sector, now);

            if (factor <= 0.01F) {
                continue;
            }

            int sectorOuter = sectorRadius(sector, radius, now);
            int iconX = centerX;
            int iconY = centerY;

            if (count > 1) {
                double angle = Math.toRadians(-90.0 + (sector + 0.5) * span);
                int iconDistance = (innerRadius + sectorOuter) / 2;
                iconX = centerX + (int) Math.round(Math.cos(angle) * iconDistance);
                iconY = centerY + (int) Math.round(Math.sin(angle) * iconDistance);
            }

            AutoSwap.WheelEntry entry = module.entryAt(sector);

            if (entry != null) {
                ItemStack stack = module.representativeStack(entry);

                if (!stack.isEmpty()) {
                    float scale = iconScale * (0.5F + 0.5F * factor)
                        * (1.0F + 0.3F * hoverBlends[sector]);
                    drawItemScaled(context, stack, iconX, iconY, scale);
                }
            } else {
                String plus = "+";
                context.drawText(textRenderer, plus, iconX - textRenderer.getWidth(plus) / 2,
                    iconY - 4, 0xFFFFFFFF, true);
            }
        }

        if (count != 1 && client.player != null
            && !client.player.getOffHandStack().isEmpty()) {
            drawItemScaled(context, client.player.getOffHandStack(), centerX, centerY,
                centerIconScale);
        }
    }

    private void drawGhostIcons(DrawContext context, int centerX, int centerY, long now) {
        int radius = wheelRadius();
        Iterator<Ghost> iterator = ghosts.iterator();

        while (iterator.hasNext()) {
            Ghost ghost = iterator.next();
            float progress = (now - ghost.startedAtNanos()) / (float) ghostDurationNanos;

            if (progress >= 1.0F) {
                iterator.remove();
                continue;
            }

            int ghostRadius = innerRadius + (int) ((radius - innerRadius)
                * (1.0F - 0.45F * progress));
            double midAngle = Math.toRadians(
                (ghost.startDegrees() + ghost.endDegrees()) * 0.5);
            int iconDistance = (innerRadius + ghostRadius) / 2;
            int iconX = centerX + (int) Math.round(Math.cos(midAngle) * iconDistance);
            int iconY = centerY + (int) Math.round(Math.sin(midAngle) * iconDistance);
            drawItemScaled(context, ghost.stack(), iconX, iconY,
                iconScale * (1.0F - 0.5F * progress));
        }
    }

    private void drawTopName(DrawContext context, int centerX, int centerY) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null) {
            return;
        }

        ItemStack offhand = client.player.getOffHandStack();
        int topY = Math.max(10, centerY - wheelRadius() - 40);

        if (offhand.isEmpty()) {
            String empty = "Запасная рука пуста";
            context.drawText(textRenderer, empty, centerX - textRenderer.getWidth(empty) / 2,
                topY, hintColor, true);
            return;
        }

        Text name = offhand.getName();
        int nameWidth = textRenderer.getWidth(name);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(centerX, topY);
        context.getMatrices().scale(2.0F, 2.0F);
        context.drawText(textRenderer, name, -nameWidth / 2, 0, 0xFFFFFFFF, true);
        context.getMatrices().popMatrix();
    }

    private void drawBottomText(DrawContext context, int centerX) {
        String hint;
        AutoSwap.WheelEntry entry = hovered >= 0 ? module.entryAt(hovered) : null;

        if (hovered < 0) {
            hint = "Отпусти в центре — добавить предмет из руки";
        } else if (entry != null) {
            hint = "Отпусти — свап · Shift+отпусти / ПКМ — удалить";
        } else {
            hint = "Отпусти — добавить предмет из руки в этот слот";
        }

        context.drawText(textRenderer, hint, centerX - textRenderer.getWidth(hint) / 2,
            height - 24, hintColor, true);
    }

    private void drawItemScaled(DrawContext context, ItemStack stack, int centerX, int centerY,
        float scale) {
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(centerX - 8 * scale, centerY - 8 * scale);
        context.getMatrices().scale(scale, scale);
        context.drawItem(stack, 0, 0);
        context.getMatrices().popMatrix();
    }

    private int wheelRadius() {
        return Math.max(64, Math.min(120, Math.min(width, height) / 4));
    }

    private int sectorAt(double offsetX, double offsetY, int count) {
        double degrees = Math.toDegrees(Math.atan2(offsetY, offsetX)) + 90.0;
        double normalized = degrees - Math.floor(degrees / 360.0) * 360.0;
        int sector = (int) Math.floor(normalized / (360.0 / count));
        return Math.min(count - 1, Math.max(0, sector));
    }
}
