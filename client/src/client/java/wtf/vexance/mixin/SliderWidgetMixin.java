package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(SliderWidget.class)
public class SliderWidgetMixin {
    @Shadow
    protected double value;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void vexance$styledSlider(DrawContext context, int mouseX, int mouseY,
        float deltaTicks, CallbackInfo info) {
        if (!VanillaScreenStyle.active()) {
            return;
        }

        VanillaScreenStyle.slider((ClickableWidget) (Object) this, value);
        info.cancel();
    }
}
