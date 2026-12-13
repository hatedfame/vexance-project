package wtf.vexance.modules.impl.hud;

import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;

public final class HotBar extends Module {
    public HotBar() {
        super(2, "HotBar", "Кастомный хотбар: здоровье, еда и предметы", 0xE329,
            HudConfig.hotBarEnabled);
    }

    @Override
    protected void sync() {
        HudConfig.hotBarEnabled = enabled;
    }
}
