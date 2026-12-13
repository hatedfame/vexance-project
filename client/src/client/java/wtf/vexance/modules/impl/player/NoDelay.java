package wtf.vexance.modules.impl.player;

import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class NoDelay extends Module {
    public static final NoDelay instance = new NoDelay();

    private static final int attack = 0;
    private static final int blocks = 1;
    private static final int items = 2;
    private static final int pickup = 3;

    public NoDelay() {
        super(3, "NoDelay", "Убирает задержки действий", 0xE313, false,
            Setting.check("Атака", true),
            Setting.check("Ставка блоков", true),
            Setting.check("Использование предметов", true),
            Setting.check("Подбор предметов", true));
    }

    public static boolean attack() {
        return instance.enabled && instance.settings.get(attack).checked;
    }

    public static boolean blocks() {
        return instance.enabled && instance.settings.get(blocks).checked;
    }

    public static boolean items() {
        return instance.enabled && instance.settings.get(items).checked;
    }

    public static boolean pickup() {
        return instance.enabled && instance.settings.get(pickup).checked;
    }
}
