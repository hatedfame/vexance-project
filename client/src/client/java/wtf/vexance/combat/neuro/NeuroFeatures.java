package wtf.vexance.combat.neuro;

public final class NeuroFeatures {
    public static final int count = 20;

    private static final String[] names = {
        "dist",
        "yawError",
        "pitchError",
        "targetYawRate",
        "targetPitchRate",
        "targetSpeed",
        "targetVerticalSpeed",
        "targetAcceleration",
        "targetVerticalAcceleration",
        "playerSpeed",
        "playerVerticalSpeed",
        "playerFallDistance",
        "attackCooldown",
        "ticksSinceAttack",
        "onGround",
        "sprinting",
        "inLiquid",
        "jumpPressed",
        "targetHealth",
        "targetHurtTime"
    };

    private NeuroFeatures() {
    }

    public static String[] names() {
        return names.clone();
    }

    public static float[] build(NeuroSnapshot snapshot) {
        return new float[]{
            snapshot.distance(),
            snapshot.yawError(),
            snapshot.pitchError(),
            snapshot.targetYawRate(),
            snapshot.targetPitchRate(),
            snapshot.targetHorizontalSpeed(),
            snapshot.targetVerticalSpeed(),
            snapshot.targetHorizontalAcceleration(),
            snapshot.targetVerticalAcceleration(),
            snapshot.playerHorizontalSpeed(),
            snapshot.playerVerticalSpeed(),
            snapshot.playerFallDistance(),
            snapshot.attackCooldown(),
            snapshot.ticksSinceAttack() / 20.0F,
            snapshot.onGround() ? 1.0F : 0.0F,
            snapshot.sprinting() ? 1.0F : 0.0F,
            snapshot.inLiquid() ? 1.0F : 0.0F,
            snapshot.jumpPressed() ? 1.0F : 0.0F,
            snapshot.targetHealth() / 20.0F,
            snapshot.targetHurtTime() / 10.0F
        };
    }
}
