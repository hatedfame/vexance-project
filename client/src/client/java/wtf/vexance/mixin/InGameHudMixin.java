package wtf.vexance.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.bar.Bar;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.config.CrosshairConfig;
import wtf.vexance.config.HudConfig;
import wtf.vexance.config.RemovalsConfig;
import wtf.vexance.render.hud.Crosshair;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void vexance$crosshair(DrawContext context, RenderTickCounter tickCounter,
        CallbackInfo info) {
        if (CrosshairConfig.enabled || Crosshair.isVisible()) {
            info.cancel();
        }
    }

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$sidebar(DrawContext context, RenderTickCounter tickCounter,
        CallbackInfo info) {
        if (HudConfig.scoreboardEnabled && HudConfig.hudEnabled) {
            info.cancel();
        }
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
    private void vexance$vignette(DrawContext context, Entity entity, CallbackInfo info) {
        if (RemovalsConfig.enabled && RemovalsConfig.vignette) {
            info.cancel();
        }
    }


    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void vexance$hotbar(DrawContext context, RenderTickCounter tickCounter,
        CallbackInfo info) {
        if (HudConfig.hudEnabled && HudConfig.hotBarEnabled) {
            info.cancel();
        }
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true)
    private void vexance$statusBars(DrawContext context, CallbackInfo info) {
        if (HudConfig.hudEnabled && HudConfig.hotBarEnabled) {
            info.cancel();
        }
    }

    @Inject(method = "renderHeldItemTooltip", at = @At("HEAD"), cancellable = true)
    private void vexance$heldItemTooltip(DrawContext context, CallbackInfo info) {
        if (HudConfig.hudEnabled && HudConfig.hotBarEnabled) {
            info.cancel();
        }
    }

    @Redirect(method = "renderMainHud", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/hud/bar/Bar;renderBar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"))
    private void vexance$bar(Bar bar, DrawContext context, RenderTickCounter tickCounter) {
        if (!(HudConfig.hudEnabled && HudConfig.hotBarEnabled)) {
            bar.renderBar(context, tickCounter);
        }
    }

    @Redirect(method = "renderMainHud", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/hud/bar/Bar;renderAddons(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"))
    private void vexance$barAddons(Bar bar, DrawContext context, RenderTickCounter tickCounter) {
        if (!(HudConfig.hudEnabled && HudConfig.hotBarEnabled)) {
            bar.renderAddons(context, tickCounter);
        }
    }

    @Redirect(method = "renderMainHud", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/hud/bar/Bar;drawExperienceLevel(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;I)V"))
    private static void vexance$experienceLevel(DrawContext context, TextRenderer textRenderer,
        int level) {
        if (!(HudConfig.hudEnabled && HudConfig.hotBarEnabled)) {
            Bar.drawExperienceLevel(context, textRenderer, level);
        }
    }
}
