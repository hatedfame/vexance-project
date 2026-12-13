package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class EditHint {
    private static final String[] lines = {
        "Зажать элемент - передвигать",
        "Зажать часть элемента (например, пинг на ватермарке) - передвинуть",
        "ЛКМ по элементу - настройки"
    };

    private static MsdfFont textFont;
    private static float appear;
    private static float hintY;
    private static boolean hintYValid;
    private static long lastNanos;

    private EditHint() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        boolean visible = HudScreens.editable(client.currentScreen)
            && HudConfig.hudEnabled && client.world != null && client.player != null;
        appear = Motion.damp(appear, visible ? 1.0F : 0.0F, 10.0F, delta);

        if (appear < 0.02F) {
            appear = 0.0F;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }

        if (textFont == null) {
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, delta));
    }

    private static void draw(Matrix4f matrix, float delta) {
        float scale = Ui.scale;
        float ease = appear * appear * (3.0F - 2.0F * appear);
        float size = 9.5F * scale;
        float lineHeight = 13.5F * scale;
        float paddingX = 12.0F * scale;
        float paddingY = 9.0F * scale;
        float radius = 8.0F * scale;
        float width = 0.0F;

        for (String line : lines) {
            width = Math.max(width, Ui.width(textFont, line, size));
        }

        float panelW = width + paddingX * 2.0F;
        float panelH = paddingY * 2.0F + lineHeight * lines.length;
        float x = (RenderUtil.scaledWidth() - panelW) / 2.0F;
        float wantY = RenderUtil.scaledHeight() - panelH - 14.0F * scale
            + (1.0F - ease) * 8.0F * scale;

        if (!hintYValid) {
            hintY = wantY;
            hintYValid = true;
        } else if (hintY != wantY) {
            hintY = Motion.damp(hintY, wantY, 12.0F, delta);
        }

        float y = hintY;

        if (HudConfig.blurEnabled) {
            RenderUtil.drawBlur(matrix, x, y, panelW, panelH, radius, HudConfig.blurStrength);
        }

        RenderUtil.drawRoundedRect(matrix, x - scale, y - scale, panelW + 2.0F * scale,
            panelH + 2.0F * scale, radius + scale,
            Ui.withAlpha(Theme.hudBorder(), Math.round(22.0F * ease)));
        RenderUtil.drawRoundedRect(matrix, x, y, panelW, panelH, radius,
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * ease)));

        float top = y + paddingY;

        for (int i = 0; i < lines.length; i++) {
            float lineWidth = Ui.width(textFont, lines[i], size);
            int color = i == 0 ? Theme.accent() : Theme.hudText();
            Ui.text(matrix, textFont, lines[i], x + (panelW - lineWidth) / 2.0F,
                top + i * lineHeight, size,
                Ui.withAlpha(color, Math.round((i == 0 ? 235.0F : 205.0F) * ease)));
        }
    }
}
