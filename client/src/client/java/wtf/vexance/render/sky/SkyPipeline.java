package wtf.vexance.render.sky;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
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
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.WorldProjection;
import wtf.vexance.render.fog.FogPipeline;

public final class SkyPipeline {
    private static final int bufferSize = 176;
    private static final Vector4f colorModulator = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f modelOffset = new Vector3f(0.0F, 0.0F, 0.0F);
    private static final Matrix4f textureMatrix = new Matrix4f();
    private static final Matrix4f inverseProjection = new Matrix4f();
    private static final Matrix4f viewRotation = new Matrix4f();

    private static final RenderPipeline pipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/sky"))
                    .withVertexShader(Identifier.of("vexance", "world/sky/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "world/sky/fragment"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("SkyData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;

    private SkyPipeline() {
    }

    public static void render(MinecraftClient client, int mode, int color, float scale,
        float intensity, float speed, float alpha) {
        if (alpha < 0.01F) {
            return;
        }

        Framebuffer framebuffer = client.getFramebuffer();

        if (framebuffer == null || framebuffer.getDepthAttachment() == null) {
            return;
        }

        GpuTextureView depthView = FogPipeline.requireDepth(client, "sky_depth", framebuffer);
        init();
        prepareData(client, mode, color, scale, intensity, speed, alpha);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
            .write(RenderSystem.getModelViewMatrix(), colorModulator, modelOffset, textureMatrix);

        try (RenderPass renderpass = encoder.createRenderPass(
                () -> "vexance:sky",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            renderpass.setPipeline(pipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("Sampler0", depthView,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", dynamicTransforms);
            renderpass.setUniform("SkyData", uniformBuffer);
            renderpass.draw(0, 3);
        }
    }

    private static void prepareData(MinecraftClient client, int mode, int color, float scale,
        float intensity, float speed, float alpha) {
        Camera camera = client.gameRenderer.getCamera();

        inverseProjection.set(WorldProjection.get()).invert();
        viewRotation.rotation(camera.getRotation());

        dataBuffer.clear();
        writeMatrix(inverseProjection);
        writeMatrix(viewRotation);
        dataBuffer.putFloat((float) mode)
            .putFloat(elapsedSeconds())
            .putFloat(alpha).putFloat(0.0F);
        dataBuffer.putFloat(scale).putFloat(intensity).putFloat(speed).putFloat(0.0F);
        dataBuffer.putFloat((float) (color >> 16 & 0xFF) / 255.0F)
            .putFloat((float) (color >> 8 & 0xFF) / 255.0F)
            .putFloat((float) (color & 0xFF) / 255.0F).putFloat(0.0F);
        dataBuffer.flip();
    }

    private static float elapsedSeconds() {
        return (float) ((System.nanoTime() / 1.0E9) % 3600.0);
    }

    private static void writeMatrix(Matrix4f matrix) {
        dataBuffer.putFloat(matrix.m00()).putFloat(matrix.m10()).putFloat(matrix.m20())
            .putFloat(matrix.m30());
        dataBuffer.putFloat(matrix.m01()).putFloat(matrix.m11()).putFloat(matrix.m21())
            .putFloat(matrix.m31());
        dataBuffer.putFloat(matrix.m02()).putFloat(matrix.m12()).putFloat(matrix.m22())
            .putFloat(matrix.m32());
        dataBuffer.putFloat(matrix.m03()).putFloat(matrix.m13()).putFloat(matrix.m23())
            .putFloat(matrix.m33());
    }

    private static void init() {
        if (dataBuffer != null) {
            return;
        }

        dataBuffer = MemoryUtil.memAlloc(bufferSize);
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:sky_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:sky_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                bufferSize);
    }
}
