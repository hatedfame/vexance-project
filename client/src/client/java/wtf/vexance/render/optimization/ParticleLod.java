package wtf.vexance.render.optimization;

import net.minecraft.client.particle.Particle;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.config.OptimizationConfig;

public final class ParticleLod {
    private static final double fullDetailDistance = 16.0D;
    private static final double halfDetailDistance = 32.0D;
    private static final int thinningShift = 4;

    private ParticleLod() {
    }

    public static boolean keep(Particle particle, double x, double y, double z, Vec3d camera) {
        if (!OptimizationConfig.simplifiesParticles()) {
            return true;
        }

        double distanceSquared = squaredDistance(x, y, z, camera);

        if (distanceSquared < fullDetailDistance * fullDetailDistance) {
            return true;
        }

        int hash = System.identityHashCode(particle) >>> thinningShift;

        if (distanceSquared < halfDetailDistance * halfDetailDistance) {
            return (hash & 1) == 0;
        }

        return (hash & 3) == 0;
    }

    private static double squaredDistance(double x, double y, double z, Vec3d camera) {
        double offsetX = x - camera.x;
        double offsetY = y - camera.y;
        double offsetZ = z - camera.z;
        return offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ;
    }
}
