package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.shape.ShapePipeline;
import wtf.vexance.render.msdf.MsdfFont;

public final class HudSkin {
    private static final float headerHeight = 38.4F;
    private static final float headerGap = 7.2F;
    private static final float inlineHeaderHeight = 21.0F;
    private static final float inlineTitleSize = 9.2F;
    private static final float inlineIconSize = 8.4F;
    private static final float inlinePadding = 4.0F;
    public static final float chipPadding = 9.6F;
    public static final float chipIcon = 19.2F;
    public static final float chipIconGap = 7.2F;
    public static final float chipRadius = 14.4F;
    public static final float chipText = 16.8F;

    public static final float panelRadius = 14.4F;
    public static final float panelPadding = 9.6F;
    public static final float panelMinWidth = 240.0F;
    public static final float rowPitch = 24.0F;
    public static final float rowText = 14.4F;
    public static final float rowIconImage = 19.2F;
    public static final float rowIconGlyph = 14.4F;
    public static final float rowInset = 4.8F;
    public static final float rowTextLeft = 26.4F;
    public static final float rowBarHeight = 1.8F;
    public static final float rowBarDrop = 7.8F;

    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private HudSkin() {
    }

    public static boolean system() {
        return HudConfig.hudStyle == HudConfig.hudSystem;
    }

    public static boolean standard() {
        return HudConfig.hudStyle == HudConfig.hudStandard;
    }

    public static float inlineHead(float scale) {
        return standard() ? inlineHeaderHeight * scale : 0.0F;
    }

    public static float scale() {
        float factor = MinecraftClient.getInstance().getWindow().getScaleFactor();
        return 1.0F / Math.max(1.0F, factor);
    }

    public static float m(float base, float system) {
        return system() ? system : base;
    }

    public static float radius(float base) {
        return m(base, panelRadius);
    }

    public static float padding(float base) {
        return m(base, panelPadding);
    }

    public static float minWidth(float base) {
        return m(base, panelMinWidth);
    }

    public static float pitch(float base) {
        return m(base, rowPitch);
    }

    public static float textSize(float base) {
        return m(base, rowText);
    }

    public static float head(float scale) {
        return system() ? (headerHeight + headerGap) * scale : 0.0F;
    }

    public static boolean celestial() {
        return HudConfig.hudStyle == HudConfig.hudCelestial;
    }

    public static void drawPanel(Matrix4f matrix, float x, float y, float width, float height,
        float round, float fade) {
        if (celestial()) {
            float celestialRound = Math.min(round, 10.0F);

            if (HudConfig.blurEnabled) {
                RenderUtil.drawBlur(matrix, x, y, width, height, celestialRound,
                    HudConfig.blurStrength);
            }

            RenderUtil.drawRoundedGradient(matrix, x, y, width, height, celestialRound,
                Ui.withAlpha(Theme.hudSurfaceTop(), Math.round(165.0F * fade)),
                Ui.withAlpha(Theme.hudSurfaceBottom(), Math.round(165.0F * fade)));
            ShapePipeline.outline(matrix, x, y, width, height, celestialRound, 1.2F,
                Ui.withAlpha(hueShiftedAccent(), Math.round(200.0F * fade)));
            return;
        }

        if (HudConfig.blurEnabled) {
            RenderUtil.drawBlur(matrix, x, y, width, height, round, HudConfig.blurStrength);
        }

        RenderUtil.drawRoundedRect(matrix, x, y, width, height, round,
            Ui.withAlpha(Theme.hudSurface(), Math.round(128.0F * fade)));
    }

    public static float widen(float width, String title, char glyph, float scale) {
        if (system()) {
            float floor = Math.max(headerWidth(title, glyph, scale), panelMinWidth * scale);
            return Math.max(width, floor);
        }

        if (standard()) {
            float paddingPx = inlinePadding * scale;
            float icon = glyph == 0 ? 0.0F
                : inlineIconSize * scale + chipIconGap * scale * 0.6F;
            float head = Ui.width(font(), title, inlineTitleSize * scale);
            return Math.max(width, paddingPx * 2.0F + icon + head);
        }

        return width;
    }

    public static float headerWidth(String title, char glyph, float scale) {
        float text = Ui.width(font(), title, chipText * scale);
        float icon = glyph == 0 ? 0.0F : chipIcon * scale + chipIconGap * scale;
        return chipPadding * scale + icon + text + chipPadding * scale;
    }

