package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class AutoJump extends Module {
    public static final AutoJump instance = new AutoJump();

    public AutoJump() {
        super(1, "AutoJump", "Прыгает автоматически при движении", 0xE275, false,
            Setting.check("Только вперёд", true),
            Setting.check("В воде", false));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !player.isOnGround()
            || client.options.jumpKey.isPressed() || !moving(client)) {
            return;
        }

        if (settings.get(0).checked && !client.options.forwardKey.isPressed()) {
            return;
        }

        if (player.isTouchingWater() && !settings.get(1).checked) {
            return;
        }

        player.jump();
    }

    private static boolean moving(MinecraftClient client) {
        return client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
            || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
    }
}
