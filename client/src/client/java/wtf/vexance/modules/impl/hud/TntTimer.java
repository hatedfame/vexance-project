package wtf.vexance.modules.impl.hud;

import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;

public final class TntTimer extends Module {
    public TntTimer() {
        super(2, "TntTimer", "Таймер до взрыва ТНТ и снарядов", 0xE2BF,
            HudConfig.tntTimerEnabled);
    }

    @Override
    protected void sync() {
        HudConfig.tntTimerEnabled = enabled;
    }
}
