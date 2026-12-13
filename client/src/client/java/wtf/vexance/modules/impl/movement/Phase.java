package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Phase extends Module {
    public static final Phase instance = new Phase();

    private boolean configured;
    private boolean savedNoClip;

    public Phase() {
        super(1, "Phase", "Прохождение сквозь блоки", 0xE275, false,
            Setting.check("Обнулять падение", true),
            Setting.slider("Скорость", 0.1F, 2.0F, 0.1F, 0.6F, "б/с"));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (player == null || client.world == null) {
            return;
        }

        if (!enabled) {
            if (configured) {
                player.noClip = savedNoClip;
                configured = false;
            }

            return;
        }

        if (!configured) {
            savedNoClip = player.noClip;
            configured = true;
        }

        player.noClip = true;

        if (settings.get(0).checked) {
            player.fallDistance = 0.0F;
        }

        float speed = settings.get(1).number;

        if (client.options.jumpKey.isPressed()) {
            player.setVelocity(player.getVelocity().x, speed, player.getVelocity().z);
        } else if (client.options.sneakKey.isPressed()) {
            player.setVelocity(player.getVelocity().x, -speed, player.getVelocity().z);
        }
    }
}
