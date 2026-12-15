package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.ui.Modules;

public final class ElytraFly extends Module {
    private static final String rageMode = "Rage";
    private static final String freeMode = "Свободный";
    private static final double ticksPerSecond = 20.0D;
    private static final double gravity = 0.08D;
    private static final double glideDrag = 0.98D;

    public ElytraFly() {
        super(1, "ElytraFly", "Управляемый полёт на элитрах", 0xE277, false,
            Setting.choice("Режим", rageMode, rageMode, "Легит"),
            Setting.choice("Полёт", freeMode, freeMode, "Глайд"),
            Setting.slider("Скорость", 2.0F, 40.0F, 0.5F, 12.0F, "б/с"),
            Setting.slider("Вертикальная скорость", 1.0F, 20.0F, 0.5F, 6.0F, "б/с"),
            Setting.slider("Скорость буста", 5.0F, 30.0F, 0.5F, 14.0F, "б/с"),
            Setting.check("Автозапуск", true));

        settings.get(1).visibleWhen(() -> settings.get(0).selected.contains(rageMode));
        settings.get(2).visibleWhen(() -> settings.get(0).selected.contains(rageMode));
        settings.get(3).visibleWhen(() -> settings.get(0).selected.contains(rageMode));
        settings.get(4).visibleWhen(() -> !settings.get(0).selected.contains(rageMode));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled || client.player == null || client.world == null) {
            return;
        }

        ClientPlayerEntity player = client.player;

        if (!player.isGliding()) {
            tryStartGliding(client, player);
            return;
        }

        if (rageMode.equals(settings.get(0).selected.get(0))) {
            if (freeMode.equals(settings.get(1).selected.get(0))) {
                tickFree(client, player);
            } else {
                tickGlide(client, player);
            }
        } else {
            tickLegit(player);
        }
    }

    private void tryStartGliding(MinecraftClient client, ClientPlayerEntity player) {
        if (!settings.get(5).checked || player.isOnGround() || !player.checkGliding()) {
            return;
        }

        client.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(player,
            ClientCommandC2SPacket.Mode.START_FALL_FLYING));
    }

    private void tickFree(MinecraftClient client, ClientPlayerEntity player) {
        double speed = settings.get(2).number / ticksPerSecond;
        double vertical = settings.get(3).number / ticksPerSecond;

        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        forward /= length;
        sideways /= length;

        float yawRad = (float) Math.toRadians(correctedYaw(player));
        double moveX = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * sideways) * speed;
        double moveZ = (Math.cos(yawRad) * forward + Math.sin(yawRad) * sideways) * speed;
        double moveY = hoverPull(player);

        if (client.options.jumpKey.isPressed()) {
            moveY += vertical;
        } else if (client.options.sneakKey.isPressed()) {
            moveY -= vertical;
        }

        player.setVelocity(moveX, moveY, moveZ);
    }

    private void tickGlide(MinecraftClient client, ClientPlayerEntity player) {
        double speed = settings.get(2).number / ticksPerSecond;
        double vertical = settings.get(3).number / ticksPerSecond;
        Vec3d velocity = player.getVelocity();
        double horizontal = Math.hypot(velocity.x, velocity.z);
        double moveX = velocity.x;
        double moveZ = velocity.z;

        if (movingInput(client) && horizontal < speed) {
            double dirX;
            double dirZ;

            if (horizontal > 1.0E-4D) {
                dirX = velocity.x / horizontal;
                dirZ = velocity.z / horizontal;
            } else {
                float yawRad = (float) Math.toRadians(correctedYaw(player));
                dirX = -Math.sin(yawRad);
                dirZ = Math.cos(yawRad);
            }

            moveX = dirX * speed;
            moveZ = dirZ * speed;
        }

        double moveY = velocity.y;

        if (client.options.jumpKey.isPressed()) {
            moveY = vertical + hoverPull(player);
        } else if (client.options.sneakKey.isPressed()) {
            moveY = -vertical + hoverPull(player);
        }

        player.setVelocity(moveX, moveY, moveZ);
    }

    private void tickLegit(ClientPlayerEntity player) {
        double target = settings.get(4).number / ticksPerSecond;
        Vec3d velocity = player.getVelocity();
        double horizontal = Math.hypot(velocity.x, velocity.z);

        if (horizontal >= target) {
            return;
        }

        double dirX;
        double dirZ;

        if (horizontal > 0.05D) {
            dirX = velocity.x / horizontal;
            dirZ = velocity.z / horizontal;
        } else {
            float yawRad = (float) Math.toRadians(correctedYaw(player));
            dirX = -Math.sin(yawRad);
            dirZ = Math.cos(yawRad);
        }

        double speed = horizontal + (target - horizontal) * 0.05D;
        player.setVelocity(dirX * speed, velocity.y, dirZ * speed);
    }

    private static double hoverPull(ClientPlayerEntity player) {
        double pitchRad = Math.toRadians(player.getPitch());
        double cos = Math.cos(pitchRad);
        double sink = gravity * (-1.0D + cos * cos * 0.75D);
        return -sink / glideDrag;
    }

    private static boolean movingInput(MinecraftClient client) {
        return client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
            || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
    }

    private static float correctedYaw(ClientPlayerEntity player) {
        RotationManager manager = RotationManager.get();
        Aura aura = Modules.aura instanceof Aura module ? module : null;
        if (manager.isControlling() && (aura == null || !aura.correctsMovement())) {
            return manager.getYaw();
        }
        return player.getYaw();
    }
}
