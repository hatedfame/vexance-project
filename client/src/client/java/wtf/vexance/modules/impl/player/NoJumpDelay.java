package wtf.vexance.modules.impl.player;

import wtf.vexance.modules.Module;

public final class NoJumpDelay extends Module {
    public static final NoJumpDelay instance = new NoJumpDelay();

    public NoJumpDelay() {
        super(3, "NoJumpDelay", "Убирает задержку между прыжками", 0xE313, false);
    }
}
