package wtf.vexance.mixin;

import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.OptimizationConfig;

@Mixin(InactivityFpsLimiter.class)
public abstract class InactivityFpsLimiterMixin {
    @Shadow
    private int maxFps;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void vexance$optimizationActive(CallbackInfoReturnable<Integer> info) {
        if (OptimizationConfig.enabled) {
            info.setReturnValue(maxFps);
        }
    }
}
