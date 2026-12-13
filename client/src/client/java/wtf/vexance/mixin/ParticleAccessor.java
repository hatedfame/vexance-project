package wtf.vexance.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticleAccessor {
    @Accessor("x")
    double vexance$x();

    @Accessor("y")
    double vexance$y();

    @Accessor("z")
    double vexance$z();
}
