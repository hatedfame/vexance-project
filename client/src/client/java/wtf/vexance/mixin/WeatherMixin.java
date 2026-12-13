package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.modules.impl.world.NoWeather;

@Mixin(World.class)
public abstract class WeatherMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void vexance$noRain(float tickProgress, CallbackInfoReturnable<Float> info) {
        if (NoWeather.rain() && (Object) this == MinecraftClient.getInstance().world) {
            info.setReturnValue(0.0F);
        }
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void vexance$noThunder(float tickProgress, CallbackInfoReturnable<Float> info) {
        if (NoWeather.thunder() && (Object) this == MinecraftClient.getInstance().world) {
            info.setReturnValue(0.0F);
        }
    }
}
