package wtf.vexance.render;

import org.joml.Matrix4f;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfGlyph;

public final class Ui {
    public static final float scale = 1.0F / 1.32F;

    private Ui() {
    }

    public static void text(Matrix4f matrix, MsdfFont font, String value, float x, float y, float size, int color) {
        Msdf.text(matrix, font, value, x, y, size, color);
    }

    public static void border(Matrix4f matrix, float x, float y, float width, float height,
        float round, float fade) {
        ring(matrix, x, y, width, height, round, Theme.hudBorder(), Math.round(11.0F * fade));
    }

    public static void ring(Matrix4f matrix, float x, float y, float width, float height,
        float round, int color, int alpha) {
        RenderUtil.drawRoundedRect(matrix, x - scale, y - scale, width + 2.0F * scale,
            height + 2.0F * scale, round + scale, withAlpha(color, alpha));
    }

    public static void glyph(Matrix4f matrix, MsdfFont font, String icon, float centerX, float centerY, float size, int color) {
        MsdfGlyph glyph = font == null || icon.isEmpty() ? null : font.getGlyph(icon.charAt(0));

        if (glyph == null) {
            return;
        }

        float ratio = size / font.getEmSize();
        float x = centerX - (glyph.bearingX + glyph.width * 0.5F) * ratio;
        float y = centerY - (font.getAscender() - glyph.bearingY + glyph.height * 0.5F) * ratio;
        Msdf.text(matrix, font, icon, x, y, size, color);
    }

    public static float textTop(MsdfFont font, float centerY, float size) {
        float ratio = size / font.getEmSize();
        MsdfGlyph cap = font.getGlyph('H');
        float height = cap == null ? 0.7F : cap.bearingY;
        return centerY + (height * 0.5F - font.getAscender()) * ratio;
    }

    public static float textTopAt(MsdfFont font, float topY, float size) {
        float ratio = size / font.getEmSize();
        MsdfGlyph cap = font.getGlyph('H');
        float height = cap == null ? 0.7F : cap.bearingY;
        return topY + (height - font.getAscender()) * ratio;
    }

    public static float textHeight(MsdfFont font, float size) {
        MsdfGlyph cap = font.getGlyph('H');
        float height = cap == null ? 0.7F : cap.bearingY;
        return height * (size / font.getEmSize());
    }

    public static float width(MsdfFont font, String value, float size) {
        return Msdf.width(font, value, size);
    }

    public static String ellipsize(MsdfFont font, String value, float size, float maxWidth) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        if (maxWidth <= 0.0F || width(font, value, size) <= maxWidth) {
            return value;
        }

        String dots = "…";
        float dotsWidth = width(font, dots, size);

        if (dotsWidth > maxWidth) {
            return "";
        }

        float ratio = size / font.getEmSize();
        float budget = maxWidth - dotsWidth;
        float used = 0.0F;
        int count = 0;

        for (int i = 0; i < value.length(); i++) {
            MsdfGlyph glyph = font.getGlyph(value.charAt(i));
            float advance = glyph == null ? 0.0F : glyph.advance * ratio;

            if (used + advance > budget) {
                break;
            }

            used += advance;
            count++;
        }

        if (count <= 0) {
            return dots;
        }

        return value.substring(0, count) + dots;
    }

    public static void centered(Matrix4f matrix, MsdfFont font, String value, float centerX,
        float centerY, float size, float maxWidth, int color) {
        String fitted = ellipsize(font, value, size, maxWidth);
        float x = centerX - width(font, fitted, size) / 2.0F;
        text(matrix, font, fitted, x, textTop(font, centerY, size), size, color);
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int from, int to, float progress) {
        float value = Math.max(0.0F, Math.min(1.0F, progress));
        int alpha = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * value);
        int red = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * value);
        int green = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * value);
        int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * value);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
