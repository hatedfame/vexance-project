package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Flight extends Module {
    public static final Flight instance = new Flight();

    private static final String modeVanilla = "Ваниль";
    private static final String modeNoGravity = "Без гравитации";
    private static final String modeGlide = "Глайд";
    private static final float degToRad = (float) (Math.PI / 180.0D);

    private boolean configured;
    private boolean savedFlying;
    private boolean savedNoGravity;

    public Flight() {
        super(1, "Flight", "Управляемый полёт в трёх режимах", 0xE275, false,
            Setting.choice("Режим", modeVanilla, modeVanilla, modeNoGravity, modeGlide),
            Setting.slider("Скорость", 0.1F, 3.0F, 0.1F, 1.2F, "б/с"),
            Setting.slider("Скорость по Y", 0.1F, 2.0F, 0.1F, 0.5F, "б/с"),
            Setting.check("Обнулять падение", true));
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
                player.getAbilities().flying = savedFlying;
                player.setNoGravity(savedNoGravity);
                configured = false;
            }

            return;
        }

        if (!configured) {
            savedFlying = player.getAbilities().flying;
            savedNoGravity = false;
            configured = true;
        }

        float speed = settings.get(1).number;
        float verticalSpeed = settings.get(2).number;
        String mode = settings.get(0).selected.get(0);

        if (settings.get(3).checked) {
            player.fallDistance = 0.0F;
        }

        if (modeVanilla.equals(mode)) {
            player.getAbilities().flying = true;
            move(player, speed * 0.55F, verticalSpeed);
        } else if (modeNoGravity.equals(mode)) {
            player.setNoGravity(true);
            move(player, speed * 0.35F, verticalSpeed);
        } else {
            float vertical = verticalInput(client) * verticalSpeed;
            double velocityY = Math.abs(player.getVelocity().y) < verticalSpeed
                ? vertical : player.getVelocity().y;
            move(player, speed, velocityY);
        }
    }

    private static float verticalInput(MinecraftClient client) {
        return (client.options.jumpKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.sneakKey.isPressed() ? 1.0F : 0.0F);
    }

    private static void move(ClientPlayerEntity player, double speed, double verticalVelocity) {
        MinecraftClient client = MinecraftClient.getInstance();
        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        float yaw = player.getYaw() * degToRad;
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * sideways) * speed / length;
        double dz = (Math.cos(yaw) * forward + Math.sin(yaw) * sideways) * speed / length;
        player.setVelocity(dx, verticalVelocity, dz);
    }
}
