package wtf.vexance.render.atmosphere;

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
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.Batching;
import wtf.vexance.render.blur.KawasePipeline;

public final class AtmospherePipeline {
    private static final int modeReflection = 0;
    private static final int modeNeon = 1;
    private static final int modeSnow = 2;
    private static final int uniformSize = 224;
    private static final float nearPlane = 0.05F;

    private static RenderPipeline reflectionPipeline;
    private static RenderPipeline neonPipeline;
    private static RenderPipeline snowPipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer uniformData;
    private static boolean initialized;

    private AtmospherePipeline() {
    }

    public static void drawReflections(Matrix4f viewProjection, Matrix4f inverseViewProjection,
        Vec3d camera, float planeY, float horizon, int width, int height, float strength,
        float fade, float ripple, float farPlane) {
        render(modeReflection, viewProjection, inverseViewProjection, camera, planeY, horizon,
            width, height, strength, fade, ripple, 0.0F, 0.0F, 0, farPlane);
    }

    public static void drawNeon(Matrix4f viewProjection, Matrix4f inverseViewProjection,
        Vec3d camera, float planeY, int width, int height, float strength, float thickness,
        float glow, int color, float farPlane) {
        render(modeNeon, viewProjection, inverseViewProjection, camera, planeY, 0.5F, width,
            height, strength, 0.0F, 0.0F, thickness, glow, color, farPlane);
    }

    public static void drawSnow(float intensity) {
        if (intensity <= 0.001F) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer framebuffer = client.getFramebuffer();

        if (framebuffer == null) {
            return;
        }

        render(modeSnow, new Matrix4f(), new Matrix4f(), Vec3d.ZERO, 0.0F, 0.5F,
            framebuffer.textureWidth, framebuffer.textureHeight, intensity, 0.0F, 0.0F,
            0.0F, 0.0F, 0, 1.0F);
    }

    private static void render(int mode, Matrix4f viewProjection, Matrix4f inverseViewProjection,
        Vec3d camera, float planeY, float horizon, int width, int height, float strength,
        float fade, float ripple, float thickness, float glow, int color, float farPlane) {
        if (width <= 0 || height <= 0 || strength <= 0.001F) {
            return;
        }

        if (!init()) {
            return;
        }

        GpuTextureView colorView = KawasePipeline.previewSource();
        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer framebuffer = client.getFramebuffer();

        if (colorView == null || framebuffer == null
            || framebuffer.getDepthAttachmentView() == null) {
            return;
        }

        float textureWidth = framebuffer.textureWidth;
        float textureHeight = framebuffer.textureHeight;
        float time = (System.nanoTime() / 1.0E9F) % 1000.0F;
        uniformData.clear();
        writeMatrix(viewProjection);
        writeMatrix(inverseViewProjection);
        uniformData.putFloat(textureWidth).putFloat(textureHeight).putFloat(time).putFloat(mode);
        uniformData.putFloat((float) camera.x).putFloat((float) camera.y)
            .putFloat((float) camera.z).putFloat(fade);
        uniformData.putFloat(planeY).putFloat(nearPlane).putFloat(farPlane).putFloat(horizon);
        uniformData.putFloat(strength).putFloat(ripple).putFloat(0.8F).putFloat(0.0F);
        uniformData.putFloat(strength).putFloat(thickness).putFloat(glow).putFloat(1.0F);
        uniformData.putFloat((color >> 16 & 0xFF) / 255.0F)
            .putFloat((color >> 8 & 0xFF) / 255.0F)
            .putFloat((color & 0xFF) / 255.0F).putFloat(0.0F);
        uniformData.flip();

        GpuSampler colorSampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        GpuSampler depthSampler = RenderSystem.getSamplerCache().get(FilterMode.NEAREST);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Batching.drain();
        encoder.writeToBuffer(uniformBuffer.slice(), uniformData);

        RenderPipeline pipeline = mode == modeNeon ? neonPipeline
            : mode == modeSnow ? snowPipeline : reflectionPipeline;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:atmosphere",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.setUniform("AtmosphereData", uniformBuffer);
            pass.bindTexture("Sampler0", colorView, colorSampler);
            pass.bindTexture("Sampler1", framebuffer.getDepthAttachmentView(), depthSampler);
            pass.draw(0, 6);
        }
    }

    private static void writeMatrix(Matrix4f matrix) {
        uniformData.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02())
            .putFloat(matrix.m03());
        uniformData.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12())
            .putFloat(matrix.m13());
        uniformData.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22())
            .putFloat(matrix.m23());
        uniformData.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32())
            .putFloat(matrix.m33());
    }

    private static boolean init() {
        if (initialized) {
            return reflectionPipeline != null;
        }

        initialized = true;

        try {
            reflectionPipeline = buildPipeline("pipeline/atmosphere_reflection",
                BlendFunction.TRANSLUCENT);
            neonPipeline = buildPipeline("pipeline/atmosphere_neon", BlendFunction.ADDITIVE);
            snowPipeline = buildPipeline("pipeline/atmosphere_snow", BlendFunction.TRANSLUCENT);
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:atmosphere_uniform",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:atmosphere_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
            uniformData = MemoryUtil.memAlloc(uniformSize);
        } catch (Exception exception) {
            reflectionPipeline = null;
            neonPipeline = null;
            snowPipeline = null;
        }

        return reflectionPipeline != null;
    }

    private static RenderPipeline buildPipeline(String location, BlendFunction blend) {
        return RenderPipeline.builder()
            .withLocation(Identifier.of("vexance", location))
            .withVertexShader(Identifier.of("vexance", "world/atmosphere/vertex"))
            .withFragmentShader(Identifier.of("vexance", "world/atmosphere/fragment"))
            .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
            .withUniform("AtmosphereData", UniformType.UNIFORM_BUFFER)
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withBlend(blend)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build();
    }
}
