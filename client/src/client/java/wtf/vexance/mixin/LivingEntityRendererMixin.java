package wtf.vexance.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.modules.impl.render.Nametag;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Invoker("addFeature")
    protected abstract boolean vexance$addFeature(FeatureRenderer<?, ?> feature);

    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"),
        cancellable = true)
    private void vexance$hideNametag(LivingEntity entity, double distance,
        CallbackInfoReturnable<Boolean> cir) {
        if (Nametag.handles(entity)) {
            cir.setReturnValue(false);
        }
    }
}
