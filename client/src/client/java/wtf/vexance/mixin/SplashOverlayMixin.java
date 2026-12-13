package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.CustomSplash;

@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void vexance$customSplash(DrawContext context, int mouseX, int mouseY,
        float deltaTicks, CallbackInfo callbackInfo) {
        MinecraftClient client = MinecraftClient.getInstance();
        SplashOverlayAccessor accessor = (SplashOverlayAccessor) this;
        long completeTime = accessor.vexance$reloadCompleteTime();
        float fadePhase = completeTime > -1L
            ? (float) (Util.getMeasuringTimeMs() - completeTime) / 1000.0F
            : -1.0F;

        ResourceReload reload = accessor.vexance$reload();
        accessor.vexance$setProgress(MathHelper.clamp(
            accessor.vexance$progress() * 0.95F + reload.getProgress() * 0.05F, 0.0F, 1.0F));

        if (fadePhase >= 1.0F) {
            if (client.currentScreen != null) {
                client.currentScreen.renderWithTooltip(context, 0, 0, deltaTicks);
            } else {
                client.inGameHud.renderDeferredSubtitles();
            }
        }

        CustomSplash.draw(accessor.vexance$progress(), completeTime);

        if (fadePhase >= 2.0F) {
            client.setOverlay(null);
        }

        callbackInfo.cancel();
    }
}
