package wtf.vexance.render.cosmetica;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class CosmeticTextures {
    public record Texture(Identifier id, int frames) {
    }

    private static final Map<String, Texture> textures = new HashMap<>();
    private static final Map<String, Texture> capes = new HashMap<>();

    private CosmeticTextures() {
    }

    public static Texture get(String cosmeticId, int frames) {
        Texture existing = textures.get(cosmeticId);

        if (existing != null && existing.frames() == frames) {
            return existing;
        }

        if (!RenderSystem.isOnRenderThread()) {
            return existing;
        }

        try {
            InputStream stream = Files.newInputStream(Cosmetica.folder(cosmeticId)
                .resolve("texture.png"));
            NativeImage image = NativeImage.read(stream);
            int clampedFrames = Math.max(1, frames);
            NativeImageBackedTexture texture = new NativeImageBackedTexture(
                () -> "vexance cosmetic " + cosmeticId, image);
            Identifier id = Identifier.of("vexance", "cosmetic/" + Cosmetica.pathSafe(cosmeticId));
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            texture.upload();
            Texture entry = new Texture(id, clampedFrames);
            textures.put(cosmeticId, entry);
            return entry;
        } catch (Exception exception) {
            return existing;
        }
    }

    public static void drop(String cosmeticId) {
        Texture existing = textures.remove(cosmeticId);

        if (existing != null) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(existing.id());
        }

        Texture cape = capes.remove(cosmeticId);

        if (cape != null) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(cape.id());
        }
    }

    public static Texture cape(String cosmeticId, int frames) {
        Texture existing = capes.get(cosmeticId);

        if (existing != null) {
            return existing;
        }

        if (!RenderSystem.isOnRenderThread()) {
            return existing;
        }

        try {
            InputStream stream = Files.newInputStream(Cosmetica.folder(cosmeticId)
                .resolve("texture.png"));
            NativeImage image = NativeImage.read(stream);
            int clampedFrames = Math.max(1, frames);

            if (clampedFrames > 1 && image.getHeight() > clampedFrames) {
                int frameHeight = image.getHeight() / clampedFrames;
                int width = image.getWidth();
                NativeImage frame = new NativeImage(width, frameHeight, false);

                for (int y = 0; y < frameHeight; y++) {
                    for (int x = 0; x < width; x++) {
                        frame.setColorArgb(x, y, image.getColorArgb(x, y));
                    }
                }

                image.close();
                image = frame;
            }

            NativeImageBackedTexture texture = new NativeImageBackedTexture(
                () -> "vexance cosmetic cape " + cosmeticId, image);
            Identifier id = Identifier.of("vexance", "cosmetic_cape/" + Cosmetica.pathSafe(cosmeticId));
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            texture.upload();
            Texture entry = new Texture(id, clampedFrames);
            capes.put(cosmeticId, entry);
            return entry;
        } catch (Exception exception) {
            return existing;
        }
    }
}
