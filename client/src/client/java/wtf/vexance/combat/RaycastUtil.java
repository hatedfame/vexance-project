package wtf.vexance.combat;

import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class RaycastUtil {
    private RaycastUtil() {
    }

    public static boolean rayTraceEntity(float yaw, float pitch, double distance, Entity entity,
        boolean checkBlocks) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || entity == null) {
            return false;
        }

        Vec3d eyePos = client.player.getEyePos();
        Vec3d direction = Vec3d.fromPolar(pitch, yaw);
        Vec3d end = eyePos.add(direction.multiply(distance));

        Box box = entity.getBoundingBox();
        Optional<Vec3d> intersection = box.raycast(eyePos, end);
        boolean intersects = box.contains(eyePos) || intersection.isPresent();
        if (!intersects) {
            return false;
        }
        if (!checkBlocks) {
            return true;
        }

        Vec3d target = box.contains(eyePos) ? eyePos : intersection.get();
        HitResult result = client.world.raycast(new RaycastContext(
            eyePos, target, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE,
            client.player));
        return result.getType() == HitResult.Type.MISS;
    }
}
