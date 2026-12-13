package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RotationUtil {
    private RotationUtil() {
    }

    public static Rotation calculateAngle(Vec3d to) {
        return angleFrom(to.subtract(MinecraftClient.getInstance().player.getEyePos()));
    }

    public static Rotation angleFrom(Vec3d offset) {
        return new Rotation(
            (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0D),
            (float) MathHelper.wrapDegrees(
                Math.toDegrees(-Math.atan2(offset.y, Math.hypot(offset.x, offset.z))))
        );
    }
}
