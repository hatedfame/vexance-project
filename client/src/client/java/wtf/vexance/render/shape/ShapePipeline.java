package wtf.vexance.render.shape;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.Batching;
import wtf.vexance.render.RenderUtil;

public final class ShapePipeline {
    private static final int uniformSize = 112;
    private static final int modeRing = 0;
    private static final int modeCircle = 1;
    private static final int modeGlow = 2;
    private static final int modeArc = 3;

    private static final int modeQuad = 4;
    private static final int modeOutline = 5;
    private static final int modePie = 6;

    private static final int maxShapes = 128;
    private static final int batchBytes = maxShapes * uniformSize;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;

    private static ByteBuffer batch;
    private static int pending;

    public static int pendingCount() {
        return pending;
    }

    private ShapePipeline() {
    }

    public static void circle(Matrix4f matrix, float centerX, float centerY, float radius,
        int color) {
        draw(matrix, centerX, centerY, radius, 0.0F, modeCircle, color);
    }

    public static void pie(Matrix4f matrix, float centerX, float centerY, float radius,
        float startRad, float endRad, int color) {
        draw(matrix, centerX, centerY, radius, startRad, modePie, color, endRad);
    }

    public static void ring(Matrix4f matrix, float centerX, float centerY, float radius,
        float thickness, int color) {
        draw(matrix, centerX, centerY, radius, thickness, modeRing, color);
    }

    public static void glow(Matrix4f matrix, float centerX, float centerY, float radius,
        float power, int color) {
        draw(matrix, centerX, centerY, radius, power, modeGlow, color);
    }

    public static void arc(Matrix4f matrix, float centerX, float centerY, float radius,
        float thickness, float progress, int color) {
        draw(matrix, centerX, centerY, radius, thickness, modeArc, color, progress);
    }

    public static void quad(float x0, float y0, float x1, float y1, float x2, float y2,
        float x3, float y3, int color) {
        if ((color >>> 24) == 0 || !prepare()) {
            return;
        }

        Matrix4f homography = new Matrix4f();

        if (!homography(x0, y0, x1, y1, x2, y2, x3, y3, homography)) {
            return;
        }

        write(RenderUtil.projection().mul(homography, new Matrix4f()), 0.0F, 0.0F, 1.0F, 1.0F,
            1.0F, 0.0F, modeQuad, 0.0F, color);
    }

    public static void quadRect(Matrix4f matrix, float x, float y, float w, float h,
        int color) {
        if ((color >>> 24) == 0 || !prepare()) {
            return;
        }

        write(matrix, x, y, w, h, 1.0F, 0.0F, modeQuad, 0.0F, color);
    }

    public static void outline(Matrix4f matrix, float x, float y, float w, float h,
        float radius, float thickness, int color) {
        if ((color >>> 24) == 0 || w <= 0.0F || h <= 0.0F || thickness <= 0.0F || !prepare()) {
            return;
        }

        float pad = thickness * 0.5F + 2.0F;

        write(matrix, x - pad, y - pad, w + pad * 2.0F, h + pad * 2.0F,
            radius, thickness, modeOutline, 0.0F, color);
    }

    private static boolean prepare() {
        if (pipeline == null) {
            init();
        }

        if (pipeline == null) {
            return false;
        }

        if (pending >= maxShapes) {
            flushBatch();
        }

        if (batch == null) {
            batch = MemoryUtil.memAlloc(batchBytes);
        }

        return true;
    }

