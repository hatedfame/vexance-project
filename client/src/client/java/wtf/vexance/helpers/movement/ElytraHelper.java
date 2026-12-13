package wtf.vexance.helpers.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.helpers.inventory.InventoryHelper;

public final class ElytraHelper {
    private static final double gravity = 0.08D;
    private static final double glideDrag = 0.98D;
    private static final double speedEpsilon = 1.0E-4D;
    private static final double boostGain = 0.35D;

    private ElytraHelper() {
    }

    public static boolean isGliding(ClientPlayerEntity player) {
        return player != null && player.isGliding();
    }

    public static boolean hasElytra(ClientPlayerEntity player) {
        return player != null && LivingEntity.canGlideWith(
            player.getEquippedStack(EquipmentSlot.CHEST), EquipmentSlot.CHEST);
    }

    public static boolean hasFirework(ClientPlayerEntity player) {
        return player != null
            && InventoryHelper.count(player.getInventory(), Items.FIREWORK_ROCKET) > 0;
    }

    public static boolean canStart(ClientPlayerEntity player) {
        return player != null && !player.isOnGround() && player.checkGliding();
    }

    public static boolean startGliding(MinecraftClient client, ClientPlayerEntity player) {
        if (!canStart(player) || client.getNetworkHandler() == null) {
            return false;
        }

        client.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(player,
            ClientCommandC2SPacket.Mode.START_FALL_FLYING));
        return true;
    }

    public static double hoverPull(ClientPlayerEntity player) {
        double pitchRadians = Math.toRadians(player.getPitch());
        double cosine = Math.cos(pitchRadians);
        double sink = gravity * (-1.0D + cosine * cosine * 0.75D);
        return -sink / glideDrag;
    }

    public static double horizontalSpeed(ClientPlayerEntity player) {
        return SpeedHelper.horizontalSpeed(player);
    }

    public static double distanceTo(ClientPlayerEntity player, Vec3d target) {
        return player.getEntityPos().distanceTo(target);
    }

    public static float horizontalHeading(ClientPlayerEntity player) {
        Vec3d velocity = player.getVelocity();
        double horizontal = Math.hypot(velocity.x, velocity.z);

        if (horizontal < speedEpsilon) {
            return player.getYaw();
        }

        return (float) (Math.toDegrees(Math.atan2(velocity.z, velocity.x)) - 90.0D);
    }

    public static void steerHorizontal(ClientPlayerEntity player, float targetYaw,
        float maxStep) {
        Vec3d velocity = player.getVelocity();
        double speed = Math.hypot(velocity.x, velocity.z);

        if (speed < speedEpsilon) {
            return;
        }

        float heading = horizontalHeading(player);
        float step = MathHelper.clamp(MathHelper.wrapDegrees(targetYaw - heading),
            -Math.abs(maxStep), Math.abs(maxStep));
        double yawRadians = Math.toRadians(heading + step);
        player.setVelocity(-Math.sin(yawRadians) * speed, velocity.y,
            Math.cos(yawRadians) * speed);
    }

    public static boolean boost(ClientPlayerEntity player, double maxBlocksPerTick) {
        Vec3d velocity = player.getVelocity();
        double horizontal = Math.hypot(velocity.x, velocity.z);

        if (horizontal >= maxBlocksPerTick) {
            return false;
        }

        double directionX;
        double directionZ;

        if (horizontal > speedEpsilon) {
            directionX = velocity.x / horizontal;
            directionZ = velocity.z / horizontal;
        } else {
            double yawRadians = Math.toRadians(player.getYaw());
            directionX = -Math.sin(yawRadians);
            directionZ = Math.cos(yawRadians);
        }

        double speed = horizontal + (maxBlocksPerTick - horizontal) * boostGain;
        player.setVelocity(directionX * speed, velocity.y, directionZ * speed);
        return true;
    }
}
