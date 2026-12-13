package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Spider extends Module {
    public static final Spider instance = new Spider();

    public Spider() {
        super(1, "Spider", "Ползает по стенам", 0xE275, false,
            Setting.slider("Скорость подъёма", 0.1F, 1.0F, 0.05F, 0.35F, "б/т"),
            Setting.check("Только при прыжке", false));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !player.horizontalCollision) {
            return;
        }

        if (settings.get(1).checked && !client.options.jumpKey.isPressed()) {
            return;
        }

        if (player.isOnGround() && player.getVelocity().y <= 0.0D) {
            return;
        }

        player.setVelocity(player.getVelocity().x, settings.get(0).number,
            player.getVelocity().z);
        player.fallDistance = 0.0F;
    }
}
