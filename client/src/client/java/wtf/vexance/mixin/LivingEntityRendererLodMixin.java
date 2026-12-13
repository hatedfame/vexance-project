package wtf.vexance.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.OptimizationConfig;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererLodMixin {
    @Inject(method = "shouldRenderFeatures(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)Z",
        at = @At("HEAD"), cancellable = true)
    private void vexance$skipFarFeatures(LivingEntityRenderState state,
        CallbackInfoReturnable<Boolean> cir) {
        if (OptimizationConfig.enabled
            && state.squaredDistanceToCamera > OptimizationConfig.entityDetailSquared()) {
            cir.setReturnValue(false);
        }
    }
}
