package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.world.Freecam;
import wtf.vexance.render.WorldProjection;
import wtf.vexance.ui.Modules;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "updateCrosshairTarget", at = @At("HEAD"), cancellable = true)
    private void vexance$freecamCrosshair(float tickProgress, CallbackInfo callbackInfo) {
        if (Freecam.updateCrosshairTarget(MinecraftClient.getInstance(), tickProgress)) {
            callbackInfo.cancel();
        }
    }

    @Redirect(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;getBasicProjectionMatrix(F)Lorg/joml/Matrix4f;"))
    private Matrix4f vexance$captureProjection(GameRenderer instance, float fov) {
        Matrix4f projection = instance.getBasicProjectionMatrix(fov);
        WorldProjection.update(projection);
        return projection;
    }

    @Inject(method = "renderWorld", at = @At("TAIL"))
    private void vexance$drawHandFx(RenderTickCounter tickCounter, CallbackInfo callbackInfo) {
        Modules.drawHandFx();
    }
}
