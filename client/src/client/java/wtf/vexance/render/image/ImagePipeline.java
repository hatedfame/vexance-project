package wtf.vexance.render.image;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Batching;
import wtf.vexance.render.RenderUtil;

public final class ImagePipeline {
    private static final int uniformDataSize = 144;
    private static final int slotCount = 4096;
    private static final Identifier avatarId = Identifier.of("vexance", "textures/ui/avatar.png");
    private static final Identifier generatedWhiteId = Identifier.of("vexance", "generated/white");
    private static final Identifier generatedGlowId = Identifier.of("vexance", "generated/glow");

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer uniformData;
    private static boolean initialized;
    private static final Map<Identifier, GpuTextureView> loaded = new HashMap<>();
    private static final Map<Identifier, GpuTextureView> blurred = new HashMap<>();
    private static GpuTextureView whiteView;
    private static boolean whiteAttempted;
    private static boolean whiteRegistered;
    private static boolean glowRegistered;

    private ImagePipeline() {
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height, float radius, float alpha) {
        drawTexture(avatar(), matrix, x, y, width, height, radius, alpha);
    }

    public static void drawTexture(GpuTextureView texture, Matrix4f matrix, float x, float y,
        float width, float height, float radius, float alpha) {
        drawRegion(texture, matrix, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, radius, alpha);
    }

    public static void drawRegion(GpuTextureView texture, Matrix4f matrix, float x, float y,
        float width, float height, float uvLeft, float uvTop, float uvRight, float uvBottom,
        float radius, float alpha) {
        drawRegion(texture, matrix, x, y, width, height, uvLeft, uvTop, uvRight, uvBottom,
            radius, alpha, FilterMode.LINEAR, 0xFFFFFFFF);
    }

    public static void drawRegion(GpuTextureView texture, Matrix4f matrix, float x, float y,
        float width, float height, float uvLeft, float uvTop, float uvRight, float uvBottom,
        float radius, float alpha, FilterMode filter) {
        drawRegion(texture, matrix, x, y, width, height, uvLeft, uvTop, uvRight, uvBottom,
            radius, alpha, filter, 0xFFFFFFFF);
    }

    public static void drawRegionTinted(GpuTextureView texture, Matrix4f matrix, float x, float y,
        float width, float height, float uvLeft, float uvTop, float uvRight, float uvBottom,
        float radius, float alpha, int color) {
        drawRegion(texture, matrix, x, y, width, height, uvLeft, uvTop, uvRight, uvBottom,
            radius, alpha, FilterMode.LINEAR, color);
    }

    private static void drawRegion(GpuTextureView texture, Matrix4f matrix, float x, float y,
        float width, float height, float uvLeft, float uvTop, float uvRight, float uvBottom,
        float radius, float alpha, FilterMode filter, int tintColor) {
        if (texture == null || width <= 0.0F || height <= 0.0F || alpha <= 0.001F) {
            return;
        }

        if (!init()) {
            return;
        }

        uniformData.clear();
        uniformData.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        uniformData.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        uniformData.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        uniformData.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        uniformData.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        uniformData.putFloat(radius).putFloat(alpha).putFloat(0.0F).putFloat(0.0F);
        uniformData.putFloat(0.0F).putFloat(HudConfig.cornerSmoothing).putFloat(0.0F)
            .putFloat(0.0F);
        uniformData.putFloat(uvLeft).putFloat(uvTop).putFloat(uvRight).putFloat(uvBottom);
        uniformData.putFloat((tintColor >> 16 & 0xFF) / 255.0F)
            .putFloat((tintColor >> 8 & 0xFF) / 255.0F)
            .putFloat((tintColor & 0xFF) / 255.0F)
            .putFloat((tintColor >>> 24) / 255.0F);
        uniformData.flip();

        GpuSampler gpusampler = RenderSystem.getSamplerCache().get(filter);
        Batching.image(pipeline, dummyVertexBuffer, uniformBuffer, texture, gpusampler,
            uniformData, RenderUtil.scissorRect());
    }

