package wtf.vexance.modules.impl.render;

import wtf.vexance.config.CrosshairConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Crosshair extends Module {
    public Crosshair() {
        super(5, "Crosshair", "Кастомный прицел вместо ванильного", 0xE211, false,
            Setting.choice("Вид", "Кругляш", "Кругляш", "Орбиз", "Классический"),
            Setting.slider("Радиус", 3.0F, 6.0F, 0.1F, 3.0F, null),
            Setting.slider("Толщина", 1.0F, 4.0F, 0.1F, 2.0F, null),
            Setting.slider("Сброс", 0.1F, 1.0F, 0.05F, 0.5F, null),
            Setting.check("Статический", true));

        settings.get(1).visibleWhen(() -> settings.get(0).selected.contains("Кругляш"));
        settings.get(2).visibleWhen(() -> settings.get(0).selected.contains("Кругляш"));
        settings.get(3).visibleWhen(() -> settings.get(0).selected.contains("Кругляш"));
    }

    @Override
    protected void sync() {
        CrosshairConfig.enabled = enabled;
        CrosshairConfig.mode = index(settings.get(0));
        CrosshairConfig.radius = settings.get(1).number;
        CrosshairConfig.thickness = settings.get(2).number;
        CrosshairConfig.depletion = settings.get(3).number;
        CrosshairConfig.staticCrosshair = settings.get(4).checked;
    }

    private static int index(Setting setting) {
        if (setting.selected.isEmpty()) {
            return 0;
        }

        for (int i = 0; i < setting.options.length; i++) {
            if (setting.options[i].equals(setting.selected.get(0))) {
                return i;
            }
        }

        return 0;
    }
}
