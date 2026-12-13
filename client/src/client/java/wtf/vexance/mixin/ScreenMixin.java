package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.player.ShulkerPreview;

@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void vexance$shulkerPreview(DrawContext context, int mouseX, int mouseY,
        float deltaTicks, CallbackInfo info) {
        if (!((Object) this instanceof HandledScreen<?> handledScreen)) {
            return;
        }

        Slot slot = ((HandledScreenAccessor) handledScreen).vexance$focusedSlot();

        if (slot != null && slot.hasStack()) {
            ShulkerPreview.drawHover(context, slot.getStack(), mouseX, mouseY);
        }
    }
}
