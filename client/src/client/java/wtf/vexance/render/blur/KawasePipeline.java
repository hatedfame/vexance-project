package wtf.vexance.render.blur;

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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.config.HudConfig;
import wtf.vexance.config.OptimizationConfig;
import wtf.vexance.render.Batching;
import wtf.vexance.render.RenderUtil;

public final class KawasePipeline {
    private static final int iterations = 2;
    private static final int downsampleScale = 2;
    private static final int bufferSize = 256;
    private static final Vector4f colorModulator = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
    private static final Vector3f modelOffset = new Vector3f(0.0F, 0.0F, 0.0F);
    private static final Matrix4f textureMatrix = new Matrix4f();

    private static final RenderPipeline passPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_pass"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/system/system"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline cloudDownPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_cloud_down"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/cloud/down"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline cloudUpPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_cloud_up"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/cloud/up"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline atheryxDownPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_atheryx_down"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/atheryx/down"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline atheryxUpPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_atheryx_up"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/atheryx/up"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline gaussianPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_gaussian"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/system"))
                    .withFragmentShader(Identifier.of("vexance", "blur/system/gaussian"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline flowDownPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_flow_down"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/flow/down"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline flowUpPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_flow_up"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/flow/up"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline swiftDownPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_swift_down"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/swift/down"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline swiftUpPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_swift_up"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/swift/up"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline flowerDownPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_flower_down"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/flower/down"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline flowerUpPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_flower_up"))
                    .withVertexShader(Identifier.of("vexance", "blur/flow/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "blur/flower/up"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static final RenderPipeline finalPipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(Identifier.of("vexance", "pipeline/blur_final"))
                    .withVertexShader(Identifier.of("vexance", "blur/system/final"))
                    .withFragmentShader(Identifier.of("vexance", "blur/system/final"))
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build());

    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static GpuTexture copyTexture;
    private static GpuTextureView copyTextureView;
    private static final GpuTexture[] pingPongTextures = new GpuTexture[2];
    private static final GpuTextureView[] pingPongViews = new GpuTextureView[2];
    private static int lastWidth;
    private static int lastHeight;
    private static boolean blurred;
    private static int blurredSource;
    private static boolean captured;
    private static boolean blurRequested;

    private KawasePipeline() {
    }

    public static void captureIfRequested(MinecraftClient minecraftclient) {
        boolean wantsBlur = blurRequested;
        blurRequested = false;

        if (!wantsBlur) {
            if (minecraftclient.getFramebuffer() != null
                && minecraftclient.getFramebuffer().getColorAttachment() != null) {
                blurred = false;
                captured = true;
            }
            return;
        }

        capture(minecraftclient);
    }

    public static void capture(MinecraftClient minecraftclient) {
        if (minecraftclient.getFramebuffer() == null || minecraftclient.getFramebuffer().getColorAttachment() == null) {
            return;
        }

        init();

        int i = minecraftclient.getFramebuffer().textureWidth;
        int j = minecraftclient.getFramebuffer().textureHeight;
        ensureTextures(i, j, i / downsampleScale, j / downsampleScale);

        build(minecraftclient, i, j, i / downsampleScale, j / downsampleScale,
            RenderSystem.getSamplerCache().get(FilterMode.LINEAR), RenderSystem.getDynamicUniforms()
            .write(RenderSystem.getModelViewMatrix(), colorModulator, modelOffset, textureMatrix),
            RenderSystem.getDevice().createCommandEncoder());
        captured = true;
    }

    public static boolean captured() {
        return captured;
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height, float radius, float strength, float depth, float alpha) {
        draw(matrix, x, y, width, height, radius, strength, depth, alpha,
            HudConfig.blurSaturation, HudConfig.blurDarken);
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height,
        float radius, float strength, float depth, float alpha, float saturation, float darken) {
        if (width <= 0.0F || height <= 0.0F || alpha <= 0.0F) {
            return;
        }

        MinecraftClient minecraftclient = MinecraftClient.getInstance();
        if (minecraftclient.getFramebuffer() == null || minecraftclient.getFramebuffer().getColorAttachment() == null) {
            return;
        }

        if (!HudConfig.blurEnabled || OptimizationConfig.isBlurSuppressed()) {
            return;
        }

        blurRequested = true;
        init();

        int i = minecraftclient.getFramebuffer().textureWidth;
        int j = minecraftclient.getFramebuffer().textureHeight;
        ensureTextures(i, j, i / downsampleScale, j / downsampleScale);

        GpuSampler gpusampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        GpuBufferSlice gpubufferslice = RenderSystem.getDynamicUniforms()
                .write(RenderSystem.getModelViewMatrix(), colorModulator, modelOffset, textureMatrix);
        CommandEncoder commandencoder = RenderSystem.getDevice().createCommandEncoder();

        if (!blurred) {
            return;
        }

        Batching.drain();

        prepareFinalData(matrix, x, y, width, height, RenderUtil.scaledWidth(), RenderUtil.scaledHeight(),
            radius, depth, strength, alpha, saturation, darken);
        commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);

        try (RenderPass renderpass2 = commandencoder.createRenderPass(
                () -> "vexance:blur_final",
                minecraftclient.getFramebuffer().getColorAttachmentView(),
                OptionalInt.empty(),
                minecraftclient.getFramebuffer().getDepthAttachmentView(),
                OptionalDouble.empty())) {
            int[] scissor = RenderUtil.scissorRect();

            if (scissor != null) {
                renderpass2.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
            }

            renderpass2.setPipeline(finalPipeline);
            renderpass2.setVertexBuffer(0, dummyVertexBuffer);
            renderpass2.bindTexture("Sampler0", pingPongViews[blurredSource], gpusampler);
            RenderSystem.bindDefaultUniforms(renderpass2);
            renderpass2.setUniform("DynamicTransforms", gpubufferslice);
            renderpass2.setUniform("BlurData", uniformBuffer);
            renderpass2.draw(0, 6);
        }
    }

    public static GpuTextureView previewSource() {
        return copyTextureView;
    }

    public static int previewWidth() {
        return lastWidth;
    }

    public static int previewHeight() {
        return lastHeight;
    }

    public static void beginFrame() {
        if (!captured) {
            blurred = false;
        }

        captured = false;
    }

    private static void build(MinecraftClient minecraftclient, int fbWidth, int fbHeight, int blurWidth, int blurHeight, GpuSampler gpusampler, GpuBufferSlice gpubufferslice, CommandEncoder commandencoder) {
        prepareBlurData(fbWidth, fbHeight, fbWidth, fbHeight, 0.0F, 1.0F);
        commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
        runPass(passPipeline, minecraftclient.getFramebuffer().getColorAttachmentView(), copyTextureView, "blur_copy", gpusampler, gpubufferslice, commandencoder);

        float power = Math.max(0.0F, Math.min(1.5F, HudConfig.blurStrength));
        float radiusScale = 0.45F + 0.55F * power;
        int repeats = 1 + Math.round(Math.min(1.0F, power));
        int shader = HudConfig.blurShader;

        if (shader == HudConfig.blurCloud) {
            GpuTextureView source = copyTextureView;

            for (int r = 0; r < repeats; r++) {
                prepareBlurData(fbWidth, fbHeight, blurWidth, blurHeight, 0.0F, 1.0F);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(cloudDownPipeline, source, pingPongViews[0], "blur_cloud_down", gpusampler, gpubufferslice, commandencoder);

                prepareBlurData(blurWidth, blurHeight, blurWidth, blurHeight, 0.0F, 1.0F);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(cloudUpPipeline, pingPongViews[0], pingPongViews[1], "blur_cloud_up", gpusampler, gpubufferslice, commandencoder);
                source = pingPongViews[1];
            }

            blurredSource = 1;
        } else if (shader == HudConfig.blurGaussian) {
            GpuTextureView source = copyTextureView;
            float gaussianRadius = 3.0F + 3.0F * Math.min(1.0F, power);

            for (int r = 0; r < repeats; r++) {
                prepareGaussianData(fbWidth, fbHeight, 1.0F, 0.0F, gaussianRadius);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(gaussianPipeline, source, pingPongViews[0], "blur_gaussian_h", gpusampler, gpubufferslice, commandencoder);

                prepareGaussianData(blurWidth, blurHeight, 0.0F, 1.0F, gaussianRadius);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(gaussianPipeline, pingPongViews[0], pingPongViews[1], "blur_gaussian_v", gpusampler, gpubufferslice, commandencoder);
                source = pingPongViews[1];
            }

            blurredSource = 1;
        } else if (shader == HudConfig.blurAtheryx) {
            GpuTextureView source = copyTextureView;

            for (int r = 0; r < repeats; r++) {
                prepareBlurData(fbWidth, fbHeight, blurWidth, blurHeight, 0.0F, 1.0F);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(atheryxDownPipeline, source, pingPongViews[0], "blur_atheryx_down", gpusampler, gpubufferslice, commandencoder);

                prepareBlurData(blurWidth, blurHeight, blurWidth, blurHeight, 0.0F, 1.0F);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(atheryxUpPipeline, pingPongViews[0], pingPongViews[1], "blur_atheryx_up", gpusampler, gpubufferslice, commandencoder);
                source = pingPongViews[1];
            }

            blurredSource = 1;
        } else if (shader == HudConfig.blurFlow) {
            blurredSource = runFlowBank(flowDownPipeline, flowUpPipeline, gpusampler, gpubufferslice, commandencoder, repeats);
        } else if (shader == HudConfig.blurSwift) {
            blurredSource = runFlowBank(swiftDownPipeline, swiftUpPipeline, gpusampler, gpubufferslice, commandencoder, repeats);
        } else if (shader == HudConfig.blurFlower) {
            blurredSource = runFlowBank(flowerDownPipeline, flowerUpPipeline, gpusampler, gpubufferslice, commandencoder, repeats);
        } else {
            prepareBlurData(fbWidth, fbHeight, blurWidth, blurHeight, radiusScale, 1.0F);
            commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
            runPass(passPipeline, copyTextureView, pingPongViews[0], "blur_downsample", gpusampler, gpubufferslice, commandencoder);

            int n = Math.max(2, iterations + Math.round(2.0F * Math.min(1.0F, power)));
            float[] afloat = new float[]{1.0F, 2.0F, 2.0F, 3.0F};

            for (int o = 0; o < n; o++) {
                int p = o % 2;
                int q = (o + 1) % 2;
                float f = (o < afloat.length ? afloat[o] : 3.0F) * radiusScale;
                prepareBlurData(blurWidth, blurHeight, blurWidth, blurHeight, f, 1.0F);
                commandencoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);
                runPass(passPipeline, pingPongViews[p], pingPongViews[q], "blur_pass" + o, gpusampler, gpubufferslice, commandencoder);
            }

            blurredSource = n % 2;
        }

        blurred = true;
    }

    private static int runFlowBank(RenderPipeline downPipeline, RenderPipeline upPipeline, GpuSampler gpusampler, GpuBufferSlice gpubufferslice, CommandEncoder commandencoder, int repeats) {
        GpuTextureView source = copyTextureView;

        for (int r = 0; r < repeats; r++) {
            runFlowPass(downPipeline, source, pingPongViews[0], "blur_bank_down" + r, gpusampler, gpubufferslice, commandencoder);
            runFlowPass(upPipeline, pingPongViews[0], pingPongViews[1], "blur_bank_up" + r, gpusampler, gpubufferslice, commandencoder);
            source = pingPongViews[1];
        }

        return 1;
    }

    private static void runPass(RenderPipeline pipeline, GpuTextureView source, GpuTextureView target, String name, GpuSampler gpusampler, GpuBufferSlice gpubufferslice, CommandEncoder commandencoder) {
        try (RenderPass renderpass = commandencoder.createRenderPass(
                () -> "vexance:" + name, target, OptionalInt.empty(), null, OptionalDouble.empty())) {
            renderpass.setPipeline(pipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("Sampler0", source, gpusampler);
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", gpubufferslice);
            renderpass.setUniform("BlurData", uniformBuffer);
            renderpass.draw(0, 6);
        }
    }

    private static void runFlowPass(RenderPipeline pipeline, GpuTextureView source, GpuTextureView target, String name, GpuSampler gpusampler, GpuBufferSlice gpubufferslice, CommandEncoder commandencoder) {
        try (RenderPass renderpass = commandencoder.createRenderPass(
                () -> "vexance:" + name, target, OptionalInt.empty(), null, OptionalDouble.empty())) {
            renderpass.setPipeline(pipeline);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.bindTexture("Sampler0", source, gpusampler);
            RenderSystem.bindDefaultUniforms(renderpass);
            renderpass.setUniform("DynamicTransforms", gpubufferslice);
            renderpass.draw(0, 3);
        }
    }

    private static void init() {
        if (dataBuffer != null) {
            return;
        }

        dataBuffer = MemoryUtil.memAlloc(bufferSize);
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:blur_vertex", GpuBuffer.USAGE_VERTEX, MemoryUtil.memAlloc(4).putInt(0).flip());
    }

    private static void ensureTextures(int width, int height, int blurWidth, int blurHeight) {

        if (copyTexture != null && width == lastWidth && height == lastHeight) {
            return;
        }

        if (copyTextureView != null) {
            copyTextureView.close();
        }

        if (copyTexture != null) {
            copyTexture.close();
        }

        copyTexture = RenderSystem.getDevice().createTexture(
                () -> "vexance:blur_copy",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.RGBA8,
                width,
                height,
                1,
                1);
        copyTextureView = RenderSystem.getDevice().createTextureView(copyTexture);

        for (int i = 0; i < 2; i++) {
            if (pingPongViews[i] != null) {
                pingPongViews[i].close();
            }

            if (pingPongTextures[i] != null) {
                pingPongTextures[i].close();
            }

            int j = i;
            pingPongTextures[i] = RenderSystem.getDevice().createTexture(
                    () -> "vexance:blur_" + j,
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                    TextureFormat.RGBA8,
                    blurWidth,
                    blurHeight,
                    1,
                    1);
            pingPongViews[i] = RenderSystem.getDevice().createTextureView(pingPongTextures[i]);
        }

        lastWidth = width;
        lastHeight = height;
        blurred = false;
    }

    private static void prepareBlurData(int screenWidth, int screenHeight, int textureWidth, int textureHeight, float offset, float strength) {
        dataBuffer.clear();

        for (int i = 0; i < 16; i++) {
            dataBuffer.putFloat(0.0F);
        }

        dataBuffer.putFloat(0.0F).putFloat(0.0F).putFloat(screenWidth).putFloat(screenHeight);
        dataBuffer.putFloat(screenWidth).putFloat(screenHeight).putFloat(1.0F).putFloat(offset);
        dataBuffer.putFloat(textureWidth).putFloat(textureHeight).putFloat(1.0F).putFloat(strength);
        dataBuffer.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(0.0F);
        dataBuffer.flip();
        ensureBuffer();
    }

    private static void prepareGaussianData(int sourceWidth, int sourceHeight, float dirX, float dirY, float radius) {
        dataBuffer.clear();

        for (int i = 0; i < 16; i++) {
            dataBuffer.putFloat(0.0F);
        }

        dataBuffer.putFloat(0.0F).putFloat(0.0F).putFloat(sourceWidth).putFloat(sourceHeight);
        dataBuffer.putFloat(sourceWidth).putFloat(sourceHeight).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(sourceWidth).putFloat(sourceHeight).putFloat(1.0F).putFloat(1.0F);
        dataBuffer.putFloat(radius).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(dirX).putFloat(dirY).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(0.0F);
        dataBuffer.flip();
        ensureBuffer();
    }

    private static void prepareFinalData(Matrix4f matrix, float x, float y, float width, float height,
        int screenWidth, int screenHeight, float radius, float depth, float strength, float alpha,
        float saturation, float darken) {
        dataBuffer.clear();
        dataBuffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        dataBuffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        dataBuffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        dataBuffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        dataBuffer.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        dataBuffer.putFloat(screenWidth).putFloat(screenHeight).putFloat(0.0F).putFloat(0.0F);
        dataBuffer.putFloat(screenWidth).putFloat(screenHeight).putFloat(1.0F).putFloat(0.0F);
        dataBuffer.putFloat(radius).putFloat(radius).putFloat(radius).putFloat(radius);
        dataBuffer.putFloat(depth).putFloat(0.0F).putFloat(0.0F)
            .putFloat(HudConfig.cornerSmoothing);

        dataBuffer.putFloat(alpha).putFloat(saturation).putFloat(darken).putFloat(0.0F);
        dataBuffer.flip();
        ensureBuffer();
    }

    private static void ensureBuffer() {
        if (uniformBuffer == null) {
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:blur_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, bufferSize);
        }
    }
}
