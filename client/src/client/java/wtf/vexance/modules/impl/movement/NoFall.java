package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.BlockPos;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class NoFall extends Module {
    public static final NoFall instance = new NoFall();

    private static final int groundSearchDistance = 5;

    public NoFall() {
        super(1, "NoFall", "Убирает урон от падения", 0xE275, false,
            Setting.slider("Высота срабатывания", 2.0F, 20.0F, 1.0F, 4.0F, "блоков"),
            Setting.check("Только у земли", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null
            || client.getNetworkHandler() == null || player.isOnGround()
            || player.fallDistance < settings.get(0).number
            || player.getVelocity().y >= 0.0D) {
            return;
        }

        if (settings.get(1).checked && !groundClose(client, player)) {
            return;
        }

        client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
        player.setOnGround(true);
        player.fallDistance = 0.0F;
    }

    private static boolean groundClose(MinecraftClient client, ClientPlayerEntity player) {
        BlockPos position = player.getBlockPos();

        for (int distance = 1; distance <= groundSearchDistance; distance++) {
            if (!client.world.getBlockState(position.down(distance)).isAir()) {
                return true;
            }
        }

        return false;
    }
}
