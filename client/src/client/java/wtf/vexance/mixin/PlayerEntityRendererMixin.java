package wtf.vexance.mixin;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.render.cosmetica.CosmeticCapes;
import wtf.vexance.render.cosmetica.CosmeticLayer;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRendererFactory$Context;Z)V",
        at = @At("TAIL"))
    private void vexance$addCosmeticLayer(EntityRendererFactory.Context context, boolean slim,
        CallbackInfo info) {
        ((LivingEntityRendererMixin) (Object) this).vexance$addFeature(
            new CosmeticLayer((FeatureRendererContext) this));
    }

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
        at = @At("TAIL"))
    private void vexance$cosmeticCape(PlayerLikeEntity player, PlayerEntityRenderState state,
        float tickDelta, CallbackInfo info) {
        CosmeticCapes.apply(state);
    }
}