    private static void write(Matrix4f matrix, float x, float y, float w, float h,
        float p0, float p1, float mode, float p3, int color) {
        int base = pending * uniformSize;
        batch.putFloat(base, matrix.m00()).putFloat(base + 4, matrix.m01())
            .putFloat(base + 8, matrix.m02()).putFloat(base + 12, matrix.m03());
        batch.putFloat(base + 16, matrix.m10()).putFloat(base + 20, matrix.m11())
            .putFloat(base + 24, matrix.m12()).putFloat(base + 28, matrix.m13());
        batch.putFloat(base + 32, matrix.m20()).putFloat(base + 36, matrix.m21())
            .putFloat(base + 40, matrix.m22()).putFloat(base + 44, matrix.m23());
        batch.putFloat(base + 48, matrix.m30()).putFloat(base + 52, matrix.m31())
            .putFloat(base + 56, matrix.m32()).putFloat(base + 60, matrix.m33());
        batch.putFloat(base + 64, x).putFloat(base + 68, y)
            .putFloat(base + 72, w).putFloat(base + 76, h);
        batch.putFloat(base + 80, p0).putFloat(base + 84, p1)
            .putFloat(base + 88, mode).putFloat(base + 92, p3);
        batch.putFloat(base + 96, (color >> 16 & 0xFF) / 255.0F)
            .putFloat(base + 100, (color >> 8 & 0xFF) / 255.0F)
            .putFloat(base + 104, (color & 0xFF) / 255.0F)
            .putFloat(base + 108, (color >>> 24) / 255.0F);
        pending++;
    }

    private static boolean homography(float x0, float y0, float x1, float y1,
        float x2, float y2, float x3, float y3, Matrix4f out) {
        float dx1 = x1 - x2;
        float dx2 = x3 - x2;
        float sx = x0 - x1 + x2 - x3;
        float dy1 = y1 - y2;
        float dy2 = y3 - y2;
        float sy = y0 - y1 + y2 - y3;
        float a;
        float b;
        float c = x0;
        float d;
        float e;
        float f = y0;
        float g;
        float h;

        if (Math.abs(sx) < 0.0001F && Math.abs(sy) < 0.0001F) {
            float m11 = x1 - x0;
            float m12 = x3 - x0;
            float m21 = y1 - y0;
            float m22 = y3 - y0;
            float det = m11 * m22 - m12 * m21;

            if (Math.abs(det) < 0.0000001F) {
                return false;
            }

            a = m11;
            b = m12;
            d = m21;
            e = m22;
            g = 0.0F;
            h = 0.0F;
        } else {
            float den = dx1 * dy2 - dx2 * dy1;

            if (Math.abs(den) < 0.0000001F) {
                return false;
            }

            g = (sx * dy2 - sy * dx2) / den;
            h = (dx1 * sy - dy1 * sx) / den;
            a = x1 - x0 + g * x1;
            b = x3 - x0 + h * x3;
            d = y1 - y0 + g * y1;
            e = y3 - y0 + h * y3;
        }

        out.set(a, d, 0.0F, g,
            b, e, 0.0F, h,
            0.0F, 0.0F, 1.0F, 0.0F,
            c, f, 0.0F, 1.0F);
        return true;
    }

    private static void draw(Matrix4f matrix, float centerX, float centerY, float radius,
        float thickness, int mode, int color) {
        draw(matrix, centerX, centerY, radius, thickness, mode, color, 0.0F);
    }

    private static void draw(Matrix4f matrix, float centerX, float centerY, float radius,
        float thickness, int mode, int color, float extra) {
        if (radius <= 0.0F || (color >>> 24) == 0 || !prepare()) {
            return;
        }

        float pad = mode == modeRing || mode == modeArc ? thickness * 0.5F + 2.0F : 2.0F;
        float x = centerX - radius - pad;
        float y = centerY - radius - pad;
        float size = (radius + pad) * 2.0F;

        write(matrix, x, y, size, size, radius, thickness, mode, extra, color);
    }

    public static void flushBatch() {
        if (pending == 0) {
            return;
        }

        Batching.drain();

        if (pipeline == null) {
            init();
        }

        if (pipeline == null) {
            pending = 0;
            return;
        }

        int bytes = pending * uniformSize;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        if (batch != null) {
            batch.position(0);
            batch.limit(bytes);
            encoder.writeToBuffer(uniformBuffer.slice(0, bytes), batch);
            batch.position(0).limit(batchBytes);
        }

        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:shape",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {

            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.draw(0, 6 * pending);
        }

        pending = 0;
    }

    private static void init() {
        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/shape"))
                    .withVertexShader(Identifier.of("vexance", "hud/shape/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "hud/shape/fragment"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:shape_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                batchBytes);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:shape_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
        } catch (Exception exception) {
            pipeline = null;
        }
    }
}
