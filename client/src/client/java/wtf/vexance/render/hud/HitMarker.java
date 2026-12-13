package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import wtf.vexance.modules.impl.hud.HitMarkerModule;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.Ui;
import wtf.vexance.render.shape.ShapePipeline;

public final class HitMarker {
    private static final float lineLength = 9.0F;
    private static final float innerGap = 4.0F;

    private static float alpha;
    private static float size = 1.0F;
    private static boolean kill;
    private static long lastNanos;

    private HitMarker() {
    }

    public static void trigger(boolean finished) {
        alpha = 1.0F;
        size = 1.45F;
        kill = finished;
        lastNanos = System.nanoTime();
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        alpha = Motion.damp(alpha, 0.0F, 7.0F, delta);
        size = Motion.damp(size, 1.0F, 9.0F, delta);

        if (!HitMarkerModule.enabled() || alpha < 0.01F || client.world == null
            || client.player == null || !HudScreens.visible(client.currentScreen)) {
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));
    }

    private static void draw(Matrix4f matrix) {
        float centerX = RenderUtil.scaledWidth() / 2.0F;
        float centerY = RenderUtil.scaledHeight() / 2.0F;
        float reach = (innerGap + lineLength) * size;
        float inner = innerGap * size;
        float thickness = 2.0F;
        int color = Ui.withAlpha(HitMarkerModule.color(), Math.round(255.0F * alpha));

        stroke(centerX - inner, centerY - inner, centerX - reach, centerY - reach,
            thickness, color);
        stroke(centerX + inner, centerY - inner, centerX + reach, centerY - reach,
            thickness, color);
        stroke(centerX - inner, centerY + inner, centerX - reach, centerY + reach,
            thickness, color);
        stroke(centerX + inner, centerY + inner, centerX + reach, centerY + reach,
            thickness, color);

        if (kill) {
            ShapePipeline.ring(matrix, centerX, centerY, reach + 4.0F, 1.5F,
                Ui.withAlpha(color, Math.round(150.0F * alpha)));
        }
    }

    private static void stroke(float x0, float y0, float x1, float y1, float thickness,
        int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = Math.max(0.001F, (float) Math.sqrt(dx * dx + dy * dy));
        float offsetX = -dy / length * thickness * 0.5F;
        float offsetY = dx / length * thickness * 0.5F;
        ShapePipeline.quad(x0 - offsetX, y0 - offsetY, x1 - offsetX, y1 - offsetY,
            x1 + offsetX, y1 + offsetY, x0 + offsetX, y0 + offsetY, color);
    }
}
