package wtf.vexance.mixin;

import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.OptimizationConfig;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererLodMixin {
    @Inject(method = "shouldRenderFeatures(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)Z",
        at = @At("HEAD"), cancellable = true)
    private void vexance$skipFarFeatures(PlayerEntityRenderState state,
        CallbackInfoReturnable<Boolean> cir) {
        if (OptimizationConfig.enabled
            && state.squaredDistanceToCamera > OptimizationConfig.entityDetailSquared()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
        at = @At("TAIL"))
    private void vexance$hideFarOuterLayer(PlayerLikeEntity player, PlayerEntityRenderState state,
        float tickDelta, CallbackInfo ci) {
        if (!OptimizationConfig.enabled
            || state.squaredDistanceToCamera <= OptimizationConfig.entityDetailSquared()) {
            return;
        }

        state.hatVisible = false;
        state.jacketVisible = false;
        state.leftPantsLegVisible = false;
        state.rightPantsLegVisible = false;
        state.leftSleeveVisible = false;
        state.rightSleeveVisible = false;
        state.capeVisible = false;
    }
}
