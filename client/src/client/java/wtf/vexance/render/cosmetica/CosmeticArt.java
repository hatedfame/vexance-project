package wtf.vexance.render.cosmetica;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.joml.Matrix4f;
import wtf.vexance.render.hud.media.ArtworkPreloader;
import wtf.vexance.render.hud.media.MediaArtTexture;

public final class CosmeticArt {
    private static final int maxTextures = 64;
    private static final Map<String, MediaArtTexture> textures =
        new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, MediaArtTexture> eldest) {
                if (size() <= maxTextures) {
                    return false;
                }

                eldest.getValue().close();
                return true;
            }
        };

    private CosmeticArt() {
    }

    public static void forget(String id) {
        MediaArtTexture texture;

        synchronized (textures) {
            texture = textures.remove(id);
        }

        if (texture != null) {
            texture.close();
        }
    }

    public static boolean draw(Matrix4f matrix, String id, float x, float y, float size,
        float round, int alpha) {
        if (alpha <= 0) {
            return false;
        }

        MediaArtTexture texture;

        synchronized (textures) {
            texture = textures.get(id);
        }

        if (texture != null) {
            return texture.draw(matrix, x, y, size, round, alpha);
        }

        if (!Cosmetica.hasThumbnail(id)) {
            Cosmetica.requestThumbnail(id);
            return false;
        }

        Path file = Cosmetica.thumbnailFile(id);
        String key = "cos:" + id;
        int[] argb = ArtworkPreloader.take(key);

        if (argb == null) {
            if (file.getFileName().toString().endsWith(".webp")) {
                ArtworkPreloader.requestSheetFile(key, file);
            } else {
                ArtworkPreloader.requestFile(key, file);
            }

            return false;
        }

        MediaArtTexture created = new MediaArtTexture();

        if (!created.uploadArgb(key, argb)) {
            return false;
        }

        synchronized (textures) {
            textures.put(id, created);
        }

        return created.draw(matrix, x, y, size, round, alpha);
    }
}
