package wtf.vexance.config;

import java.util.ArrayList;
import java.util.List;

public final class AttackRangeConfig {
    public static boolean enabled;

    public static List<String> targets = new ArrayList<>(List.of("Игроки", "Мобы", "Скелет"));

    public static boolean softenInAir = true;

    private AttackRangeConfig() {
    }
}
