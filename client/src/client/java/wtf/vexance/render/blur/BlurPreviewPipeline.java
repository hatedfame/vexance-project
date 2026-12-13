package wtf.vexance.render.blur;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Batching;
import wtf.vexance.render.PipelineGuard;
import wtf.vexance.render.RenderUtil;

public final class BlurPreviewPipeline {
    private static final int uniformSize = 112;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer uniformData;
    private static boolean initialized;

    private BlurPreviewPipeline() {
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height,
        float radius, int shader, float alpha, GpuTextureView source, int sourceWidth,
        int sourceHeight) {
        if (source == null || width <= 0.0F || height <= 0.0F || alpha <= 0.001F) {
            return;
        }

        if (!init()) {
            return;
        }

        float time = (System.nanoTime() / 1.0E9F) % 1000.0F;
        uniformData.clear();
        uniformData.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        uniformData.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        uniformData.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        uniformData.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        uniformData.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        uniformData.putFloat(radius).putFloat(alpha).putFloat(shader).putFloat(time);
        uniformData.putFloat(sourceWidth).putFloat(sourceHeight)
            .putFloat(HudConfig.cornerSmoothing).putFloat(0.0F);
        uniformData.flip();

        GpuSampler sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Batching.drain();
        encoder.writeToBuffer(uniformBuffer.slice(), uniformData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:blur_preview",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            int[] scissor = RenderUtil.scissorRect();

            if (scissor != null) {
                pass.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
            }

            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.setUniform("PreviewData", uniformBuffer);
            pass.bindTexture("Sampler0", source, sampler);
            pass.draw(0, 6);
        }
    }

    private static boolean init() {
        if (initialized) {
            return pipeline != null;
        }

        try {
            RenderPipeline candidate = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/blur_preview"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/preview"))
                    .withFragmentShader(Identifier.of("vexance", "blur/system/preview"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("PreviewData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            if (!PipelineGuard.valid(candidate)) {
                pipeline = null;
                return false;
            }

            pipeline = candidate;
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:blur_preview_uniform",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:blur_preview_vertex", GpuBuffer.USAGE_VERTEX,
                    MemoryUtil.memAlloc(4).putInt(0).flip());
            uniformData = MemoryUtil.memAlloc(uniformSize);
            initialized = true;
        } catch (Exception exception) {
            pipeline = null;
        }

        return pipeline != null;
    }
}
