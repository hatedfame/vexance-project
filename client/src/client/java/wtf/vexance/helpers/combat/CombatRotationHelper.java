package wtf.vexance.helpers.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.Rotation;
import wtf.vexance.combat.rotation.RotationManager;

public final class CombatRotationHelper {
    private CombatRotationHelper() {
    }

    public static Rotation current(boolean silent) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (silent) {
            return new Rotation(RotationManager.get().getYaw(), RotationManager.get().getPitch());
        }

        if (client.player == null) {
            return new Rotation(0.0F, 0.0F);
        }

        return new Rotation(client.player.getYaw(), client.player.getPitch());
    }

    public static Rotation target(LivingEntity entity) {
        return target(entity, 0.5F, 0.0F);
    }

    public static Rotation target(LivingEntity entity, float heightFraction, float randomSpread) {
        return RotationHelper.to(aimPoint(entity, heightFraction, randomSpread));
    }

    public static Vec3d aimPoint(LivingEntity entity, float heightFraction, float randomSpread) {
        Box box = entity.getBoundingBox();
        double height = box.maxY - box.minY;
        double baseY = box.minY + height * MathHelper.clamp(heightFraction, 0.0F, 1.0F);
        double x = (box.minX + box.maxX) * 0.5D;
        double z = (box.minZ + box.maxZ) * 0.5D;
        double y = MathHelper.clamp(baseY, box.minY + 0.1D, box.maxY - 0.1D);

        if (randomSpread > 0.0F) {
            double width = Math.max(0.0D, Math.min(box.maxX - box.minX, box.maxZ - box.minZ) * 0.5D - 0.05D);
            double vertical = Math.max(0.0D, height * 0.5D - 0.05D);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            x += random.nextDouble(-width, width) * randomSpread;
            z += random.nextDouble(-width, width) * randomSpread;
            y = MathHelper.clamp(y + random.nextDouble(-vertical, vertical) * randomSpread,
                box.minY + 0.1D, box.maxY - 0.1D);
        }

        return new Vec3d(x, y, z);
    }

    public static Rotation step(Rotation current, Rotation target, float yawSpeed, float pitchSpeed) {
        float yawDelta = RotationHelper.shortestDelta(current.getYaw(), target.getYaw());
        float pitchDelta = target.getPitch() - current.getPitch();
        float yaw = current.getYaw() + RotationHelper.limitStep(yawDelta, yawSpeed);
        float pitch = current.getPitch() + RotationHelper.limitStep(pitchDelta, pitchSpeed);
        yaw = RotationHelper.applyGcd(yaw, current.getYaw());
        pitch = RotationHelper.applyGcd(pitch, current.getPitch());
        return new Rotation(RotationHelper.normalizeYaw(yaw), RotationHelper.clampPitch(pitch));
    }

    public static Rotation smoothStep(Rotation current, Rotation target, float smoothness) {
        float factor = MathHelper.clamp(1.0F - smoothness, 0.01F, 1.0F);
        float yawDelta = RotationHelper.shortestDelta(current.getYaw(), target.getYaw());
        float pitchDelta = target.getPitch() - current.getPitch();
        float yaw = current.getYaw() + yawDelta * factor;
        float pitch = current.getPitch() + pitchDelta * factor;
        yaw = RotationHelper.applyGcd(yaw, current.getYaw());
        pitch = RotationHelper.applyGcd(pitch, current.getPitch());
        return new Rotation(RotationHelper.normalizeYaw(yaw), RotationHelper.clampPitch(pitch));
    }

    public static void apply(Rotation rotation, boolean silent) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (silent) {
            RotationManager.get().set(rotation.getYaw(), rotation.getPitch());
            return;
        }

        if (client.player == null) {
            return;
        }

        client.player.setYaw(rotation.getYaw());
        client.player.lastYaw = rotation.getYaw();
        client.player.setPitch(rotation.getPitch());
        client.player.lastPitch = rotation.getPitch();
    }
}
