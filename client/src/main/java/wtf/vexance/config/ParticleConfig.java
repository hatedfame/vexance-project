package wtf.vexance.config;

import java.util.ArrayList;
import java.util.List;

public final class ParticleConfig {
    public static boolean enabled;
    public static List<String> types = new ArrayList<>(List.of("Снежинка"));
    public static float count = 80.0F;
    public static float speed = 1.0F;
    public static float lifetime = 6.0F;
    public static float size = 1.0F;
    public static float wind = 0.5F;

    private ParticleConfig() {
    }
}
