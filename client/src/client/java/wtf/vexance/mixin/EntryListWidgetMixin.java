package wtf.vexance.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.ui.vanilla.VanillaScreenStyle;

@Mixin(EntryListWidget.class)
public class EntryListWidgetMixin {
    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true)
    private void vexance$styledListBackground(DrawContext context, CallbackInfo info) {
        if (!VanillaScreenStyle.active()) {
            return;
        }

        EntryListWidget<?> list = (EntryListWidget<?>) (Object) this;
        VanillaScreenStyle.panel(list.getX(), list.getY(), list.getWidth(),
            list.getHeight(), 10.0F, 0.85F);
        info.cancel();
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true)
    private void vexance$styledSeparators(DrawContext context, CallbackInfo info) {
        if (!VanillaScreenStyle.active()) {
            return;
        }

        EntryListWidget<?> list = (EntryListWidget<?>) (Object) this;
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.drawRoundedRect(matrix, list.getX(), list.getY() - 2.0F, list.getWidth(),
            2.0F, 1.0F, Theme.withAlpha(Theme.panelBorder(), 120));
        RenderUtil.drawRoundedRect(matrix, list.getX(), list.getBottom(), list.getWidth(),
            2.0F, 1.0F, Theme.withAlpha(Theme.panelBorder(), 120));
        info.cancel();
    }

    @ModifyVariable(method = "drawSelectionHighlight", at = @At("HEAD"), argsOnly = true)
    private int vexance$selectionColor(int color) {
        if (!VanillaScreenStyle.active()) {
            return color;
        }

        return Theme.accent();
    }
}
