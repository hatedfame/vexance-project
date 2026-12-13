package wtf.vexance.modules.impl.world;

import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class NoWeather extends Module {
    public static final NoWeather instance = new NoWeather();

    public NoWeather() {
        super(4, "NoWeather", "Скрывает дождь и грозу на клиенте", 0xE31F, false,
            Setting.check("Дождь", true),
            Setting.check("Гроза", true));
    }

    public static boolean rain() {
        return instance.enabled && instance.settings.get(0).checked;
    }

    public static boolean thunder() {
        return instance.enabled && instance.settings.get(1).checked;
    }
}
