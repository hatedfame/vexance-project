package wtf.vexance.config;

import java.util.ArrayList;
import java.util.List;

public final class KillEffectConfig {
    public static boolean enabled;

    public static List<String> targets = new ArrayList<>(List.of("Игроки", "Мобы", "Мирные"));

    public static String mode = "Шахед";

    private KillEffectConfig() {
    }
}
