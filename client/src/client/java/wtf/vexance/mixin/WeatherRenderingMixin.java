package wtf.vexance.mixin;

import net.minecraft.client.render.WeatherRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.config.AtmosphereConfig;
import wtf.vexance.config.OptimizationConfig;

@Mixin(WeatherRendering.class)
public class WeatherRenderingMixin {

    @Inject(method = "renderPrecipitation", at = @At("HEAD"), cancellable = true)
    private void vexance$removePrecipitation(CallbackInfo info) {
        if (OptimizationConfig.simplifiesParticles() || AtmosphereConfig.customPrecipitation()) {
            info.cancel();
        }
    }
}
