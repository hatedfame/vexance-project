package wtf.vexance.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class RoundRect {
    private static final int textureSize = 128;
    private static final int cornerTextureSize = 44;
    private static final float edgeSoftness = 1.6F;
    private static final Identifier id = Identifier.of("vexance", "soft_rounded_rect");

    private static boolean ready;
    private static boolean failed;

    private RoundRect() {
    }

    public static void draw(DrawContext context, float x, float y, float width, float height,
        float radius, int color) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }

        if (!textureReady()) {
            context.fill(Math.round(x), Math.round(y), Math.round(x + width),
                Math.round(y + height), color);
            return;
        }

        float round = Math.max(0.0F, Math.min(radius, Math.min(width, height) / 2.0F));

        if (round < 0.75F) {
            context.fill(Math.round(x), Math.round(y), Math.round(x + width),
                Math.round(y + height), color);
            return;
        }

        float corner = cornerTextureSize;
        float restWidth = width - round * 2.0F;
        float restHeight = height - round * 2.0F;

        slice(context, x + round, y + round, restWidth, restHeight, corner, corner,
            textureSize - corner * 2.0F, textureSize - corner * 2.0F, color);
        slice(context, x + round, y, restWidth, round, corner, 0.0F,
            textureSize - corner * 2.0F, corner, color);
        slice(context, x + round, y + height - round, restWidth, round, corner,
            textureSize - corner, textureSize - corner * 2.0F, corner, color);
        slice(context, x, y + round, round, restHeight, 0.0F, corner, corner,
            textureSize - corner * 2.0F, color);
        slice(context, x + width - round, y + round, round, restHeight, textureSize - corner,
            corner, corner, textureSize - corner * 2.0F, color);
        slice(context, x, y, round, round, 0.0F, 0.0F, corner, corner, color);
        slice(context, x + width - round, y, round, round, textureSize - corner, 0.0F,
            corner, corner, color);
        slice(context, x, y + height - round, round, round, 0.0F, textureSize - corner,
            corner, corner, color);
        slice(context, x + width - round, y + height - round, round, round,
            textureSize - corner, textureSize - corner, corner, corner, color);
    }

    private static void slice(DrawContext context, float x, float y, float width, float height,
        float sourceX, float sourceY, float sourceWidth, float sourceHeight, int color) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }

        context.drawTexture(RenderPipelines.GUI_TEXTURED, id, Math.round(x), Math.round(y),
            sourceX, sourceY, Math.round(width), Math.round(height), Math.round(sourceWidth),
            Math.round(sourceHeight), textureSize, textureSize, color);
    }

    private static boolean textureReady() {
        if (ready || failed) {
            return ready;
        }

        try {
            NativeImage image = new NativeImage(textureSize, textureSize, false);

            for (int py = 0; py < textureSize; py++) {
                for (int px = 0; px < textureSize; px++) {
                    image.setColorArgb(px, py, coverage(px + 0.5F, py + 0.5F));
                }
            }

            GpuSampler sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR, false);
            LinearTexture texture = new LinearTexture(() -> id.toString(), image, sampler);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            texture.upload();
            ready = true;
            return true;
        } catch (Exception exception) {
            failed = true;
            return false;
        }
    }

    private static int coverage(float px, float py) {
        float round = cornerTextureSize;
        float half = textureSize / 2.0F;
        float offsetX = Math.abs(px - half) - (half - round);
        float offsetY = Math.abs(py - half) - (half - round);
        float outsideX = Math.max(offsetX, 0.0F);
        float outsideY = Math.max(offsetY, 0.0F);
        float distance = (float) Math.sqrt(outsideX * outsideX + outsideY * outsideY)
            + Math.min(Math.max(offsetX, offsetY), 0.0F) - round;
        float alpha = Math.max(0.0F, Math.min(1.0F, 0.5F - distance / edgeSoftness));
        int shaded = Math.round(alpha * 255.0F);
        return shaded << 24 | 0xFFFFFF;
    }

    private static final class LinearTexture extends NativeImageBackedTexture {
        private final GpuSampler linearSampler;

        private LinearTexture(Supplier<String> label, NativeImage image, GpuSampler sampler) {
            super(label, image);
            linearSampler = sampler;
        }

        @Override
        public GpuSampler getSampler() {
            return linearSampler;
        }
    }
}
