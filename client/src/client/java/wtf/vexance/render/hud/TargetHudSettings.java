package wtf.vexance.render.hud;

import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class TargetHudSettings {
    private static final String[] labels = {"Эффекты", "Шанс победы"};

    private static boolean open;
    private static float appear;
    private static long lastNanos;
    private static float panelX;
    private static float panelY;
    private static float panelW;
    private static float panelH;
    private static float rowH;
    private static final float[] rowsY = new float[labels.length];

    private static MsdfFont textFont;

    private TargetHudSettings() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static void toggle() {
        open = !open;
    }

    public static void close() {
        open = false;
    }

    public static void draw(Matrix4f matrix) {
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        appear = Motion.damp(appear, open ? 1.0F : 0.0F, 11.0F, delta);

        if (!open && appear < 0.02F) {
            appear = 0.0F;
            lastNanos = 0L;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }

        if (textFont == null) {
            return;
        }

        float scale = Ui.scale;
        float ease = appear * appear * (3.0F - 2.0F * appear);
        float slide = (1.0F - ease) * 8.0F * scale;
        float padding = 9.0F * scale;
        rowH = 20.0F * scale;
        float size = 11.5F * scale;
        float check = 12.0F * scale;
        float radius = 6.0F * scale;
        float widest = 0.0F;

        for (String label : labels) {
            widest = Math.max(widest, Ui.width(textFont, label, size));
        }

        panelW = padding * 2.0F + widest + check + 4.0F * scale;
        panelH = padding * 2.0F + rowH * labels.length;

        float anchorX = TargetHud.positionX();
        float below = TargetHud.positionY();
        panelX = Math.max(0.0F, Math.min(RenderUtil.scaledWidth() - panelW, anchorX));
        panelY = below + panelH <= RenderUtil.scaledHeight()
            ? below
            : Math.max(0.0F, TargetHud.positionTop() - panelH - 6.0F * scale);
        panelY += slide;

        panel(matrix, panelX, panelY, panelW, panelH, radius, HudConfig.blurEnabled, ease);

        for (int i = 0; i < labels.length; i++) {
            float rowY = panelY + padding + rowH * i;
            rowsY[i] = rowY;
            boolean checked = value(i);
            float centerY = rowY + rowH / 2.0F;
            int color = checked ? Theme.hudText() : Theme.hudTextDim();
            Ui.text(matrix, textFont, labels[i], panelX + padding,
                Ui.textTop(textFont, centerY, size), size, Ui.withAlpha(color,
                    Math.round((color >>> 24) * ease)));

            float checkX = panelX + panelW - padding - check;
            RenderUtil.drawRoundedRect(matrix, checkX, centerY - check / 2.0F, check, check,
                check / 3.0F, Ui.withAlpha(Theme.hudText(), Math.round((checked ? 64 : 28) * ease)));

            if (checked) {
                float inner = check / 2.0F;
                RenderUtil.drawRoundedRect(matrix, checkX + (check - inner) / 2.0F,
                    centerY - inner / 2.0F, inner, inner, inner / 2.0F,
                    Ui.withAlpha(Theme.accent(), Math.round(255.0F * ease)));
            }
        }
    }

    public static int containsRow(double x, double y) {
        if (!open) {
            return -1;
        }

        for (int i = 0; i < labels.length; i++) {
            if (y >= rowsY[i] && y < rowsY[i] + rowH && x >= panelX && x <= panelX + panelW) {
                return i;
            }
        }

        return -1;
    }

    public static boolean within(double x, double y) {
        return open && x >= panelX && y >= panelY && x <= panelX + panelW && y <= panelY + panelH;
    }

    public static void clickRow(int row) {
        switch (row) {
            case 0 -> HudConfig.targetHudShowEffects = !HudConfig.targetHudShowEffects;
            case 1 -> HudConfig.targetHudShowWinChance = !HudConfig.targetHudShowWinChance;
        }
    }

    private static boolean value(int row) {
        return switch (row) {
            case 0 -> HudConfig.targetHudShowEffects;
            case 1 -> HudConfig.targetHudShowWinChance;
            default -> false;
        };
    }

    private static void panel(Matrix4f matrix, float x, float y, float width, float height,
        float radius, boolean blur, float ease) {
        if (blur) {
            RenderUtil.drawBlur(matrix, x, y, width, height, radius, HudConfig.blurStrength);
        }

        RenderUtil.drawRoundedRect(matrix, x - Ui.scale, y - Ui.scale, width + 2.0F * Ui.scale,
            height + 2.0F * Ui.scale, radius + Ui.scale,
            Ui.withAlpha(Theme.hudBorder(), Math.round(26.0F * ease)));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * ease)));
    }
}
