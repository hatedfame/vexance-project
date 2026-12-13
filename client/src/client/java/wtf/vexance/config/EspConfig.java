package wtf.vexance.config;

import java.util.ArrayList;
import java.util.List;

public final class EspConfig {
    public static final String targetPlayers = "Игроки";
    public static final String targetAnimals = "Животные";
    public static final String targetMobs = "Мобы";
    public static final String[] targetNames = {targetPlayers, targetAnimals, targetMobs};

    public static boolean enabled;

    public static List<String> targets = new ArrayList<>(
        List.of(targetPlayers, targetAnimals, targetMobs));

    public static boolean hpBar = true;

    public static float thickness = 1.2F;
    public static float distance = 64.0F;

    public static boolean healthColor = true;
    public static int color = 0xFF57A6FF;

    public static boolean armor = true;
    public static boolean durability = true;
    public static boolean handItem = true;
    public static boolean enchants = true;
    public static boolean effects = true;
    public static boolean distanceText;

    public static String boxStyle = "Классический";
    public static float boxRadius = 4.0F;
    public static boolean fill;
    public static int fillColor = 0xFF57A6FF;
    public static float fillOpacity = 0.12F;
    public static boolean ping;
    public static boolean hpText = true;
    public static boolean tagBackground = true;
    public static float tagOffsetX;
    public static float tagOffsetY;
    public static float hpOffsetX;
    public static float hpOffsetY;
    public static float gearOffsetX;
    public static float gearOffsetY;
    public static float effectsOffsetX;
    public static float effectsOffsetY;
    public static float distanceOffsetX;
    public static float distanceOffsetY;

    public static boolean skeleton;

    public static int[] tagOrder = {0, 1, 2};

    public static boolean wantsPlayers() {
        return targets.contains(targetPlayers);
    }

    public static boolean wantsAnimals() {
        return targets.contains(targetAnimals);
    }

    public static boolean wantsMobs() {
        return targets.contains(targetMobs);
    }

    public static void toggleTarget(String target) {
        if (!targets.remove(target)) {
            targets.add(target);
        }
    }

    private EspConfig() {
    }
}
