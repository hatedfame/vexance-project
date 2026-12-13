package wtf.vexance.render.hud.media;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.texture.NativeImage;
import org.joml.Matrix4f;
import wtf.vexance.render.image.ImagePipeline;

public final class MediaArtTexture {
    private GpuTextureView view;
    private String key = "";

    public boolean matches(String trackKey) {
        return view != null && key.equals(trackKey);
    }

    public String key() {
        return key;
    }

    public boolean uploadArgb(String trackKey, int[] argb) {
        if (argb == null || argb.length == 0) {
            return false;
        }

        if (matches(trackKey)) {
            return true;
        }

        int side = (int) Math.round(Math.sqrt(argb.length));

        if (side <= 0) {
            return false;
        }

        try {
            NativeImage image = new NativeImage(side, side, false);

            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    image.setColorArgb(x, y, argb[y * side + x]);
                }
            }

            GpuTextureView created = ImagePipeline.upload(image, "media_art", 1);

            if (created == null) {
                return false;
            }

            view = created;
            key = trackKey;
            return true;
        } catch (Throwable throwable) {
            System.out.println("[Vexance] обложка не читается: " + throwable);
            return false;
        }
    }

    public boolean draw(Matrix4f matrix, float x, float y, float size, float radius,
        float alpha) {
        if (view == null) {
            return false;
        }

        ImagePipeline.drawTexture(view, matrix, x, y, size, size, radius, alpha);
        return true;
    }

    public void close() {
        view = null;
        key = "";
    }
}
