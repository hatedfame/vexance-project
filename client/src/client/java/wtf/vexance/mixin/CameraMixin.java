package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.world.CameraClip;
import wtf.vexance.modules.impl.world.Freecam;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void moveBy(float x, float y, float z);

    @Inject(method = "update", at = @At("TAIL"))
    private void vexance$freecam(World world, Entity focusedEntity, boolean thirdPerson,
        boolean inverseView, float tickProgress, CallbackInfo info) {
        if (!Freecam.active()) {
            return;
        }

        Freecam.CameraView view = Freecam.cameraView(tickProgress);
        setPos(view.position().x, view.position().y, view.position().z);
        setRotation(view.yaw(), view.pitch());
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void vexance$cameraClip(World world, Entity focusedEntity, boolean thirdPerson,
        boolean inverseView, float tickProgress, CallbackInfo info) {
        if (!thirdPerson || inverseView || Freecam.active()
            || !CameraClip.instance.enabled
            || focusedEntity != MinecraftClient.getInstance().player) {
            return;
        }

        Camera camera = (Camera) (Object) this;
        float extra = CameraClip.extraDistance(focusedEntity, camera.getCameraPos(),
            tickProgress);

        if (Math.abs(extra) < 0.01F) {
            return;
        }

        moveBy(-extra, 0.0F, 0.0F);
    }
}
