package wtf.vexance.modules.impl.player;

import wtf.vexance.config.PlayerConfig;
import wtf.vexance.modules.Module;

public final class Fullbright extends Module {
    public Fullbright() {
        super(3, "Fullbright", "Всегда максимальная яркость мира", 0xE2B1,
            PlayerConfig.fullbrightEnabled);
    }

    @Override
    protected void sync() {
        PlayerConfig.fullbrightEnabled = enabled;
    }
}
