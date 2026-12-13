package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.OptimizationConfig;

@Mixin(Particle.class)
public abstract class ParticleMixin {
    private static final double physicsDistance = 16.0D;

    @Shadow
    @Final
    protected ClientWorld world;
    @Shadow
    protected boolean collidesWithWorld;
    @Shadow
    protected double x;
    @Shadow
    protected double y;
    @Shadow
    protected double z;

    @Unique
    private boolean vexance$physicsBefore;
    @Unique
    private long vexance$lightTick = Long.MIN_VALUE;
    @Unique
    private int vexance$cachedLight;

    @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    private void vexance$cachedBrightness(float tickProgress, CallbackInfoReturnable<Integer> cir) {
        if (!OptimizationConfig.simplifiesParticles() || world == null) {
            return;
        }

        if (vexance$lightTick == world.getTime()) {
            cir.setReturnValue(vexance$cachedLight);
        }
    }

    @Inject(method = "getBrightness", at = @At("RETURN"))
    private void vexance$storeBrightness(float tickProgress, CallbackInfoReturnable<Integer> cir) {
        if (world == null) {
            return;
        }

        vexance$cachedLight = cir.getReturnValue();
        vexance$lightTick = world.getTime();
    }

    @Inject(method = "move(DDD)V", at = @At("HEAD"))
    private void vexance$disableFarPhysics(double offsetX, double offsetY, double offsetZ,
        CallbackInfo ci) {
        vexance$physicsBefore = collidesWithWorld;

        if (collidesWithWorld && OptimizationConfig.simplifiesParticles()
            && vexance$farFromCamera()) {
            collidesWithWorld = false;
        }
    }

    @Inject(method = "move(DDD)V", at = @At("RETURN"))
    private void vexance$restorePhysics(double offsetX, double offsetY, double offsetZ,
        CallbackInfo ci) {
        collidesWithWorld = vexance$physicsBefore;
    }

    @Unique
    private boolean vexance$farFromCamera() {
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();

        if (camera == null) {
            return false;
        }

        Vec3d cameraPos = camera.getCameraPos();
        return OptimizationConfig.beyond(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z,
            physicsDistance);
    }
}
