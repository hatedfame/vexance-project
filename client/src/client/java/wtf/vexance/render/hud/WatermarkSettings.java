package wtf.vexance.render.hud;

import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class WatermarkSettings {
    private static final String[] styles = {"Vexance", "delta", "monoton"};
    private static final int rowStyle = 0;
    private static final int rowUsername = 1;
    private static final int rowUuid = 2;
    private static final int rowFps = 3;
    private static final int rowPing = 4;
    private static final int rowStatsSeparate = 5;
    private static final String[] labels =
        {"Стиль", "Ник", "UUID", "FPS", "Пинг", "FPS и пинг отдельно", "Без блюра"};
    private static final int rowBlur = labels.length - 1;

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

    private WatermarkSettings() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static boolean active() {
        return open || appear > 0.02F;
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
        float valueW = Ui.width(textFont, styles[styles.length - 1], size * 0.82F);
        float labelW = 0.0F;

        for (String label : labels) {
            labelW = Math.max(labelW, Ui.width(textFont, label, size));
        }

        panelW = padding * 2.0F + labelW + valueW + check + 8.0F * scale;
        panelH = padding * 2.0F + rowH * labels.length;

        float anchorX = Watermark.positionX();
        float below = Watermark.positionY();
        panelX = Math.max(0.0F, Math.min(RenderUtil.scaledWidth() - panelW, anchorX));
        panelY = below + panelH <= RenderUtil.scaledHeight()
            ? below
            : Math.max(0.0F, Watermark.positionTop() - panelH - 6.0F * scale);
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

            float right = panelX + panelW - padding;

            if (i == rowStyle) {
                String style = styles[Math.floorMod(HudConfig.watermarkStyle, styles.length)];
                float styleSize = size * 0.82F;
                int styleAlpha = Math.round((Theme.accent() >>> 24) * ease);
                Ui.text(matrix, textFont, style, right - valueW,
                    Ui.textTop(textFont, centerY, styleSize), styleSize,
                    Ui.withAlpha(Theme.accent(), styleAlpha));
                continue;
            }

            float checkX = right - check;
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
        if (row == rowStyle) {
            HudConfig.watermarkStyle =
                Math.floorMod(HudConfig.watermarkStyle + 1, styles.length);
        } else if (row == rowUsername) {
            HudConfig.watermarkShowUsername = !HudConfig.watermarkShowUsername;
        } else if (row == rowUuid) {
            HudConfig.watermarkShowUuid = !HudConfig.watermarkShowUuid;
        } else if (row == rowFps) {
            HudConfig.watermarkShowFps = !HudConfig.watermarkShowFps;
        } else if (row == rowPing) {
            HudConfig.watermarkShowPing = !HudConfig.watermarkShowPing;
        } else if (row == rowStatsSeparate) {
            HudConfig.watermarkStatsSeparate = !HudConfig.watermarkStatsSeparate;
        } else if (row == rowBlur) {
            HudConfig.blurEnabled = !HudConfig.blurEnabled;
        }
    }

    private static boolean value(int row) {
        return switch (row) {
            case rowStyle -> true;
            case rowUsername -> HudConfig.watermarkShowUsername;
            case rowUuid -> HudConfig.watermarkShowUuid;
            case rowFps -> HudConfig.watermarkShowFps;
            case rowPing -> HudConfig.watermarkShowPing;
            case rowStatsSeparate -> HudConfig.watermarkStatsSeparate;
            default -> !HudConfig.blurEnabled;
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