    private static InputStream openTextureStream(Identifier textureId) throws IOException {
        InputStream external = ExternalAssets.open(textureId);

        if (external != null) {
            return external;
        }

        return MinecraftClient.getInstance().getResourceManager()
            .getResource(textureId).orElseThrow().getInputStream();
    }

    public static GpuTextureView load(Identifier textureId) {
        GpuTextureView cached = loaded.get(textureId);

        if (cached != null || loaded.containsKey(textureId)) {
            return cached;
        }

        try (InputStream inputstream = openTextureStream(textureId)) {
            GpuTextureView view = upload(NativeImage.read(inputstream), textureId.toString(), 1);
            loaded.put(textureId, view);
            return view;
        } catch (Exception exception) {
            wtf.vexance.render.Warnings.warn("texture:" + textureId,
                "текстура не загрузилась: " + textureId);
            loaded.put(textureId, null);
            return null;
        }
    }

    public static GpuTextureView white() {
        if (whiteAttempted) {
            return whiteView;
        }

        whiteAttempted = true;

        try {
            whiteView = upload(whiteImage(), "white", 1);
        } catch (Exception exception) {
            whiteView = null;
        }

        return whiteView;
    }

    public static Identifier whiteIdentifier() {
        if (!whiteRegistered) {
            whiteRegistered = true;
            MinecraftClient.getInstance().getTextureManager().registerTexture(generatedWhiteId,
                new NativeImageBackedTexture(() -> "vexance:white", whiteImage()));
        }

        return generatedWhiteId;
    }

    private static NativeImage whiteImage() {
        NativeImage image = new NativeImage(1, 1, false);
        image.setColorArgb(0, 0, 0xFFFFFFFF);
        return image;
    }

    public static Identifier glowIdentifier() {
        if (!glowRegistered) {
            glowRegistered = true;
            MinecraftClient.getInstance().getTextureManager().registerTexture(generatedGlowId,
                new NativeImageBackedTexture(() -> "vexance:glow", glowImage()));
        }

        return generatedGlowId;
    }

