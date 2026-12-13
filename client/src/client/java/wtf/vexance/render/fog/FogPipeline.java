package wtf.vexance.render.fog;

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
import java.util.Arrays;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.WorldProjection;

public final class FogPipeline {
    private static final int bufferSize = 768;
    private static final int wakeTotal = 8;
    private static final int noiseSize = 256;
    private static final Vector4f colorModulator = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f modelOffset = new Vector3f(0.0F, 0.0F, 0.0F);
    private static final Matrix4f textureMatrix = new Matrix4f();
    private static final Matrix4f viewRotation = new Matrix4f();
    private static final Matrix4f prevRotation = new Matrix4f();

    private static final RenderPipeline marchPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/flowfog_march"))
                    .withVertexShader(Identifier.of("vexance", "world/fog/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "world/fog/march"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("FlowFog", UniformType.UNIFORM_BUFFER)
                    .withSampler("DepthSampler")
                    .withSampler("NoiseSampler")
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline accumulatePipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/flowfog_accumulate"))
                    .withVertexShader(Identifier.of("vexance", "world/fog/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "world/fog/accumulate"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("FlowFog", UniformType.UNIFORM_BUFFER)
                    .withSampler("RawSampler")
                    .withSampler("HistorySampler")
                    .withSampler("DepthSampler")
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline resolvePipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/flowfog_resolve"))
                    .withVertexShader(Identifier.of("vexance", "world/fog/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "world/fog/resolve"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("FlowFog", UniformType.UNIFORM_BUFFER)
                    .withSampler("FogSampler")
                    .withSampler("DepthSampler")
                    .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static GpuTexture depthTexture;
    private static GpuTextureView depthView;
    private static int lastWidth;
    private static int lastHeight;
    private static int lastLowWidth;
    private static int lastLowHeight;
    private static int lastDownsample;
    private static GpuTexture rawTexture;
    private static GpuTextureView rawView;
    private static final GpuTexture[] historyTextures = new GpuTexture[2];
    private static final GpuTextureView[] historyViews = new GpuTextureView[2];
    private static GpuTexture noiseTexture;
    private static GpuTextureView noiseView;
    private static int historyWrite;
    private static boolean historyReady;
    private static int frameIndex;
    private static boolean camReady;
    private static double lastCamX;
    private static double lastCamY;
    private static double lastCamZ;

    private static final Matrix4f cleanProjection = new Matrix4f();
    private static boolean viewReady;
    private static final double[] wakeX = new double[wakeTotal];
    private static final double[] wakeY = new double[wakeTotal];
    private static final double[] wakeZ = new double[wakeTotal];
    private static final float[] wakeVX = new float[wakeTotal];
    private static final float[] wakeVY = new float[wakeTotal];
    private static final float[] wakeVZ = new float[wakeTotal];
    private static final float[] wakeStrength = new float[wakeTotal];
    private static final long[] wakeTime = new long[wakeTotal];
    private static double wakeHeadX;
    private static double wakeHeadY;
    private static double wakeHeadZ;
    private static double wakePrevX;
    private static double wakePrevY;
    private static double wakePrevZ;
    private static double velocityX;
    private static double velocityY;
    private static double velocityZ;
    private static Vec3d lastSample;
    private static float phaseTime;
    private static float phaseA;
    private static float phaseB;
    private static float phaseC;
    private static float anchorHeight = Float.NaN;
    private static ClientWorld anchorWorld;
    private static float daySmooth;
    private static CloudRenderMode savedCloud;
    private static long lastNanos;

    private FogPipeline() {
    }

    public static void render(MinecraftClient client, float density, float transparency,
        float clubs, float brightness, float falloff, float layerOffset, float size, float speed,
        float swirls, float sunLight, boolean parting, int tint, float opacity, int steps,
        float octaves, float lightOctaves, int downsample, boolean hideClouds) {
        if (opacity < 0.01F || density <= 0.0F) {
            restoreClouds(client);
            return;
        }

        Framebuffer framebuffer = client.getFramebuffer();

        if (framebuffer == null || framebuffer.getDepthAttachment() == null) {
            return;
        }

        GpuTextureView depthView = requireDepth(client, "fog_depth", framebuffer);

        if (depthView == null) {
            restoreClouds(client);
            return;
        }

        if (hideClouds) {
            if (savedCloud == null) {
                savedCloud = client.options.getCloudRenderModeValue();
            }

            client.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        } else {
            restoreClouds(client);
        }

        init();
        ensureTargets(framebuffer.textureWidth, framebuffer.textureHeight, downsample);

        frameIndex = (frameIndex + 1) % 1000;
        prepareData(client, framebuffer.textureWidth, framebuffer.textureHeight,
            density, transparency, clubs, brightness, falloff, layerOffset, size, speed,
            swirls, sunLight, parting, tint, opacity, steps, octaves, lightOctaves);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
            .write(RenderSystem.getModelViewMatrix(), colorModulator, modelOffset, textureMatrix);

        renderMarch(encoder, depthView, dynamicTransforms);
        GpuTextureView fogView = renderAccumulate(encoder, depthView, dynamicTransforms);
        renderResolve(encoder, framebuffer, fogView, depthView, dynamicTransforms);

        historyReady = true;
        historyWrite ^= 1;
    }

    private static void renderMarch(CommandEncoder encoder, GpuTextureView depthView,
        GpuBufferSlice dynamicTransforms) {
        try (RenderPass renderpass = encoder.createRenderPass(
                () -> "vexance:fog_march", rawView, OptionalInt.empty(),
                null, OptionalDouble.empty())) {
            renderpass.setPipeline(marchPipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("DepthSampler", depthView,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            renderpass.bindTexture("NoiseSampler", noiseView,
                RenderSystem.getSamplerCache().getRepeated(FilterMode.NEAREST));
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", dynamicTransforms);
            renderpass.setUniform("FlowFog", uniformBuffer);
            renderpass.draw(0, 3);
        }
    }

    private static GpuTextureView renderAccumulate(CommandEncoder encoder, GpuTextureView depthView,
        GpuBufferSlice dynamicTransforms) {
        GpuTextureView fogView = historyViews[historyWrite];

        try (RenderPass renderpass = encoder.createRenderPass(
                () -> "vexance:fog_accumulate", fogView, OptionalInt.empty(),
                null, OptionalDouble.empty())) {
            renderpass.setPipeline(accumulatePipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("RawSampler", rawView,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            renderpass.bindTexture("HistorySampler", historyViews[1 - historyWrite],
                RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
            renderpass.bindTexture("DepthSampler", depthView,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", dynamicTransforms);
            renderpass.setUniform("FlowFog", uniformBuffer);
            renderpass.draw(0, 3);
        }

        return fogView;
    }

    private static void renderResolve(CommandEncoder encoder, Framebuffer framebuffer,
        GpuTextureView fogView, GpuTextureView depthView, GpuBufferSlice dynamicTransforms) {
        try (RenderPass renderpass = encoder.createRenderPass(
                () -> "vexance:fog_resolve", framebuffer.getColorAttachmentView(),
                OptionalInt.empty(), framebuffer.getDepthAttachmentView(), OptionalDouble.empty())) {
            renderpass.setPipeline(resolvePipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("FogSampler", fogView,
                RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
            renderpass.bindTexture("DepthSampler", depthView,
                RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", dynamicTransforms);
            renderpass.setUniform("FlowFog", uniformBuffer);
            renderpass.draw(0, 3);
        }
    }

    public static void resetAnchor() {
        anchorHeight = Float.NaN;
    }

    public static void restoreClouds(MinecraftClient client) {
        if (savedCloud != null && client.options != null) {
            client.options.getCloudRenderMode().setValue(savedCloud);
            savedCloud = null;
        }
    }

    private static void prepareData(MinecraftClient client, int fullWidth, int fullHeight,
        float density, float transparency, float clubs, float brightness, float falloff,
        float layerOffset, float size, float speed, float swirls, float sunLight, boolean parting,
        int tint, float opacity, int steps, float octaves, float lightOctaves) {
        Camera camera = client.gameRenderer.getCamera();
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.05F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        float tickDelta = client.getRenderTickCounter().getTickProgress(false);
        Vec3d camPos = camera.getCameraPos();

        cleanProjection.set(WorldProjection.get());

        if (!viewReady) {
            wakePrevX = camPos.x;
            wakePrevY = camPos.y;
            wakePrevZ = camPos.z;
            viewReady = true;
        }

        double camJump = Math.max(Math.abs(camPos.x - lastCamX),
            Math.max(Math.abs(camPos.y - lastCamY), Math.abs(camPos.z - lastCamZ)));

        if (camReady && camJump > 6.0D) {
            historyReady = false;
        }

        lastCamX = camPos.x;
        lastCamY = camPos.y;
        lastCamZ = camPos.z;
        camReady = true;

        prevRotation.set(viewRotation);
        prevRotation.invert();
        viewRotation.rotation(camera.getRotation());

        double deltaX = camPos.x - wakePrevX;
        double deltaY = camPos.y - wakePrevY;
        double deltaZ = camPos.z - wakePrevZ;

        float dayFrac = ((float) (client.world.getTimeOfDay() % 24000L) + tickDelta) / 24000.0F;
        float angle = dayFrac * 6.2831855F;
        float sunElev = (float) Math.sin(angle);
        float dayTarget = clamp01((sunElev + 0.08F) / 0.30F);
        daySmooth += (dayTarget - daySmooth) * (1.0F - (float) Math.exp(-delta / 0.8F));
        float nightness = 1.0F - daySmooth;
        float horizon = smooth((float) Math.cos(angle) + 0.06F, 0.26F);
        float sunStrength = horizon * daySmooth * 0.4F * sunLight;
        float sunX = (float) Math.cos(angle);
        float sunY = (float) Math.sin(angle);
        float sunLen = (float) Math.sqrt(sunX * sunX + sunY * sunY + 0.0625F);
        float warmMix = clamp01(sunElev * 2.5F);

        float daylight = (0.13F + 0.55F * daySmooth) * (1.0F - 0.8F * nightness)
            + 0.12F * nightness;

        phaseTime += delta * speed;
        phaseA += delta * speed * 0.55F;
        phaseB += delta * speed * 0.16F;
        phaseC += delta * speed * 0.32F;

        int bx = (int) Math.floor(camPos.x);
        int bz = (int) Math.floor(camPos.z);
        if (Float.isNaN(anchorHeight) || anchorWorld != client.world) {
            anchorHeight = Math.min((float) client.world.getTopY(
                net.minecraft.world.Heightmap.Type.WORLD_SURFACE, bx, bz), (float) camPos.y) - 1.0F;
            anchorWorld = client.world;
        }

        int renderDist = Math.max(2, client.options.getViewDistance().getValue());
        float fadeDist = Math.max(128.0F, Math.min(1536.0F, renderDist * 24.0F));

        updateWake(new Vec3d(camPos.x, camPos.y + 0.9, camPos.z), delta, now, parting);
        wakePrevX = camPos.x;
        wakePrevY = camPos.y;
        wakePrevZ = camPos.z;

        float fogAmount = density * 0.25F * (1.0F - 0.75F * daySmooth);
        float windStrength = Math.max(0.18F + 0.82F * daySmooth, 1.0F);
        float densityPow = (float) (0.005D * Math.pow(80.0D, density));

        dataBuffer.clear();
        dataBuffer.putFloat(lastLowWidth).putFloat(lastLowHeight)
            .putFloat(fullWidth).putFloat(fullHeight);
        dataBuffer.putFloat((float) frameIndex).putFloat(historyReady ? 1.0F : 0.0F)
            .putFloat(0.0F).putFloat(0.0F);
        writeMatrix(cleanProjection);
        writeMatrix(viewRotation);
        writeMatrix(prevRotation);
        dataBuffer.putFloat((float) deltaX).putFloat((float) deltaY).putFloat((float) deltaZ)
            .putFloat(daylight);
        dataBuffer.putFloat((float) camPos.x).putFloat((float) camPos.y)
            .putFloat((float) camPos.z).putFloat(fadeDist);
        dataBuffer.putFloat(sunX / sunLen).putFloat(sunY / sunLen).putFloat(0.25F / sunLen)
            .putFloat(sunStrength);
        dataBuffer.putFloat(1.0F).putFloat(0.58F + 0.37F * warmMix)
            .putFloat(0.32F + 0.54F * warmMix).putFloat(0.0F);
        dataBuffer.putFloat(0.45F).putFloat(0.52F).putFloat(0.62F).putFloat(0.3F);
        dataBuffer.putFloat(fogAmount).putFloat(fogAmount * 0.72F).putFloat(fogAmount * 0.45F)
            .putFloat(windStrength);
        dataBuffer.putFloat((float) (tint >> 16 & 0xFF) / 255.0F)
            .putFloat((float) (tint >> 8 & 0xFF) / 255.0F)
            .putFloat((float) (tint & 0xFF) / 255.0F).putFloat(brightness);
        dataBuffer.putFloat((float) (tint >> 16 & 0xFF) / 255.0F)
            .putFloat((float) (tint >> 8 & 0xFF) / 255.0F)
            .putFloat((float) (tint & 0xFF) / 255.0F).putFloat((1.0F - transparency) * opacity);
        dataBuffer.putFloat(densityPow).putFloat(anchorHeight + layerOffset).putFloat(falloff * 0.05F)
            .putFloat(1.0F / (7.0F * size));
        dataBuffer.putFloat(phaseA).putFloat(phaseB).putFloat(phaseC).putFloat(phaseTime);
        dataBuffer.putFloat(swirls).putFloat(1.3F).putFloat(0.9F).putFloat(clubs);
        dataBuffer.putFloat(stepsRange(steps)).putFloat((float) steps).putFloat(octaves)
            .putFloat(lightOctaves);
        writeWake(now, parting, opacity);
        dataBuffer.flip();
    }

    private static float stepsRange(int steps) {
        return switch (steps) {
            case 24 -> 120.0F;
            case 32 -> 170.0F;
            case 64 -> 280.0F;
            default -> 200.0F;
        };
    }

    private static void updateWake(Vec3d pos, float delta, long now, boolean parting) {
        if (lastSample != null && delta > 0.0F) {
            double dx = (pos.x - lastSample.x) / delta;
            double dy = (pos.y - lastSample.y) / delta;
            double dz = (pos.z - lastSample.z) / delta;

            if (pos.distanceTo(lastSample) > 6.0D) {
                Arrays.fill(wakeTime, 0L);
                lastSample = null;
                velocityX = 0.0D;
                velocityY = 0.0D;
                velocityZ = 0.0D;
            } else {
                double damp = 1.0D - Math.exp(-delta * 8.0D);
                velocityX += (dx - velocityX) * damp;
                velocityY += (dy - velocityY) * damp;
                velocityZ += (dz - velocityZ) * damp;
            }
        }

        lastSample = pos;
        wakeHeadX = pos.x;
        wakeHeadY = pos.y;
        wakeHeadZ = pos.z;

        if (lastSample != null && parting
            && ((wakeX[0] - pos.x) * (wakeX[0] - pos.x)
                + (wakeY[0] - pos.y) * (wakeY[0] - pos.y)
                + (wakeZ[0] - pos.z) * (wakeZ[0] - pos.z) > 0.64D || wakeTime[0] == 0L)) {
            for (int i = wakeTotal - 1; i > 0; i--) {
                wakeX[i] = wakeX[i - 1];
                wakeY[i] = wakeY[i - 1];
                wakeZ[i] = wakeZ[i - 1];
                wakeVX[i] = wakeVX[i - 1];
                wakeVY[i] = wakeVY[i - 1];
                wakeVZ[i] = wakeVZ[i - 1];
                wakeStrength[i] = wakeStrength[i - 1];
                wakeTime[i] = wakeTime[i - 1];
            }

            wakeX[0] = pos.x;
            wakeY[0] = pos.y;
            wakeZ[0] = pos.z;
            wakeVX[0] = (float) velocityX;
            wakeVY[0] = (float) velocityY;
            wakeVZ[0] = (float) velocityZ;
            wakeStrength[0] = 1.0F;
            wakeTime[0] = now;
        }
    }

    private static void writeWake(long now, boolean parting, float opacity) {
        float reach = 0.0F;

        if (parting && wakeTime[0] != 0L) {
            for (int i = 0; i < wakeTotal; i++) {
                if (wakeTime[i] == 0L) {
                    continue;
                }

                float age = (now - wakeTime[i]) / 1.0E9F;
                float left = 1.0F - age / 1.2F;

                if (left <= 0.0F) {
                    wakeTime[i] = 0L;
                    continue;
                }

                double dx = wakeX[i] - wakeHeadX;
                double dy = wakeY[i] - wakeHeadY;
                double dz = wakeZ[i] - wakeHeadZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                reach = (float) Math.max(reach, dist + (1.25F + age * 0.9F) * 4.8F);
            }
        }

        dataBuffer.putFloat((float) wakeHeadX).putFloat((float) wakeHeadY)
            .putFloat((float) wakeHeadZ).putFloat(reach);

        for (int i = 0; i < wakeTotal; i++) {
            float strength = 0.0F;

            if (parting && wakeTime[i] != 0L) {
                float age = (now - wakeTime[i]) / 1.0E9F;
                float left = Math.max(0.0F, 1.0F - age / 1.2F);
                float speed = (float) Math.sqrt(wakeVX[i] * wakeVX[i]
                    + wakeVY[i] * wakeVY[i] + wakeVZ[i] * wakeVZ[i]);
                strength = wakeStrength[i] * left * left * Math.min(1.0F, speed / 3.0F) * opacity;
            }

            dataBuffer.putFloat((float) wakeX[i]).putFloat((float) wakeY[i])
                .putFloat((float) wakeZ[i]).putFloat(strength);
        }

        for (int i = 0; i < wakeTotal; i++) {
            float radius = 0.0F;

            if (parting && wakeTime[i] != 0L) {
                float age = (now - wakeTime[i]) / 1.0E9F;
                radius = 1.25F + age * 0.9F;
            }

            dataBuffer.putFloat(wakeVX[i] * 0.25F).putFloat(wakeVY[i] * 0.25F)
                .putFloat(wakeVZ[i] * 0.25F).putFloat(radius);
        }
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

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static float smooth(float value, float span) {
        float t = clamp01(value / span);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void init() {
        if (dataBuffer != null) {
            return;
        }

        dataBuffer = MemoryUtil.memAlloc(bufferSize);
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:fog_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:fog_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                bufferSize);
        createNoise();
    }

    private static void createNoise() {
        NativeImage image = new NativeImage(noiseSize, noiseSize, false);
        Random random = new Random(-783064L);

        for (int y = 0; y < noiseSize; y++) {
            for (int x = 0; x < noiseSize; x++) {
                image.setColorArgb(x, y, random.nextInt());
            }
        }

        noiseTexture = RenderSystem.getDevice().createTexture(
                () -> "vexance:fog_noise", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                TextureFormat.RGBA8, noiseSize, noiseSize, 1, 1);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(noiseTexture, image,
            0, 0, 0, 0, noiseSize, noiseSize, 0, 0);
        image.close();
        noiseView = RenderSystem.getDevice().createTextureView(noiseTexture);
    }

    private static void ensureTargets(int fullWidth, int fullHeight, int downsample) {
        int lowWidth = Math.max(1, fullWidth / downsample);
        int lowHeight = Math.max(1, fullHeight / downsample);

        if (rawView != null && lowWidth == lastLowWidth && lowHeight == lastLowHeight
            && downsample == lastDownsample) {
            return;
        }

        if (rawView != null) {
            rawView.close();
            rawTexture.close();
        }

        for (int i = 0; i < 2; i++) {
            int loop = i;
            if (historyViews[i] != null) {
                historyViews[i].close();
                historyTextures[i].close();
                historyViews[i] = null;
                historyTextures[i] = null;
            }

            historyTextures[i] = RenderSystem.getDevice().createTexture(
                    () -> "vexance:fog_history" + loop,
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                    TextureFormat.RGBA8, lowWidth, lowHeight, 1, 1);
            historyViews[i] = RenderSystem.getDevice().createTextureView(historyTextures[i]);
        }

        rawTexture = RenderSystem.getDevice().createTexture(
                () -> "vexance:fog_raw",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.RGBA8, lowWidth, lowHeight, 1, 1);
        rawView = RenderSystem.getDevice().createTextureView(rawTexture);
        lastLowWidth = lowWidth;
        lastLowHeight = lowHeight;
        lastDownsample = downsample;
        historyReady = false;
    }

    public static GpuTextureView requireDepth(MinecraftClient client, String label,
        Framebuffer framebuffer) {
        int width = framebuffer.textureWidth;
        int height = framebuffer.textureHeight;

        if (depthTexture == null || width != lastWidth || height != lastHeight) {
            if (depthView != null) {
                depthView.close();
            }

            if (depthTexture != null) {
                depthTexture.close();
            }

            depthTexture = RenderSystem.getDevice().createTexture(
                    () -> "vexance:" + label,
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    TextureFormat.DEPTH32,
                    width,
                    height,
                    1,
                    1);
            depthView = RenderSystem.getDevice().createTextureView(depthTexture);
            lastWidth = width;
            lastHeight = height;
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(framebuffer.getDepthAttachment(), depthTexture,
            0, 0, 0, 0, 0, width, height);
        return depthView;
    }
}
