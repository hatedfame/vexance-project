package wtf.vexance.mixin;

import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.TextGuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(GuiRenderState.class)
public class GuiRenderStateTextMixin {
    @Inject(method = "addText", at = @At("HEAD"), cancellable = true)
    private void vexance$styledQueuedText(TextGuiElementRenderState state, CallbackInfo info) {
        if (VanillaScreenStyle.queuedText(state.orderedText, state.x, state.y, state.color,
            state.clipBounds, state.matrix, state.textRenderer.fontHeight)) {
            info.cancel();
        }
    }
}