    public static void drawHeader(Matrix4f matrix, float contentX, float contentWidth, float top,
        float scale, float fade, String title, char glyph) {
        float chipH = headerHeight * scale;
        float chipW = headerWidth(title, glyph, scale);
        float chipX = contentX + Math.max(0.0F, (contentWidth - chipW) / 2.0F);
        float centerY = top + chipH / 2.0F;

        drawPanel(matrix, chipX, top, chipW, chipH, chipRadius * scale, fade);

        float plate = chipIcon * scale;
        float gap = chipIconGap * scale;
        float blockWidth = (glyph == 0 ? 0.0F : plate + gap)
            + Ui.width(font(), title, chipText * scale);
        float blockX = chipX + (chipW - blockWidth) / 2.0F;

        if (glyph != 0) {
            Ui.glyph(matrix, iconFont(), String.valueOf(glyph), blockX + plate / 2.0F,
                centerY, chipIcon * scale,
                Ui.withAlpha(Theme.hudTextDim(), Math.round(255.0F * fade)));
            blockX += plate + gap;
        }

        Ui.text(matrix, font(), title, blockX, Ui.textTop(font(), centerY, chipText * scale),
            chipText * scale, Ui.withAlpha(Theme.hudText(), Math.round(240.0F * fade)));
    }

    public static void drawInlineHeader(Matrix4f matrix, float x, float width, float top,
        float scale, float fade, String title, char glyph) {
        if (!standard()) {
            return;
        }

        float paddingPx = inlinePadding * scale;
        float centerY = top + inlineHeaderHeight * scale / 2.0F;
        float cursor = x + paddingPx;

        if (glyph != 0) {
            Ui.glyph(matrix, iconFont(), String.valueOf(glyph), cursor + inlineIconSize * scale / 2.0F,
                centerY, inlineIconSize * scale,
                Ui.withAlpha(Theme.accent(), Math.round(215.0F * fade)));
            cursor += inlineIconSize * scale + chipIconGap * scale * 0.6F;
        }

        Ui.text(matrix, font(), title, cursor,
            Ui.textTop(font(), centerY, inlineTitleSize * scale), inlineTitleSize * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(240.0F * fade)));

        RenderUtil.drawRoundedRect(matrix, x + paddingPx, top + inlineHeaderHeight * scale - 0.5F,
            width - paddingPx * 2.0F, 0.8F, 0.4F,
            Ui.withAlpha(Theme.hudBorder(), Math.round(120.0F * fade)));
    }

    private static MsdfFont font() {
        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }

        return textFont;
    }

    private static MsdfFont iconFont() {
        if (iconFont == null) {
            iconFont = Msdf.font("icons");
        }

        return iconFont;
    }

    private static int hueShiftedAccent() {
        int accent = Theme.accent();
        float red = (accent >> 16 & 0xFF) / 255.0F;
        float green = (accent >> 8 & 0xFF) / 255.0F;
        float blue = (accent & 0xFF) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;
        float light = (max + min) / 2.0F;
        float hue = 0.0F;
        float saturation = 0.0F;

        if (delta > 0.0F) {
            saturation = delta / (1.0F - Math.abs(2.0F * light - 1.0F));

            if (max == red) {
                hue = (green - blue) / delta;
            } else if (max == green) {
                hue = (blue - red) / delta + 2.0F;
            } else {
                hue = (red - green) / delta + 4.0F;
            }

            hue /= 6.0F;
            hue -= (float) Math.floor(hue);
        }

        float shift = ((System.nanoTime() / 1.0E9F * 45.0F) % 360.0F) / 360.0F;
        float shifted = hue + shift;
        shifted -= (float) Math.floor(shifted);
        return hslToRgb(shifted, saturation, light);
    }

    private static int hslToRgb(float hue, float saturation, float light) {
        float chroma = (1.0F - Math.abs(2.0F * light - 1.0F)) * saturation;
        float segment = hue * 6.0F;
        float middle = chroma * (1.0F - Math.abs(segment % 2.0F - 1.0F));
        float offset = light - chroma / 2.0F;
        float red;
        float green;
        float blue;

        if (segment < 1.0F) {
            red = chroma;
            green = middle;
            blue = 0.0F;
        } else if (segment < 2.0F) {
            red = middle;
            green = chroma;
            blue = 0.0F;
        } else if (segment < 3.0F) {
            red = 0.0F;
            green = chroma;
            blue = middle;
        } else if (segment < 4.0F) {
            red = 0.0F;
            green = middle;
            blue = chroma;
        } else if (segment < 5.0F) {
            red = middle;
            green = 0.0F;
            blue = chroma;
        } else {
            red = middle;
            green = 0.0F;
            blue = chroma;
        }

        return Math.round((red + offset) * 255.0F) << 16
            | Math.round((green + offset) * 255.0F) << 8
            | Math.round((blue + offset) * 255.0F);
    }
}
