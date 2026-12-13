package wtf.vexance.config;

public final class OptimizationConfig {
    public static boolean enabled;
    public static float entityDetailDistance = 40.0F;
    public static float blockEntityDistance = 48.0F;
    public static boolean simplifyParticles = true;
    public static int backgroundFps = 15;

    private OptimizationConfig() {
    }

    public static boolean simplifiesParticles() {
        return enabled && simplifyParticles;
    }

    public static double entityDetailSquared() {
        return entityDetailDistance * entityDetailDistance;
    }

    public static boolean beyond(double offsetX, double offsetY, double offsetZ, double limit) {
        return offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > limit * limit;
    }
}
