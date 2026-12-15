package wtf.vexance.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import org.joml.Matrix4f;
import wtf.vexance.render.blur.BlurPreviewPipeline;
import wtf.vexance.render.blur.KawasePipeline;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.rect.RectPipeline;
import wtf.vexance.render.shape.ShapePipeline;

public final class RenderUtil {
    private static final List<Runnable> tasks = new ArrayList<>();
    private static final List<Runnable> hudTasks = new ArrayList<>();
    private static final List<int[]> scissors = new ArrayList<>();
    private static final int[] scissorResult = new int[4];
    private static final Matrix4f projectionMatrix = new Matrix4f();
    private static int projectionWidth = -1;
    private static int projectionHeight = -1;

    public static boolean hudLayer;

    private RenderUtil() {
    }

    public static int scaledWidth() {
        return MinecraftClient.getInstance().getWindow().getScaledWidth();
    }

    public static int scaledHeight() {
        return MinecraftClient.getInstance().getWindow().getScaledHeight();
    }

    public static Matrix4f projection() {
        int width = scaledWidth();
        int height = scaledHeight();

        if (width != projectionWidth || height != projectionHeight) {
            projectionWidth = width;
            projectionHeight = height;
            projectionMatrix.identity().ortho(0.0F, width, height, 0.0F, -1000.0F, 1000.0F);
        }

        return new Matrix4f(projectionMatrix);
    }

    public static void submit(Runnable task) {
        (hudLayer ? hudTasks : tasks).add(task);
    }

    public static void flush() {
        flush(true);
    }

    public static void flush(boolean resetFrame) {
        if (resetFrame) {
            Theme.update();
            Warnings.tickThemeAudit();
            KawasePipeline.beginFrame();
        }

        for (Runnable task : hudTasks) {
            task.run();
        }

        hudTasks.clear();

        Batching.drain();
        ShapePipeline.flushBatch();

        for (Runnable task : tasks) {
            task.run();
        }

        tasks.clear();

        Batching.drain();
        StevePreview.draw();
        ShapePipeline.flushBatch();
    }

    public static void drawBlur(Matrix4f matrix, float x, float y, float width, float height, float radius, float strength) {
        KawasePipeline.draw(matrix, x, y, width, height, radius, strength, 0.0F, 1.0F);
    }

    public static void drawBlur(Matrix4f matrix, float x, float y, float width, float height, float radius, float strength, float fade) {
        KawasePipeline.draw(matrix, x, y, width, height, radius, strength, 0.0F, fade);
    }

    public static void drawBlur(Matrix4f matrix, float x, float y, float width, float height,
        float radius, float strength, float fade, float saturation, float darken) {
        KawasePipeline.draw(matrix, x, y, width, height, radius, strength, 0.0F, fade,
            saturation, darken);
    }

    public static boolean drawBlurPreview(Matrix4f matrix, float x, float y, float width,
        float height, float radius, int shader, float alpha) {
        var source = KawasePipeline.previewSource();

        if (source == null || KawasePipeline.previewWidth() <= 0 || KawasePipeline.previewHeight() <= 0) {
            return false;
        }

        BlurPreviewPipeline.draw(matrix, x, y, width, height, radius, shader, alpha, source,
            KawasePipeline.previewWidth(), KawasePipeline.previewHeight());
        return true;
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color) {
        RectPipeline.draw(matrix, x, y, width, height, radius, radius, radius, radius, 0.0F, color);
    }

    public static void drawRoundedGradient(Matrix4f matrix, float x, float y, float width, float height, float radius, int topColor, int bottomColor) {
        RectPipeline.drawVertical(matrix, x, y, width, height, radius, radius, radius, radius, 0.0F, topColor, bottomColor);
    }

    public static void drawRainbow(Matrix4f matrix, float x, float y, float width, float height,
        float radius, int alpha) {
        RectPipeline.drawRainbow(matrix, x, y, width, height, radius, alpha);
    }

    public static void drawHorizontalGradient(Matrix4f matrix, float x, float y, float width,
        float height, float radius, int leftColor, int rightColor) {
        RectPipeline.drawHorizontal(matrix, x, y, width, height, radius, leftColor, rightColor);
    }

    public static void drawAvatar(Matrix4f matrix, float x, float y, float size, float alpha) {
        ImagePipeline.draw(matrix, x, y, size, size, size / 2.0F, alpha);
    }

    public static void drawCircle(Matrix4f matrix, float centerX, float centerY, float radius, int color) {
        ShapePipeline.circle(matrix, centerX, centerY, radius, color);
    }

    public static void drawRing(Matrix4f matrix, float centerX, float centerY, float radius, float thickness, int color) {
        ShapePipeline.ring(matrix, centerX, centerY, radius, thickness, color);
    }

    public static void drawArc(Matrix4f matrix, float centerX, float centerY, float radius, float thickness, float progress, int color) {
        ShapePipeline.arc(matrix, centerX, centerY, radius, thickness, progress, color);
    }

    public static void drawGlow(Matrix4f matrix, float centerX, float centerY, float radius, float power, int color) {
        ShapePipeline.glow(matrix, centerX, centerY, radius, power, color);
    }

    public static void pushScissor(float x, float y, float width, float height) {
        int[] rect = {Math.round(x), Math.round(y), Math.round(width), Math.round(height)};

        if (!scissors.isEmpty()) {
            int[] previous = scissors.get(scissors.size() - 1);
            int startX = Math.max(previous[0], rect[0]);
            int startY = Math.max(previous[1], rect[1]);
            int endX = Math.min(previous[0] + previous[2], rect[0] + rect[2]);
            int endY = Math.min(previous[1] + previous[3], rect[1] + rect[3]);
            rect = new int[]{startX, startY, Math.max(0, endX - startX), Math.max(0, endY - startY)};
        }

        scissors.add(rect);
    }

    public static void popScissor() {
        if (!scissors.isEmpty()) {
            scissors.remove(scissors.size() - 1);
        }
    }

    public static int[] scissorRect() {
        if (scissors.isEmpty()) {
            return null;
        }

        int[] logical = scissors.get(scissors.size() - 1);

        if (logical[2] <= 0 || logical[3] <= 0) {
            return null;
        }

        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
        double scaleX = framebuffer.textureWidth / (double) scaledWidth();
        double scaleY = framebuffer.textureHeight / (double) scaledHeight();
        int x = (int) Math.round(logical[0] * scaleX);
        int endX = (int) Math.round((logical[0] + logical[2]) * scaleX);
        int bottom = (int) Math.round((logical[1] + logical[3]) * scaleY);
        int endY = (int) Math.round(logical[1] * scaleY);
        int y = framebuffer.textureHeight - bottom;
        scissorResult[0] = x;
        scissorResult[1] = y;
        scissorResult[2] = Math.max(0, endX - x);
        scissorResult[3] = Math.max(0, framebuffer.textureHeight - endY - y);
        return scissorResult;
    }
}
