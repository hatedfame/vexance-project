package wtf.vexance.mixin;

import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.MainMenuScreen;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(Screen.class)
public class ScreenBlurMixin {
    @Inject(method = "applyBlur", at = @At("HEAD"), cancellable = true, require = 0)
    private void vexance$skipVanillaBlur(CallbackInfo info) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof MainMenuScreen || VanillaScreenStyle.styledScreen(screen)) {
            info.cancel();
        }
    }

    @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void vexance$skipBlurredBackground(CallbackInfo info) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof MainMenuScreen || VanillaScreenStyle.styledScreen(screen)) {
            info.cancel();
        }
    }
}
