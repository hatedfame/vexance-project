package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Rotation {
    public final float yaw;
    public final float pitch;

    public Rotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static Rotation lookingAt(Vec3d from, Vec3d to) {
        double x = to.x - from.x;
        double y = to.y - from.y;
        double z = to.z - from.z;
        return new Rotation(
            (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(z, x)) - 90.0D),
            (float) MathHelper.wrapDegrees(Math.toDegrees(-Math.atan2(y, Math.sqrt(x * x + z * z))))
        );
    }

    public Vec3d toVector() {
        float pitchRadians = pitch * 0.017453292F;
        float yawRadians = -yaw * 0.017453292F;
        return new Vec3d(MathHelper.sin(yawRadians) * MathHelper.cos(pitchRadians),
            -MathHelper.sin(pitchRadians), MathHelper.cos(yawRadians) * MathHelper.cos(pitchRadians));
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public static float applyGCD(float target, float previous) {
        return previous + stepsTo(target, previous) * gcd();
    }

    public static int stepsTo(float target, float previous) {
        float delta = MathHelper.wrapDegrees(target - previous);
        float gcd = gcd();
        if (gcd <= 1.0E-6F) {
            return 0;
        }
        int steps = Math.round(delta / gcd);
        if (steps == 0 && Math.abs(delta) >= gcd * 0.5F) {
            steps = delta > 0.0F ? 1 : -1;
        }
        return steps;
    }

    public static float gcd() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options == null) {
            return 0.15F;
        }
        double sensitivity = client.options.getMouseSensitivity().getValue() * 0.6000000238418579D
            + 0.20000000298023224D;
        return (float) (sensitivity * sensitivity * sensitivity * 8.0D * 0.15000000596046448D);
    }
}
