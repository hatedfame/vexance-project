package wtf.vexance.render.rect;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Batching;
import wtf.vexance.render.RenderUtil;

public final class RectPipeline {
    private static final int uniformSize = 256;
    private static final int slotCount = 1024;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer vertexBuffer;
    private static ByteBuffer payload;

    private RectPipeline() {
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height, float tl, float tr, float br, float bl, float depth, int color) {
        drawVertical(matrix, x, y, width, height, tl, tr, br, bl, depth, color, color);
    }

    public static void drawRainbow(Matrix4f matrix, float x, float y, float width, float height,
        float radius, int alpha) {
        if (pipeline == null) {
            init();
        }

        if (pipeline == null) {
            return;
        }

        payload.clear();
        payload.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        payload.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        payload.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        payload.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        payload.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        payload.putFloat(radius).putFloat(radius).putFloat(radius).putFloat(radius);
        payload.putFloat(0.0F).putFloat(HudConfig.cornerSmoothing).putFloat(1.0F).putFloat(0.0F);

        int color = (alpha << 24) | 0x00FFFFFF;

        for (int i = 0; i < 9; i++) {
            writeColor(payload, color);
        }

        payload.flip();

        Batching.rect(pipeline, vertexBuffer, uniformBuffer, payload, RenderUtil.scissorRect());
    }

    public static void drawHorizontal(Matrix4f matrix, float x, float y, float width, float height,
        float radius, int leftColor, int rightColor) {
        if (pipeline == null) {
            init();
        }

        if (pipeline == null) {
            return;
        }

        int middleColor = mix(leftColor, rightColor, 0.5F);

        payload.clear();
        payload.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        payload.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        payload.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        payload.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        payload.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        payload.putFloat(radius).putFloat(radius).putFloat(radius).putFloat(radius);
        payload.putFloat(0.0F).putFloat(HudConfig.cornerSmoothing).putFloat(0.0F).putFloat(0.0F);

        for (int row = 0; row < 3; row++) {
            writeColor(payload, leftColor);
            writeColor(payload, middleColor);
            writeColor(payload, rightColor);
        }

        payload.flip();

        Batching.rect(pipeline, vertexBuffer, uniformBuffer, payload, RenderUtil.scissorRect());
    }

    public static void drawVertical(Matrix4f matrix, float x, float y, float width, float height, float tl, float tr, float br, float bl, float depth, int topColor, int bottomColor) {
        if (pipeline == null) {
            init();
        }

        if (pipeline == null) {
            return;
        }

        int middleColor = mix(topColor, bottomColor, 0.5F);

        payload.clear();
        payload.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        payload.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        payload.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        payload.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        payload.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        payload.putFloat(tr).putFloat(br).putFloat(tl).putFloat(bl);
        payload.putFloat(depth).putFloat(HudConfig.cornerSmoothing).putFloat(0.0F).putFloat(0.0F);

        for (int row = 0; row < 3; row++) {
            int color = row == 0 ? topColor : row == 1 ? middleColor : bottomColor;

            for (int column = 0; column < 3; column++) {
                writeColor(payload, color);
            }
        }

        payload.flip();

        Batching.rect(pipeline, vertexBuffer, uniformBuffer, payload, RenderUtil.scissorRect());
    }

    private static void writeColor(ByteBuffer buffer, int color) {
        buffer.putFloat((color >> 16 & 0xFF) / 255.0F);
        buffer.putFloat((color >> 8 & 0xFF) / 255.0F);
        buffer.putFloat((color & 0xFF) / 255.0F);
        buffer.putFloat((color >> 24 & 0xFF) / 255.0F);
    }

    private static int mix(int from, int to, float progress) {
        int alpha = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * progress);
        int red = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * progress);
        int green = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * progress);
        int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * progress);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static void init() {
        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/rect"))
                    .withVertexShader(Identifier.of("vexance", "hud/rect/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "hud/rect/fragment"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:rect_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    uniformSize * slotCount);
            vertexBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:rect_vertex", GpuBuffer.USAGE_VERTEX, MemoryUtil.memAlloc(4).putInt(0).flip());
            payload = MemoryUtil.memAlloc(uniformSize);
        } catch (Exception exception) {
            pipeline = null;
        }
    }
}
