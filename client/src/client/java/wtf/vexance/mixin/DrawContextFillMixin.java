package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(DrawContext.class)
public class DrawContextFillMixin {
    @Inject(method = "fill(IIIII)V", at = @At("HEAD"), cancellable = true)
    private void vexance$styledPanel(int left, int top, int right, int bottom, int color,
        CallbackInfo info) {
        if (VanillaScreenStyle.splashActive || !VanillaScreenStyle.panelActive()) {
            return;
        }

        if (VanillaScreenStyle.panelFill(left, top, right, bottom, color)) {
            info.cancel();
        }
    }
}
