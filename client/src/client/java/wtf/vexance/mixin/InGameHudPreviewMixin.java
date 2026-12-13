package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.player.ShulkerPreview;

@Mixin(InGameHud.class)
public class InGameHudPreviewMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;"
        + "Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("RETURN"))
    private void vexance$shulkerPreview(DrawContext context, RenderTickCounter tickCounter,
        CallbackInfo info) {
        ShulkerPreview.drawWorld(context);
    }
}
