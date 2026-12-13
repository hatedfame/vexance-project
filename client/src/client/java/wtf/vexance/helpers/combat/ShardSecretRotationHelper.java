package wtf.vexance.helpers.combat;

import net.minecraft.util.math.MathHelper;
import wtf.vexance.combat.Rotation;

public final class ShardSecretRotationHelper {
    private static final float yawAmplitude = 40.0F;
    private static final float pitchAmplitude = 35.0F;
    private static final int brakeTicks = 4;
    private static final float maxPitch = 89.5F;

    private static boolean initialized;
    private static float shakeBlend = 1.0F;
    private static boolean positive = true;

    private ShardSecretRotationHelper() {
    }

    public static Rotation calculate(Rotation current, Rotation target, int ticksToAttack, boolean inAttackRange) {
        if (current == null || target == null) {
            reset();
            return current == null ? target : current;
        }

        initialized = true;
        int remaining = Math.max(0, ticksToAttack);
        boolean prepareAttack = inAttackRange && remaining <= brakeTicks;
        shakeBlend = MathHelper.clamp(shakeBlend + (prepareAttack ? -1.0F : 1.0F) / brakeTicks, 0.0F, 1.0F);

        if (prepareAttack) {
            shakeBlend = Math.min(shakeBlend, remaining / (float) brakeTicks);
        }

        float amplitude = shakeBlend * shakeBlend * (3.0F - 2.0F * shakeBlend);
        float direction = positive ? 1.0F : -1.0F;
        positive = !positive;

        Rotation shaken = new Rotation(target.getYaw() + direction * yawAmplitude * amplitude,
            MathHelper.clamp(target.getPitch() + direction * pitchAmplitude * amplitude, -maxPitch, maxPitch));
        Rotation result = new Rotation(Rotation.applyGCD(shaken.getYaw(), current.getYaw()),
            Rotation.applyGCD(shaken.getPitch(), current.getPitch()));
        return new Rotation(result.getYaw(), MathHelper.clamp(result.getPitch(), -maxPitch, maxPitch));
    }

    public static boolean isReadyToAttack() {
        return initialized && shakeBlend == 0.0F;
    }

    public static void reset() {
        initialized = false;
        shakeBlend = 1.0F;
        positive = true;
    }
}
