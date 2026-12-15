package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.Modules;

public final class Velocity extends Module {
    private static final double fullPercent = 100.0D;

    public Velocity() {
        super(0, "Velocity", "Убирает отталкивание от игроков", 0xE595, false,
            Setting.check("Отключить", true),
            Setting.slider("Горизонталь", 0.0F, 100.0F, 5.0F, 100.0F, "%"),
            Setting.slider("Вертикаль", 0.0F, 100.0F, 5.0F, 100.0F, "%"),
            Setting.slider("Шанс", 0.0F, 100.0F, 5.0F, 100.0F, "%"));

        settings.get(1).visibleWhen(() -> !settings.get(0).checked);
        settings.get(2).visibleWhen(() -> !settings.get(0).checked);
    }

    private static Velocity current() {
        return Modules.velocity instanceof Velocity module ? module : null;
    }

    private boolean interceptsKnockback(MinecraftClient client) {
        return enabled && client.player != null && client.world != null;
    }

    private boolean chancePassed() {
        return Math.random() * fullPercent < settings.get(3).number;
    }

    private double horizontalScale() {
        if (settings.get(0).checked) {
            return 0.0D;
        }
        return settings.get(1).number / fullPercent;
    }

    private double verticalScale() {
        if (settings.get(0).checked) {
            return 0.0D;
        }
        return settings.get(2).number / fullPercent;
    }

    public static void onVelocityPacket(EntityVelocityUpdateS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        Velocity module = current();

        if (module == null || !module.interceptsKnockback(client)
            || packet.getEntityId() != client.player.getId() || !module.chancePassed()) {
            return;
        }

        double horizontal = module.horizontalScale();
        double vertical = module.verticalScale();
        Vec3d velocity = packet.getVelocity();
        client.player.setVelocityClient(new Vec3d(
            velocity.x * horizontal, velocity.y * vertical, velocity.z * horizontal));
    }

    public static void onExplosionKnockback(ExplosionS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        Velocity module = current();

        if (module == null || !module.interceptsKnockback(client) || !module.chancePassed()) {
            return;
        }

        Vec3d knockback = packet.playerKnockback().orElse(null);
        if (knockback == null) {
            return;
        }

        double horizontal = module.horizontalScale() - 1.0D;
        double vertical = module.verticalScale() - 1.0D;
        client.player.addVelocityInternal(new Vec3d(
            knockback.x * horizontal, knockback.y * vertical, knockback.z * horizontal));
    }
}
