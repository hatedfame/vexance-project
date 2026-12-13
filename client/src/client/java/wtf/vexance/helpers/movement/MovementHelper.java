package wtf.vexance.helpers.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;

public final class MovementHelper {
    private static final float degreesToRadians = (float) (Math.PI / 180.0D);

    private MovementHelper() {
    }

    public record MoveInput(float forward, float sideways) {
        public boolean moving() {
            return forward != 0.0F || sideways != 0.0F;
        }
    }

    public static MoveInput input(MinecraftClient client) {
        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        return new MoveInput(forward / length, sideways / length);
    }

    public static boolean moving(MinecraftClient client) {
        return input(client).moving();
    }

    public static Vec3d wishVelocity(MinecraftClient client, float yaw, double blocksPerTick) {
        MoveInput input = input(client);
        float yawRadians = yaw * degreesToRadians;
        double x = (-Math.sin(yawRadians) * input.forward()
            + Math.cos(yawRadians) * input.sideways()) * blocksPerTick;
        double z = (Math.cos(yawRadians) * input.forward()
            + Math.sin(yawRadians) * input.sideways()) * blocksPerTick;
        return new Vec3d(x, 0.0D, z);
    }

    public static Vec3d wishVelocity(MinecraftClient client, ClientPlayerEntity player,
        double blocksPerTick, boolean movementCorrection) {
        return wishVelocity(client, movementYaw(player, movementCorrection), blocksPerTick);
    }

    public static float movementYaw(ClientPlayerEntity player, boolean movementCorrection) {
        RotationManager manager = RotationManager.get();

        if (manager.isControlling() && !movementCorrection) {
            return manager.getYaw();
        }

        return player.getYaw();
    }

    public static boolean onGround(Entity entity) {
        return entity.isOnGround();
    }

    public static boolean inWater(Entity entity) {
        return entity.isTouchingWater() || entity.isSubmergedInWater();
    }

    public static boolean sprinting(Entity entity) {
        return entity.isSprinting();
    }

    public static boolean sneaking(Entity entity) {
        return entity.isSneaking();
    }

    public static boolean jumping(ClientPlayerEntity player) {
        return !player.isOnGround() && player.getVelocity().y > 0.0D;
    }

    public static boolean canJump(ClientPlayerEntity player) {
        return player.isOnGround() && !inWater(player) && !player.isClimbing()
            && !player.hasVehicle() && !player.getAbilities().flying && !player.isGliding();
    }

    public static boolean jump(ClientPlayerEntity player) {
        if (!canJump(player)) {
            return false;
        }

        player.jump();
        return true;
    }

    public static void setSprint(ClientPlayerEntity player, boolean sprinting) {
        player.setSprinting(sprinting);
    }

    public static double horizontalSpeed(Entity entity) {
        Vec3d velocity = entity.getVelocity();
        return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
    }

    public static double blocksPerSecond(Entity entity) {
        return SpeedHelper.blocksPerSecond(entity);
    }
}
