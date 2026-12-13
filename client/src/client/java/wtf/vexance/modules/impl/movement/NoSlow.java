package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class NoSlow extends Module {
    public static final NoSlow instance = new NoSlow();

    private static final float degToRad = (float) (Math.PI / 180.0D);

    public NoSlow() {
        super(1, "NoSlow", "Убирает замедление при краде и использовании", 0xE275, false,
            Setting.slider("Скорость", 3.0F, 10.0F, 0.5F, 5.5F, "б/с"),
            Setting.check("В воде", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !moving(client)
            || !slowed(player)) {
            return;
        }

        if (player.isTouchingWater() && !settings.get(1).checked) {
            return;
        }

        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        float yaw = player.getYaw() * degToRad;
        double speed = settings.get(0).number / 20.0D / length;
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * sideways) * speed;
        double dz = (-Math.cos(yaw) * forward - Math.sin(yaw) * sideways) * speed;
        player.setVelocity(dx, player.getVelocity().y, dz);
    }

    private static boolean slowed(ClientPlayerEntity player) {
        return player.isSneaking() || player.isUsingItem();
    }

    private static boolean moving(MinecraftClient client) {
        return client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
            || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
    }
}
