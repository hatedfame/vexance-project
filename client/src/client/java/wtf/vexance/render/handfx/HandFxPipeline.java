package wtf.vexance.render.handfx;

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
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.Batching;
import wtf.vexance.render.PipelineGuard;

public final class HandFxPipeline {
    private static final int uniformSize = 112;
    private static final float nearPlane = 0.05F;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer uniformData;
    private static boolean initialized;

    private HandFxPipeline() {
    }

    public static void draw(float time, float strength, float opacity, float fill, int style,
        int color, float aspect, float farPlane) {
        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
        int anchors = HandAnchors.count();
        GpuTextureView depthView = framebuffer == null ? null
            : framebuffer.getDepthAttachmentView();

        if (framebuffer == null || depthView == null || anchors == 0) {
            return;
        }

        if (strength <= 0.001F || opacity <= 0.001F || !init()) {
            return;
        }

        uniformData.clear();
        uniformData.putFloat(time).putFloat(strength).putFloat(opacity).putFloat(anchors);
        uniformData.putFloat((color >> 16 & 0xFF) / 255.0F)
            .putFloat((color >> 8 & 0xFF) / 255.0F)
            .putFloat((color & 0xFF) / 255.0F).putFloat(1.0F);
        writeAnchor(0);
        writeAnchor(1);
        writeAnchor(2);
        uniformData.putFloat(framebuffer.textureWidth).putFloat(framebuffer.textureHeight)
            .putFloat(aspect).putFloat(style);
        uniformData.putFloat(nearPlane).putFloat(Math.max(farPlane, nearPlane + 1.0F))
            .putFloat(fill).putFloat(0.0F);
        uniformData.flip();

        GpuSampler depthSampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Batching.drain();
        encoder.writeToBuffer(uniformBuffer.slice(), uniformData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:handfx",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.setUniform("HandFxData", uniformBuffer);
            pass.bindTexture("Sampler0", depthView, depthSampler);
            pass.draw(0, 6);
        }
    }

    private static void writeAnchor(int index) {
        if (index >= HandAnchors.count()) {
            uniformData.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
            return;
        }

        uniformData.putFloat(HandAnchors.x(index)).putFloat(HandAnchors.y(index))
            .putFloat(HandAnchors.radius(index)).putFloat(1.0F);
    }

    private static boolean init() {
        if (initialized) {
            return pipeline != null;
        }

        try {
            RenderPipeline candidate = RenderPipeline.builder()
                .withLocation(Identifier.of("vexance", "pipeline/handfx"))
                .withVertexShader(Identifier.of("vexance", "world/handfx/vertex"))
                .withFragmentShader(Identifier.of("vexance", "world/handfx/fragment"))
                .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                .withUniform("HandFxData", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withCull(false)
                .build();

            if (!PipelineGuard.valid(candidate)) {
                pipeline = null;
                return false;
            }

            pipeline = candidate;
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:handfx_uniform",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:handfx_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
            uniformData = MemoryUtil.memAlloc(uniformSize);
            initialized = true;
        } catch (Exception exception) {
            pipeline = null;
        }

        return pipeline != null;
    }
}