    private static NativeImage glowImage() {
        int size = 64;
        NativeImage image = new NativeImage(size, size, false);
        float center = (size - 1) / 2.0F;
        float radius = size / 2.0F;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = x - center;
                float dy = y - center;
                float distance = (float) Math.sqrt(dx * dx + dy * dy) / radius;
                float falloff = (float) Math.pow(Math.max(0.0F, 1.0F - distance), 1.7);
                int alpha = Math.round(Math.min(1.0F, falloff) * 255.0F);
                image.setColorArgb(x, y, alpha << 24 | 0xFFFFFF);
            }
        }

        return image;
    }

    public static GpuTextureView loadBlurred(Identifier textureId, int factor) {
        GpuTextureView cached = blurred.get(textureId);

        if (cached != null || blurred.containsKey(textureId)) {
            return cached;
        }

        try (InputStream inputstream = openTextureStream(textureId)) {
            NativeImage image = NativeImage.read(inputstream);
            NativeImage reduced = reduce(image, factor);
            GpuTextureView view = upload(reduced, textureId + "-frosted", 1);
            blurred.put(textureId, view);
            return view;
        } catch (Exception exception) {
            blurred.put(textureId, null);
            return null;
        }
    }

    private static NativeImage reduce(NativeImage image, int factor) {
        int step = Math.max(1, factor);
        int width = Math.max(1, image.getWidth() / step);
        int height = Math.max(1, image.getHeight() / step);
        NativeImage out = new NativeImage(width, height, false);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int a = 0;
                int r = 0;
                int g = 0;
                int b = 0;
                int count = 0;

                for (int oy = 0; oy < step; oy++) {
                    int sy = Math.min(y * step + oy, image.getHeight() - 1);

                    for (int ox = 0; ox < step; ox++) {
                        int sx = Math.min(x * step + ox, image.getWidth() - 1);
                        int color = image.getColorArgb(sx, sy);
                        a += color >>> 24 & 0xFF;
                        r += color >> 16 & 0xFF;
                        g += color >> 8 & 0xFF;
                        b += color & 0xFF;
                        count++;
                    }
                }

                out.setColorArgb(x, y, (a / count) << 24 | (r / count) << 16 | (g / count) << 8
                    | (b / count));
            }
        }

        image.close();
        return out;
    }

    public static GpuTextureView upload(NativeImage image, String label, int mips) {
        try {
            int levels = Math.max(1, mips);

            if (levels > 1) {
                int longest = Math.max(image.getWidth(), image.getHeight());
                int available = 0;

                for (int size = longest; size > 0; size >>= 1) {
                    available++;
                }

                levels = Math.max(1, Math.min(levels, available));
            }

            GpuTexture gputexture = RenderSystem.getDevice().createTexture(
                    () -> "vexance:" + label,
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    TextureFormat.RGBA8,
                    image.getWidth(),
                    image.getHeight(),
                    1,
                    levels);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(gputexture, image,
                0, 0, 0, 0, image.getWidth(), image.getHeight(), 0, 0);
            NativeImage level = image;

            for (int i = 1; i < levels; i++) {
                level = downscale(level);
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(gputexture, level,
                    i, 0, 0, 0, level.getWidth(), level.getHeight(), 0, 0);
            }

            level.close();
            return RenderSystem.getDevice().createTextureView(gputexture);
        } catch (Exception exception) {
            System.out.println("[Vexance] upload fail " + label + ": " + exception);
            image.close();
            return null;
        }
    }

    private static boolean init() {
        if (initialized) {
            return pipeline != null;
        }

        initialized = true;

        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/image"))
                    .withVertexShader(Identifier.of("vexance", "hud/image/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "hud/image/fragment"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("ImageData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:image_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    uniformDataSize * slotCount);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:image_vertex", GpuBuffer.USAGE_VERTEX,
                    MemoryUtil.memAlloc(4).putInt(0).flip());
            uniformData = MemoryUtil.memAlloc(uniformDataSize);
        } catch (Exception exception) {
            pipeline = null;
        }

        return pipeline != null;
    }

    private static GpuTextureView avatar() {
        return load(avatarId);
    }

    private static NativeImage downscale(NativeImage image) {
        int width = Math.max(1, image.getWidth() / 2);
        int height = Math.max(1, image.getHeight() / 2);

        if (width == image.getWidth() && height == image.getHeight()) {
            return image;
        }

        NativeImage out = new NativeImage(width, height, false);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int sx = Math.min(x * 2, image.getWidth() - 1);
                int sy = Math.min(y * 2, image.getHeight() - 1);
                int c0 = image.getColorArgb(sx, sy);
                int c1 = image.getColorArgb(Math.min(sx + 1, image.getWidth() - 1), sy);
                int c2 = image.getColorArgb(sx, Math.min(sy + 1, image.getHeight() - 1));
                int c3 = image.getColorArgb(Math.min(sx + 1, image.getWidth() - 1),
                    Math.min(sy + 1, image.getHeight() - 1));
                int a = Math.max(1, ((c0 >> 24 & 0xFF) + (c1 >> 24 & 0xFF) + (c2 >> 24 & 0xFF)
                    + (c3 >> 24 & 0xFF)) / 4);
                int r = ((c0 >> 16 & 0xFF) + (c1 >> 16 & 0xFF) + (c2 >> 16 & 0xFF) + (c3 >> 16 & 0xFF)) / 4;
                int g = ((c0 >> 8 & 0xFF) + (c1 >> 8 & 0xFF) + (c2 >> 8 & 0xFF) + (c3 >> 8 & 0xFF)) / 4;
                int b = ((c0 >> 0 & 0xFF) + (c1 >> 0 & 0xFF) + (c2 >> 0 & 0xFF) + (c3 >> 0 & 0xFF)) / 4;

                out.setColorArgb(x, y, a << 24 | r << 16 | g << 8 | b);
            }
        }

        image.close();
        return out;
    }
}
