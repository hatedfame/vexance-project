package wtf.vexance.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(TextFieldWidget.class)
public class TextFieldWidgetMixin {
    @Redirect(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"))
    private void vexance$styledField(DrawContext context, RenderPipeline pipeline,
        Identifier identifier, int x, int y, int width, int height) {
        if (!VanillaScreenStyle.active()) {
            context.drawGuiTexture(pipeline, identifier, x, y, width, height);
            return;
        }

        VanillaScreenStyle.field((ClickableWidget) (Object) this, x, y, width, height);
    }
}
