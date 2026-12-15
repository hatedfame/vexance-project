package wtf.vexance.helpers.tracers;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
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

public final class ScanPipeline {
    private static final int uniformSize = 144;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static boolean initialized;

    private ScanPipeline() {
    }

    public static void draw(MinecraftClient client, Matrix4f inverseViewProjection,
        float centerX, float centerY, float centerZ,
        float boxMinX, float boxMinY, float boxMinZ,
        float boxMaxX, float boxMaxY, float boxMaxZ,
        float bandY, float dirSign, float dirAbs, float time, int color) {
        if (!init()) {
            return;
        }

        Framebuffer framebuffer = client.getFramebuffer();

        if (framebuffer == null || framebuffer.getColorAttachmentView() == null
            || framebuffer.getDepthAttachmentView() == null) {
            return;
        }

        dataBuffer.clear();
        putMatrix(inverseViewProjection);
        dataBuffer.putFloat(centerX).putFloat(centerY).putFloat(centerZ).putFloat(0.0F);
        dataBuffer.putFloat(boxMinX).putFloat(boxMinY).putFloat(boxMinZ).putFloat(0.0F);
        dataBuffer.putFloat(boxMaxX).putFloat(boxMaxY).putFloat(boxMaxZ).putFloat(0.0F);
        dataBuffer.putFloat(bandY).putFloat(dirSign).putFloat(dirAbs).putFloat(time);
        dataBuffer.putFloat((color >> 16 & 0xFF) / 255.0F)
            .putFloat((color >> 8 & 0xFF) / 255.0F)
            .putFloat((color & 0xFF) / 255.0F)
            .putFloat((color >>> 24) / 255.0F);
        dataBuffer.flip();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
        GpuSampler sampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:target_scan",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.bindTexture("DepthSampler", framebuffer.getDepthAttachmentView(), sampler);
            pass.setUniform("ScanData", uniformBuffer.slice());
            pass.draw(0, 3);
        }
    }

    private static void putMatrix(Matrix4f matrix) {
        dataBuffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02())
            .putFloat(matrix.m03());
        dataBuffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12())
            .putFloat(matrix.m13());
        dataBuffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22())
            .putFloat(matrix.m23());
        dataBuffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32())
            .putFloat(matrix.m33());
    }

    private static boolean init() {
        if (initialized) {
            return pipeline != null;
        }

        initialized = true;

        try {
            pipeline = RenderPipeline.builder()
                .withLocation(Identifier.of("vexance", "pipeline/targetscan"))
                .withVertexShader(Identifier.of("vexance", "hud/targetscan/vertex"))
                .withFragmentShader(Identifier.of("vexance", "hud/targetscan/fragment"))
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                .withUniform("ScanData", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withBlend(BlendFunction.ADDITIVE)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(false)
                .build();
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:targetscan_uniform",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:targetscan_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
            dataBuffer = MemoryUtil.memAlloc(uniformSize);
        } catch (Exception exception) {
            pipeline = null;
        }

        return pipeline != null;
    }
}
