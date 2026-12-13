package wtf.vexance.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.AtmosphereConfig;
import wtf.vexance.config.OptimizationConfig;
import wtf.vexance.config.RemovalsConfig;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)"
        + "Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void vexance$remove(ParticleEffect effect, double x, double y, double z,
        double velocityX, double velocityY, double velocityZ,
        CallbackInfoReturnable<Particle> info) {
        if (vexance$drop(effect)) {
            info.setReturnValue(null);
        }
    }

    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$removeInstance(Particle particle, CallbackInfo info) {
        if (RemovalsConfig.enabled && RemovalsConfig.particles && !RemovalsConfig.bypass) {
            info.cancel();
        }
    }

    @Inject(method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;I)V",
        at = @At("HEAD"), cancellable = true)
    private void vexance$removeEmitter(Entity entity, ParticleEffect effect, int count,
        CallbackInfo info) {
        if (vexance$drop(effect)) {
            info.cancel();
        }
    }

    private static boolean vexance$drop(ParticleEffect effect) {
        if (RemovalsConfig.enabled && RemovalsConfig.particles && !RemovalsConfig.bypass) {
            return true;
        }

        return OptimizationConfig.simplifiesParticles()
            && (effect == ParticleTypes.RAIN || effect == ParticleTypes.SNOWFLAKE);
    }
}
