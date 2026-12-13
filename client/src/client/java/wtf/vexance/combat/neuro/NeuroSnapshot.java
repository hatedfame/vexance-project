package wtf.vexance.combat.neuro;

public record NeuroSnapshot(
    float distance,
    float yawError,
    float pitchError,
    float targetYawRate,
    float targetPitchRate,
    float targetHorizontalSpeed,
    float targetVerticalSpeed,
    float targetHorizontalAcceleration,
    float targetVerticalAcceleration,
    float playerHorizontalSpeed,
    float playerVerticalSpeed,
    float playerFallDistance,
    float attackCooldown,
    float ticksSinceAttack,
    boolean onGround,
    boolean sprinting,
    boolean inLiquid,
    boolean jumpPressed,
    float targetHealth,
    int targetHurtTime
) {
    public static final NeuroSnapshot EMPTY = new NeuroSnapshot(
        0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
        0.0F, 1.0F, 20.0F, true, false, false, false, 0.0F, 0);
}
