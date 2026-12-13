package wtf.vexance.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(DrawContext.class)
public class DrawContextTextMixin {
    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledText(TextRenderer renderer, OrderedText text, int x, int y,
        int color, boolean shadow, CallbackInfo info) {
        if (styled(renderer, text == null ? null : VanillaScreenStyle.plain(text), x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledStringText(TextRenderer renderer, String text, int x, int y,
        int color, boolean shadow, CallbackInfo info) {
        if (styled(renderer, text, x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledComponentText(TextRenderer renderer, Text text, int x, int y,
        int color, boolean shadow, CallbackInfo info) {
        if (styled(renderer, text == null ? null : text.getString(), x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledShadowString(TextRenderer renderer, String text, int x, int y,
        int color, CallbackInfo info) {
        if (styled(renderer, text, x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledShadowText(TextRenderer renderer, OrderedText text, int x, int y,
        int color, CallbackInfo info) {
        if (styled(renderer, text == null ? null : VanillaScreenStyle.plain(text), x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledShadowComponent(TextRenderer renderer, Text text, int x, int y,
        int color, CallbackInfo info) {
        if (styled(renderer, text == null ? null : text.getString(), x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledCenteredString(TextRenderer renderer, String text, int centerX,
        int y, int color, CallbackInfo info) {
        if (centered(renderer, text, centerX, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledCenteredText(TextRenderer renderer, OrderedText text, int centerX,
        int y, int color, CallbackInfo info) {
        if (centered(renderer, text == null ? null : VanillaScreenStyle.plain(text), centerX, y,
            color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledCenteredComponent(TextRenderer renderer, Text text, int centerX,
        int y, int color, CallbackInfo info) {
        if (centered(renderer, text == null ? null : text.getString(), centerX, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "drawTextWithBackground(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIII)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$styledBackgroundText(TextRenderer renderer, Text text, int x, int y,
        int color, int backgroundColor, CallbackInfo info) {
        if (styled(renderer, text == null ? null : text.getString(), x, y, color)) {
            info.cancel();
        }
    }

    @Inject(method = "enableScissor", at = @At("HEAD"))
    private void vexance$pushTextScissor(int left, int top, int right, int bottom, CallbackInfo info) {
        VanillaScreenStyle.pushScissor(left, top, right, bottom);
    }

    @Inject(method = "disableScissor", at = @At("HEAD"))
    private void vexance$popTextScissor(CallbackInfo info) {
        VanillaScreenStyle.popScissor();
    }

    private boolean styled(TextRenderer renderer, String value, int x, int y, int color) {
        if (VanillaScreenStyle.splashActive || VanillaScreenStyle.chatScreen()
            || !VanillaScreenStyle.active() || value == null) {
            return false;
        }

        VanillaScreenStyle.regularText(value, x, y, VanillaScreenStyle.textColor(color),
            renderer.fontHeight, ((DrawContext) (Object) this).getMatrices());
        return true;
    }

    private boolean centered(TextRenderer renderer, String value, int centerX, int y,
        int color) {
        if (VanillaScreenStyle.splashActive || VanillaScreenStyle.chatScreen()
            || !VanillaScreenStyle.active() || value == null) {
            return false;
        }

        VanillaScreenStyle.centeredText(value, centerX, y, VanillaScreenStyle.textColor(color),
            renderer.fontHeight, ((DrawContext) (Object) this).getMatrices());
        return true;
    }
}
