package wtf.vexance.render.cosmetica;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

public final class CosmeticCapes {
    private CosmeticCapes() {
    }

    public static void apply(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || state.skinTextures == null
            || state.id != client.player.getId()) {
            return;
        }

        for (Cosmetica.Cosmetic cosmetic : Cosmetica.equipped()) {
            if (cosmetic.modelUrl() != null || !Cosmetica.downloaded(cosmetic.id())) {
                continue;
            }

            if (!"cape".equals(cosmetic.attachment()) && !"cloak".equals(cosmetic.attachment())) {
                continue;
            }

            CosmeticTextures.Texture texture = CosmeticTextures.cape(cosmetic.id(),
                cosmetic.frames());

            if (texture == null) {
                continue;
            }

            Identifier id = texture.id();
            state.skinTextures = new SkinTextures(state.skinTextures.body(),
                new AssetInfo.TextureAsset() {
                    @Override
                    public Identifier id() {
                        return id;
                    }

                    @Override
                    public Identifier texturePath() {
                        return id;
                    }
                }, state.skinTextures.elytra(), state.skinTextures.model(),
                state.skinTextures.secure());
            return;
        }
    }
}
