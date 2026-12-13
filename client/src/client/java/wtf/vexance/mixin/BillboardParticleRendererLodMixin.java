package wtf.vexance.mixin;

import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.BillboardParticleRenderer;
import net.minecraft.client.particle.BillboardParticleSubmittable;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.config.OptimizationConfig;
import wtf.vexance.render.optimization.ParticleLod;

@Mixin(BillboardParticleRenderer.class)
public class BillboardParticleRendererLodMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/particle/BillboardParticle;render(Lnet/minecraft/client/particle/BillboardParticleSubmittable;Lnet/minecraft/client/render/Camera;F)V"))
    private void vexance$skipThinnedParticle(BillboardParticle particle,
        BillboardParticleSubmittable submittable, Camera camera, float tickProgress) {
        if (OptimizationConfig.simplifiesParticles()) {
            ParticleAccessor accessor = (ParticleAccessor) particle;

            if (!ParticleLod.keep(particle, accessor.vexance$x(), accessor.vexance$y(),
                accessor.vexance$z(), camera.getCameraPos())) {
                return;
            }
        }

        particle.render(submittable, camera, tickProgress);
    }
}
