package wtf.vexance.ui;

import net.minecraft.util.Util;
import org.joml.Matrix4f;
import wtf.vexance.config.ClientInfo;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class CustomSplash {
    private static final float panelWidth = 360.0F;
    private static final float panelHeight = 132.0F;
    private static final float radius = 18.0F;
    private static final float padding = 26.0F;
    private static final float progressTop = 110.0F;
    private static final float progressHeight = 5.0F;
    private static final float textSize = 7.8F;
    private static final String statusText = "Загрузка ресурсов";

    private CustomSplash() {
    }

    public static void draw(float progress, long reloadCompleteTime) {
        float fade = fade(reloadCompleteTime);
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> drawScene(matrix, progress, fade));
    }

    private static void drawScene(Matrix4f matrix, float progress, float fade) {
        int alpha = Math.round(255.0F * fade);

        if (alpha <= 0) {
            return;
        }

        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        int accent = Theme.accent();

        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, width, height, 0.0F,
            Ui.withAlpha(0xFF0A0D12, alpha));
        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, width, 2.0F, 0.0F,
            Ui.withAlpha(accent, Math.round(alpha * 0.75F)));

        float panelLeft = (width - panelWidth) / 2.0F;
        float panelTop = (height - panelHeight) / 2.0F;

        RenderUtil.drawRoundedRect(matrix, panelLeft + 6.0F, panelTop + 8.0F, panelWidth,
            panelHeight, radius, Ui.withAlpha(0xFF000000, Math.round(alpha * 0.18F)));
        RenderUtil.drawRoundedRect(matrix, panelLeft, panelTop, panelWidth, panelHeight, radius,
            Ui.withAlpha(Theme.panelBackground(), alpha));
        ShapePipeline.outline(matrix, panelLeft, panelTop, panelWidth, panelHeight, radius, 1.0F,
            Ui.withAlpha(Theme.panelBorder(), Math.round(alpha * 0.45F)));

        drawLabels(matrix, panelLeft, panelTop, progress, alpha, accent);
        drawProgress(matrix, panelLeft + padding, panelTop + progressTop,
            panelWidth - padding * 2.0F, progress, accent, alpha);
    }

    private static void drawLabels(Matrix4f matrix, float panelLeft, float panelTop,
        float progress, int alpha, int accent) {
        float centerX = panelLeft + panelWidth / 2.0F;
        float maxWidth = panelWidth - padding * 2.0F;
        MsdfFont logoFont = loadedFont("logo");

        if (logoFont != null) {
            Ui.glyph(matrix, logoFont, "A", centerX, panelTop + 40.0F, 34.0F,
                Ui.withAlpha(accent, alpha));
        }

        MsdfFont titleFont = loadedFont("inter-semibold");

        if (titleFont != null) {
            Ui.centered(matrix, titleFont, ClientInfo.clientName, centerX, panelTop + 78.0F,
                13.0F, maxWidth, Ui.withAlpha(Theme.textColor(), alpha));
        }

        MsdfFont font = loadedFont("inter");

        if (font == null) {
            return;
        }

        Ui.centered(matrix, font, statusText, centerX, panelTop + 96.0F, textSize, maxWidth,
            Ui.withAlpha(Theme.mutedColor(), Math.round(alpha * 0.9F)));

        String percent = Math.round(Math.max(0.0F, Math.min(1.0F, progress)) * 100.0F) + "%";
        float percentX = panelLeft + panelWidth - padding - Ui.width(font, percent, textSize);
        Ui.text(matrix, font, percent, percentX, Ui.textTop(font, panelTop + 96.0F, textSize),
            textSize, Ui.withAlpha(accent, alpha));
    }

    private static MsdfFont loadedFont(String name) {
        MsdfFont font = Msdf.font(name);
        return font != null && font.isLoaded() ? font : null;
    }

    private static void drawProgress(Matrix4f matrix, float x, float y, float width,
        float progress, int accent, int alpha) {
        float round = progressHeight / 2.0F;

        RenderUtil.drawRoundedRect(matrix, x, y, width, progressHeight, round,
            Ui.withAlpha(Theme.cardBackground(), Math.round(alpha * 0.9F)));

        float value = Math.max(0.0F, Math.min(1.0F, progress));
        float filled = Math.max(progressHeight, width * value);

        RenderUtil.drawRoundedRect(matrix, x, y, filled, progressHeight, round,
            Ui.withAlpha(accent, alpha));

        float sheen = (Util.getMeasuringTimeMs() / 10L) % Math.max(1L, (long) width + 40L);
        float sheenLeft = Math.max(x, Math.min(x + filled - 10.0F, x + sheen - 24.0F));
        RenderUtil.drawRoundedRect(matrix, sheenLeft, y, Math.min(10.0F, x + filled - sheenLeft),
            progressHeight, round, Ui.withAlpha(0xFFFFFFFF, Math.round(alpha * 0.18F)));
    }

    private static float fade(long reloadCompleteTime) {
        if (reloadCompleteTime <= -1L) {
            return 1.0F;
        }

        return 1.0F - Math.max(0.0F, Math.min(1.0F,
            (Util.getMeasuringTimeMs() - reloadCompleteTime) / 1000.0F));
    }
}
