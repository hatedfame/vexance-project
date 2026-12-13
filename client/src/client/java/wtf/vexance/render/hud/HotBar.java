package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class HotBar {
    private static final int slotCount = 9;
    private static final float padding = 10.0F;
    private static final float slotSize = 28.0F;
    private static final float slotGap = 4.0F;
    private static final float meterHeight = 12.0F;
    private static final float meterGap = 5.0F;
    private static final float levelWidth = 38.0F;
    private static final float levelGap = 8.0F;
    private static final float bottomMargin = 4.0F;
    private static final float radius = 14.0F;
    private static final char iconHeart = '\uE356';
    private static final char iconFood = '\uE24F';
    private static final float foodMax = 20.0F;
    private static final float tooltipHold = 1.7F;
    private static final float tooltipLift = 13.0F;
    private static final int tooltipShadow = 0xB3000000;
    private static final float itemInset = 3.0F;

    private static MsdfFont textFont;
    private static MsdfFont iconFont;
    private static final Motion.Spring appearSpring = new Motion.Spring();
    private static long lastNanos;
    private static float frameDelta = 0.016F;
    private static String tooltipName = "";
    private static String tooltipKey = "";
    private static float tooltipFade;
    private static float tooltipTimer;
    private static boolean ready;
    private static float scale;
    private static float panelX;
    private static float panelY;
    private static float panelW;
    private static float panelH;
    private static float meterY;
    private static float meterW;
    private static final float[] slotX = new float[slotCount];
    private static final float[] slotY = new float[slotCount];
    private static float slotSide;
    private static ClientPlayerEntity player;

    private HotBar() {
    }

    public static void prepare() {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        frameDelta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        boolean active = HudConfig.hudEnabled && HudConfig.hotBarEnabled
            && client.world != null && client.player != null
            && HudScreens.visible(client.currentScreen);
        float appear = appearSpring.step(active ? 1.0F : 0.0F, 170.0F, 22.0F, frameDelta);
        ready = appear > 0.02F && client.player != null;

        if (!ready) {
            appearSpring.set(0.0F);
            lastNanos = 0L;
            player = null;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
        }

        if (textFont == null || iconFont == null) {
            ready = false;
            return;
        }

        player = client.player;
        scale = HudSkin.scale();
        float ease = Motion.smoothstep(Math.min(1.0F, appear));
        float pad = padding * scale;
        slotSide = slotSize * scale;
        float gap = slotGap * scale;
        float contentW = slotCount * slotSide + (slotCount - 1) * gap;
        panelW = contentW + pad * 2.0F;
        panelH = pad * 2.0F + meterHeight * scale + meterGap * scale + slotSide;
        panelX = (RenderUtil.scaledWidth() - panelW) / 2.0F;
        panelY = RenderUtil.scaledHeight() - panelH - bottomMargin * scale
            - (1.0F - ease) * 8.0F * scale;
        meterY = panelY + pad;
        meterW = (contentW - levelWidth * scale - levelGap * scale * 2.0F) / 2.0F;
        float slotYValue = meterY + meterHeight * scale + meterGap * scale;

        for (int index = 0; index < slotCount; index++) {
            slotX[index] = panelX + pad + index * (slotSide + gap);
            slotY[index] = slotYValue;
        }
    }

    public static boolean ready() {
        return ready && player != null;
    }

    public static boolean itemVisible(int index) {
        return ready() && index >= 0 && index < slotCount && !player.getInventory()
            .getStack(index).isEmpty();
    }

    public static ItemStack stack(int index) {
        return player.getInventory().getStack(index);
    }

    public static float[] itemRect(int index) {
        return new float[]{slotX[index] + itemInset * scale, slotY[index] + itemInset * scale,
            slotSide - itemInset * scale * 2.0F};
    }

    public static void renderBackdrop(Matrix4f matrix) {
        if (!ready) {
            return;
        }

        float appear = Math.min(1.0F, Math.max(0.0F, appearSpring.value));
        float ease = Motion.smoothstep(appear);
        int borderAlpha = Math.round(11.0F * ease);

        HudSkin.drawPanel(matrix, panelX, panelY, panelW, panelH, radius * scale, ease);

        RenderUtil.drawRoundedRect(matrix, panelX - scale, panelY - scale,
            panelW + 2.0F * scale, panelH + 2.0F * scale, radius * scale + scale,
            Ui.withAlpha(Theme.hudBorder(), borderAlpha));

        float healthRatio = player.getMaxHealth() <= 0.0F ? 0.0F
            : player.getHealth() / player.getMaxHealth();
        float foodRatio = player.getHungerManager().getFoodLevel() / foodMax;
        float healthX = panelX + padding * scale;
        float levelX = healthX + meterW + levelGap * scale;
        float foodX = levelX + levelWidth * scale + levelGap * scale;

        drawMeter(matrix, iconHeart, Integer.toString(Math.round(player.getHealth())),
            healthX, meterY, meterW, healthRatio,
            Ui.mix(Theme.danger(), Theme.accent(), Motion.clamp01(healthRatio)), ease);
        drawMeter(matrix, iconFood, Integer.toString(player.getHungerManager().getFoodLevel()),
            foodX, meterY, meterW, foodRatio, Theme.accent(), ease);
        drawLevel(matrix, levelX, meterY, levelWidth * scale, meterHeight * scale, ease);

        for (int index = 0; index < slotCount; index++) {
            drawSlotBase(matrix, slotX[index], slotY[index], slotSide, scale,
                index == player.getInventory().getSelectedSlot(), ease);
        }
    }

    public static void renderOverlay(Matrix4f matrix) {
        if (!ready) {
            return;
        }

        float appear = Math.min(1.0F, Math.max(0.0F, appearSpring.value));
        float ease = Motion.smoothstep(appear);
        PlayerInventory inventory = player.getInventory();
        int selected = inventory.getSelectedSlot();
        int selectedAlpha = Math.round(190.0F * ease);

        for (int index = 0; index < slotCount; index++) {
            if (index == selected) {
                RenderUtil.drawRoundedRect(matrix, slotX[index] - scale, slotY[index] - scale,
                    slotSide + 2.0F * scale, slotSide + 2.0F * scale,
                    4.0F * scale + scale,
                    Ui.withAlpha(Theme.accent(), selectedAlpha));
            }

            drawSlotContent(matrix, inventory.getStack(index), slotX[index], slotY[index],
                slotSide, scale, ease);
        }

        updateTooltip(inventory, selected);
        drawTooltip(matrix, panelX + panelW / 2.0F, panelY, scale, ease);
    }

    private static void updateTooltip(PlayerInventory inventory, int selected) {
        ItemStack stack = inventory.getStack(selected);
        String name = stack.isEmpty() ? "" : stack.getName().getString();
        String key = selected + "|" + name;

        if (!key.equals(tooltipKey)) {
            tooltipKey = key;
            tooltipName = name;
            tooltipTimer = name.isEmpty() ? 0.0F : tooltipHold;
        }

        tooltipTimer = Math.max(0.0F, tooltipTimer - frameDelta);
        float target = tooltipName.isEmpty() || tooltipTimer <= 0.0F ? 0.0F : 1.0F;
        tooltipFade = Motion.damp(tooltipFade, target, 13.0F, frameDelta);

        if (tooltipFade < 0.01F && target == 0.0F) {
            tooltipFade = 0.0F;
        }
    }

    private static void drawTooltip(Matrix4f matrix, float centerX, float panelTop, float scale,
        float ease) {
        if (tooltipFade < 0.01F || tooltipName.isEmpty()) {
            return;
        }

        float size = 9.0F * scale;
        float textW = Ui.width(textFont, tooltipName, size);
        float x = centerX - textW / 2.0F;
        float y = panelTop - tooltipLift * scale - (1.0F - ease) * 8.0F * scale;
        float alpha = tooltipFade * ease;

        Ui.text(matrix, textFont, tooltipName, x,
            Ui.textTop(textFont, y + 0.8F * scale, size), size,
            Ui.withAlpha(tooltipShadow, Math.round(alpha * 210.0F)));
        Ui.text(matrix, textFont, tooltipName, x, Ui.textTop(textFont, y, size), size,
            Ui.withAlpha(Theme.hudText(), Math.round(245.0F * alpha)));
    }

    private static void drawMeter(Matrix4f matrix, char icon, String value, float x, float y,
        float width, float ratio, int color, float alpha) {
        float iconSize = 8.0F * scale;
        float valueSize = 6.5F * scale;
        float valueW = Ui.width(textFont, value, valueSize);
        float barX = x + iconSize + 3.0F * scale;
        float barW = Math.max(4.0F * scale, width - iconSize - 3.0F * scale - valueW - 4.0F * scale);
        float centerY = y + meterHeight * scale / 2.0F;
        float barH = 5.0F * scale;
        float barY = centerY - barH / 2.0F;
        float clamped = Motion.clamp01(ratio);

        Ui.glyph(matrix, iconFont, String.valueOf(icon), x + iconSize / 2.0F, centerY, iconSize,
            Ui.withAlpha(color, Math.round(230.0F * alpha)));
        RenderUtil.drawRoundedRect(matrix, barX, barY, barW, barH, barH / 2.0F,
            Ui.withAlpha(Theme.hudKeyBg(), Math.round(200.0F * alpha)));

        float fillW = barW * clamped;

        if (fillW > barH) {
            RenderUtil.drawRoundedRect(matrix, barX, barY, fillW, barH, barH / 2.0F,
                Ui.withAlpha(color, Math.round(235.0F * alpha)));
        }

        Ui.text(matrix, textFont, value, x + width - valueW,
            Ui.textTop(textFont, centerY, valueSize), valueSize,
            Ui.withAlpha(Theme.hudText(), Math.round(225.0F * alpha)));
    }

    private static void drawLevel(Matrix4f matrix, float x, float y, float width, float height,
        float alpha) {
        float clamped = Motion.clamp01(player.experienceProgress);
        String level = Integer.toString(Math.max(0, player.experienceLevel));
        float size = 7.0F * scale;
        float valueW = Ui.width(textFont, level, size);
        float centerY = y + height / 2.0F;
        float radius = height / 2.0F;

        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.hudKeyBg(), Math.round(210.0F * alpha)));

        float fillW = width * clamped;

        if (fillW > radius * 2.0F) {
            RenderUtil.drawRoundedRect(matrix, x, y, fillW, height, radius,
                Ui.withAlpha(Theme.accent(), Math.round(210.0F * alpha)));
        }

        Ui.text(matrix, textFont, level, x + (width - valueW) / 2.0F,
            Ui.textTop(textFont, centerY, size), size,
            Ui.withAlpha(Theme.hudText(), Math.round(235.0F * alpha)));
    }

    private static void drawSlotBase(Matrix4f matrix, float x, float y, float size, float scale,
        boolean selected, float alpha) {
        float round = 4.0F * scale;
        RenderUtil.drawRoundedRect(matrix, x, y, size, size, round,
            Ui.withAlpha(selected ? Ui.mix(Theme.hudKeyBg(), Theme.accent(), 0.35F)
                : Theme.hudKeyBg(), Math.round((selected ? 235.0F : 195.0F) * alpha)));
    }

    private static void drawSlotContent(Matrix4f matrix, ItemStack stack, float x, float y,
        float size, float scale, float alpha) {
        if (stack.isEmpty()) {
            return;
        }

        if (stack.getCount() > 1) {
            String count = Integer.toString(stack.getCount());
            float countSize = 6.5F * scale;
            float countW = Ui.width(textFont, count, countSize);
            Ui.text(matrix, textFont, count, x + size - countW - 2.5F * scale,
                Ui.textTop(textFont, y + size - 5.0F * scale, countSize), countSize,
                Ui.withAlpha(Theme.hudText(), Math.round(235.0F * alpha)));
        }

        if (stack.isDamageable() && stack.getMaxDamage() > 0) {
            float ratio = 1.0F - stack.getDamage() / (float) stack.getMaxDamage();
            float barW = size - 6.0F * scale;
            float barH = 1.8F * scale;
            float barX = x + 3.0F * scale;
            float barY = y + size - 3.0F * scale;
            RenderUtil.drawRoundedRect(matrix, barX, barY, barW, barH, barH / 2.0F,
                Ui.withAlpha(Theme.hudKeyBg(), Math.round(200.0F * alpha)));
            RenderUtil.drawRoundedRect(matrix, barX, barY, barW * ratio, barH, barH / 2.0F,
                Ui.withAlpha(Ui.mix(Theme.danger(), Theme.accent(), ratio), Math.round(235.0F * alpha)));
        }
    }
}
