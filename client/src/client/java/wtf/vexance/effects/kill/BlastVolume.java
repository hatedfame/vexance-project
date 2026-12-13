package wtf.vexance.effects.kill;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.WorldProjection;

public final class BlastVolume {
    private static final int bufferSize = 256;
    private static final int noiseSize = 256;
    private static final Vector4f colorModulator = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f modelOffset = new Vector3f(0.0F, 0.0F, 0.0F);
    private static final Matrix4f textureMatrix = new Matrix4f();
    private static final Matrix4f viewRotation = new Matrix4f();

    private static final RenderPipeline pipeline = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
            .withLocation(Identifier.of("vexance", "pipeline/blast_volume"))
            .withVertexShader(Identifier.of("vexance", "world/blast/vertex"))
            .withFragmentShader(Identifier.of("vexance", "world/blast/fragment"))
            .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
            .withUniform("BlastVolume", UniformType.UNIFORM_BUFFER)
            .withSampler("DepthSampler")
            .withSampler("NoiseSampler")
            .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build());

    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static GpuTexture noiseTexture;
    private static GpuTextureView noiseView;
    private static GpuTexture depthTexture;
    private static GpuTextureView depthView;
    private static int depthWidth;
    private static int depthHeight;
    private static int frame;

    private BlastVolume() {
    }

    public static void render(MinecraftClient client, Vec3d center, float radius, float groundY,
        float age, float life, float opacity, float turbulence, float heatLife,
        float fireIntensity, float smokeDensity, int smokeColor, float ringRadius,
        float ringThickness, float ringStrength) {
        if (opacity <= 0.002F || radius <= 0.01F) {
            return;
        }

        Framebuffer framebuffer = client.getFramebuffer();

        if (framebuffer == null) {
            return;
        }

        GpuTextureView sceneDepth = copyDepth(framebuffer);

        if (sceneDepth == null) {
            return;
        }

        init();
        frame = (frame + 1) % 997;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        viewRotation.rotation(camera.getRotation());

        dataBuffer.clear();
        dataBuffer.putFloat(framebuffer.textureWidth).putFloat(framebuffer.textureHeight)
            .putFloat(0.0F).putFloat((float) frame);
        writeMatrix(WorldProjection.get());
        writeMatrix(viewRotation);
        dataBuffer.putFloat((float) cameraPos.x).putFloat((float) cameraPos.y)
            .putFloat((float) cameraPos.z).putFloat(0.0F);
        dataBuffer.putFloat((float) center.x).putFloat((float) center.y)
            .putFloat((float) center.z).putFloat(radius);
        dataBuffer.putFloat(age).putFloat(life).putFloat(opacity).putFloat(turbulence);
        dataBuffer.putFloat(radius).putFloat(1.16F).putFloat(0.42F).putFloat(heatLife);
        dataBuffer.putFloat(1.0F).putFloat(0.52F).putFloat(0.16F).putFloat(fireIntensity);
        dataBuffer.putFloat((smokeColor >> 16 & 0xFF) / 255.0F)
            .putFloat((smokeColor >> 8 & 0xFF) / 255.0F)
            .putFloat((smokeColor & 0xFF) / 255.0F).putFloat(smokeDensity);
        dataBuffer.putFloat(groundY).putFloat(ringRadius).putFloat(ringThickness)
            .putFloat(ringStrength);
        dataBuffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().write(
            RenderSystem.getModelViewMatrix(), colorModulator, modelOffset, textureMatrix);

        try (RenderPass renderPass = encoder.createRenderPass(
            () -> "vexance:blast_volume", framebuffer.getColorAttachmentView(),
            OptionalInt.empty(), framebuffer.getDepthAttachmentView(), OptionalDouble.empty())) {
            renderPass.setPipeline(pipeline);
            renderPass.setVertexBuffer(0, dummyVertexBuffer);
            renderPass.bindTexture("DepthSampler", sceneDepth,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            renderPass.bindTexture("NoiseSampler", noiseView,
                RenderSystem.getSamplerCache().getRepeated(FilterMode.LINEAR));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("BlastVolume", uniformBuffer);
            renderPass.draw(0, 3);
        }
    }

    private static void init() {
        if (dataBuffer != null) {
            return;
        }

        dataBuffer = MemoryUtil.memAlloc(bufferSize);
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
            () -> "vexance:blast_vertex", GpuBuffer.USAGE_VERTEX,
            MemoryUtil.memAlloc(4).putInt(0).flip());
        uniformBuffer = RenderSystem.getDevice().createBuffer(
            () -> "vexance:blast_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
            bufferSize);

        NativeImage image = new NativeImage(noiseSize, noiseSize, false);
        Random random = new Random(-314159265L);

        for (int y = 0; y < noiseSize; y++) {
            for (int x = 0; x < noiseSize; x++) {
                image.setColorArgb(x, y, random.nextInt());
            }
        }

        noiseTexture = RenderSystem.getDevice().createTexture(
            () -> "vexance:blast_noise",
            GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
            TextureFormat.RGBA8, noiseSize, noiseSize, 1, 1);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(noiseTexture, image,
            0, 0, 0, 0, noiseSize, noiseSize, 0, 0);
        image.close();
        noiseView = RenderSystem.getDevice().createTextureView(noiseTexture);
    }

    private static GpuTextureView copyDepth(Framebuffer framebuffer) {
        int width = framebuffer.textureWidth;
        int height = framebuffer.textureHeight;

        if (depthTexture == null || width != depthWidth || height != depthHeight) {
            if (depthView != null) {
                depthView.close();
            }

            if (depthTexture != null) {
                depthTexture.close();
            }

            depthTexture = RenderSystem.getDevice().createTexture(
                () -> "vexance:blast_depth",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                TextureFormat.DEPTH32, width, height, 1, 1);
            depthView = RenderSystem.getDevice().createTextureView(depthTexture);
            depthWidth = width;
            depthHeight = height;
        }

        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            framebuffer.getDepthAttachment(), depthTexture,
            0, 0, 0, 0, 0, width, height);
        return depthView;
    }

    private static void writeMatrix(Matrix4f matrix) {
        dataBuffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02())
            .putFloat(matrix.m03());
        dataBuffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12())
            .putFloat(matrix.m13());
        dataBuffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22())
            .putFloat(matrix.m23());
        dataBuffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32())
            .putFloat(matrix.m33());
    }
}
