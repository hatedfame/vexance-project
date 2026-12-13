package wtf.vexance.modules.impl.player;

import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.PlayerConfig;
import wtf.vexance.modules.Module;

public final class Sprint extends Module {
    public Sprint() {
        super(1, "Sprint", "Спринт включается сам при движении", 0xE2EA,
            PlayerConfig.sprintEnabled);
    }

    @Override
    protected void sync() {
        PlayerConfig.sprintEnabled = enabled;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (PlayerConfig.sprintEnabled && client.player != null) {
            boolean moving = client.player.input.hasForwardMovement()
                && !client.player.isSneaking();

            client.player.setSprinting(moving);
        }
    }
}
