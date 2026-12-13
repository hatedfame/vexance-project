package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void vexance$styledBackground(DrawContext context, int mouseX, int mouseY,
        float deltaTicks, CallbackInfo info) {
        Screen screen = (Screen) (Object) this;
        HudScreens.drawBeforeScreen(screen);

        if (!VanillaScreenStyle.active()) {
            return;
        }

        VanillaScreenStyle.background(screen, screen.width, screen.height);
        info.cancel();
    }
}
