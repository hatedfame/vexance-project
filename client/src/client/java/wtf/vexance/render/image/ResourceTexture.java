package wtf.vexance.render.image;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public final class ResourceTexture {
    private final Identifier id;

    public ResourceTexture(Identifier textureId) {
        id = textureId;
    }

    public GpuTextureView texture() {
        ExternalAssets.ensureRegistered(id);
        AbstractTexture texture = MinecraftClient.getInstance().getTextureManager().getTexture(id);

        if (texture == null) {
            return null;
        }

        return texture.getGlTextureView();
    }

    public boolean ready() {
        return texture() != null;
    }

    public boolean draw(Matrix4f matrix, float x, float y, float width, float height,
        float radius, float alpha) {
        return drawRegion(matrix, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, radius, alpha);
    }

    public boolean drawRegion(Matrix4f matrix, float x, float y, float width, float height,
        float uvLeft, float uvTop, float uvRight, float uvBottom, float radius, float alpha) {
        GpuTextureView textureView = texture();

        if (textureView == null) {
            return false;
        }

        ImagePipeline.drawRegion(textureView, matrix, x, y, width, height, uvLeft, uvTop, uvRight,
            uvBottom, radius, alpha);
        return true;
    }
}
