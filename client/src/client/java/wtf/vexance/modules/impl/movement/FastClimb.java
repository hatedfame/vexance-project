package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class FastClimb extends Module {
    public static final FastClimb instance = new FastClimb();

    public FastClimb() {
        super(1, "FastClimb", "Быстро поднимается по лестницам и лозе", 0xE275, false,
            Setting.slider("Скорость вверх", 0.1F, 1.0F, 0.05F, 0.4F, "б/т"),
            Setting.slider("Скорость вниз", 0.1F, 1.0F, 0.05F, 0.3F, "б/т"));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !player.isClimbing()) {
            return;
        }

        if (client.options.jumpKey.isPressed()) {
            player.setVelocity(player.getVelocity().x, settings.get(0).number,
                player.getVelocity().z);
        } else if (client.options.sneakKey.isPressed()) {
            player.setVelocity(player.getVelocity().x, -settings.get(1).number,
                player.getVelocity().z);
        }
    }
}
