package wtf.vexance.config;

public final class AtmosphereConfig {
    public static boolean enabled;
    public static String precipitation = "Нет";
    public static float density = 1.0F;
    public static boolean snowmen;
    public static float snowmanAmount = 4.0F;
    public static boolean reflections;
    public static float reflectionStrength = 0.8F;
    public static boolean neon;
    public static float neonStrength = 0.5F;
    public static int neonColor = 0xFF4EA6FF;

    public static boolean customPrecipitation() {
        return enabled && !"Нет".equals(precipitation);
    }

    private AtmosphereConfig() {
    }
}
