package wtf.vexance.helpers.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ReachHelper {
    public static final double vanillaAttackReach = 3.0D;
    public static final double vanillaBlockReach = 4.5D;

    private ReachHelper() {
    }

    public static Vec3d nearestPoint(Vec3d point, Box box) {
        return new Vec3d(
            MathHelper.clamp(point.x, box.minX, box.maxX),
            MathHelper.clamp(point.y, box.minY, box.maxY),
            MathHelper.clamp(point.z, box.minZ, box.maxZ));
    }

    public static double distanceToBox(Vec3d point, Box box) {
        return point.distanceTo(nearestPoint(point, box));
    }

    public static double distanceTo(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || entity == null) {
            return Double.MAX_VALUE;
        }

        return distanceToBox(client.player.getEyePos(), entity.getBoundingBox());
    }

    public static double centerDistance(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || entity == null) {
            return Double.MAX_VALUE;
        }

        return client.player.getEyePos().distanceTo(entity.getBoundingBox().getCenter());
    }

    public static double attackReach() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? vanillaAttackReach : player.getEntityInteractionRange();
    }

    public static double blockReach() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? vanillaBlockReach : player.getBlockInteractionRange();
    }

    public static boolean withinAttackReach(Entity entity) {
        return withinAttackReach(entity, attackReach());
    }

    public static boolean withinAttackReach(Entity entity, double range) {
        return distanceTo(entity) <= range;
    }

    public static boolean withinBlockReach(BlockPos position) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && position != null
            && distanceToBox(client.player.getEyePos(), new Box(position)) <= blockReach();
    }

    public static boolean canAttack(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && entity != null
            && client.player.canAttackEntityIn(entity.getBoundingBox(), attackReach());
    }
}
