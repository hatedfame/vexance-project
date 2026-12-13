package wtf.vexance.mixin;

import net.minecraft.client.font.DrawnTextConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"))
    private void vexance$styledButton(DrawContext context, int mouseX, int mouseY,
        float deltaTicks, CallbackInfo info) {
        if (VanillaScreenStyle.active()) {
            VanillaScreenStyle.button(context, (ClickableWidget) (Object) this);
        }
    }

    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void vexance$skipVanillaButton(DrawContext context, CallbackInfo info) {
        if (VanillaScreenStyle.active()) {
            info.cancel();
        }
    }

    @Inject(method = "drawLabel", at = @At("HEAD"), cancellable = true)
    private void vexance$styledLabel(DrawnTextConsumer consumer, CallbackInfo info) {
        if (VanillaScreenStyle.active()) {
            VanillaScreenStyle.label((ClickableWidget) (Object) this);
            info.cancel();
        }
    }
}
