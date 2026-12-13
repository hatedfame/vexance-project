package wtf.vexance.combat;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.Box;

public final class CritClock {
    public enum Phase {
        blocked,
        ground,
        rising,
        apex,
        crit,
        landing
    }

    private static final CritClock instance = new CritClock();
    public static final int maxTicks = 40;
    private static final int maxPredict = maxTicks;

    private Phase phase = Phase.ground;
    private int ticksUntilCrit;
    private int ticksUntilLand;
    private int ticksInCrit;
    private int ticksInAir;
    private float fallDistance;
    private float mirroredFall;
    private double lastY = Double.NaN;
    private boolean jumpArc;
    private int lastUpdateAge = Integer.MIN_VALUE;

    private CritClock() {
    }

    public static CritClock get() {
        return instance;
    }

    public Phase phase() {
        return phase;
    }

    public int ticksUntilCrit() {
        return ticksUntilCrit;
    }

    public int ticksUntilLand() {
        return ticksUntilLand;
    }

    public int ticksInCrit() {
        return ticksInCrit;
    }

    public float fallDistance() {
        return fallDistance;
    }

    public int ticksInAir() {
        return ticksInAir;
    }

    public boolean canCritNow(float minFall) {
        if (phase != Phase.crit) {
            return false;
        }
        float need = Math.max(minFall, 0.0F);
        return fallDistance > 0.0F && fallDistance >= need;
    }

    public void update(ClientPlayerEntity player) {
        if (player == null || player.getEntityWorld() == null) {
            reset();
            return;
        }

        if (player.age == lastUpdateAge) {
            return;
        }
        lastUpdateAge = player.age;

        updateMirroredFall(player);

        if (isBlocked(player)) {
            phase = Phase.blocked;
            jumpArc = false;
            ticksUntilCrit = maxPredict;
            ticksUntilLand = 0;
            ticksInCrit = 0;
            ticksInAir = 0;
            return;
        }

        boolean onGround = player.isOnGround();
        double vy = player.getVelocity().y;

        if (onGround) {
            phase = Phase.ground;
            fallDistance = 0.0F;
            jumpArc = false;
            ticksInCrit = 0;
            ticksInAir = 0;
            ticksUntilLand = 0;
            ticksUntilCrit = predictTicksFromJump();
            return;
        }

        ticksInAir++;
        if (vy > 0.05D && ticksInAir <= 3) {
            jumpArc = true;
        }

        if (vy > 1.0E-3D) {
            phase = Phase.rising;
            ticksInCrit = 0;
            ticksUntilCrit = predictFromAirborne(vy, fallDistance);
            ticksUntilLand = predictLand(vy, fallDistance);
            return;
        }

        boolean falling = vy < -1.0E-3D;
        boolean hasFall = fallDistance > 0.0F;
        boolean landing = Crits.aboutToLand(player, vy);

        if (falling && !landing && (hasFall || jumpArc)) {
            phase = Phase.crit;
            ticksUntilCrit = 0;
            ticksInCrit++;
            ticksUntilLand = predictLand(vy, fallDistance);
            return;
        }

        if (falling && landing) {
            phase = Phase.landing;
            ticksUntilCrit = 0;
            ticksInCrit = 0;
            ticksUntilLand = 1;
            return;
        }

        phase = Phase.apex;
        ticksInCrit = 0;
        ticksUntilCrit = 1;
        ticksUntilLand = predictLand(vy, fallDistance);
    }

    private void reset() {
        phase = Phase.ground;
        ticksUntilCrit = 0;
        ticksUntilLand = 0;
        ticksInCrit = 0;
        ticksInAir = 0;
        fallDistance = 0.0F;
        mirroredFall = 0.0F;
        lastY = Double.NaN;
        jumpArc = false;
        lastUpdateAge = Integer.MIN_VALUE;
    }

    private void updateMirroredFall(ClientPlayerEntity player) {
        double y = player.getY();
        double dy = Double.isNaN(lastY) ? 0.0D : y - lastY;
        lastY = y;
        if (Math.abs(dy) > 5.0D) {
            dy = 0.0D;
        }
        if (player.isOnGround()) {
            mirroredFall = 0.0F;
        } else if (dy < 0.0D) {
            mirroredFall += (float) -dy;
        }
        fallDistance = mirroredFall;
    }

    private static boolean isBlocked(ClientPlayerEntity player) {
        return player.hasStatusEffect(StatusEffects.BLINDNESS)
            || player.hasStatusEffect(StatusEffects.LEVITATION)
            || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
            || player.isSubmergedIn(FluidTags.WATER)
            || player.isTouchingWater()
            || player.isInLava()
            || player.isClimbing()
            || player.isGliding()
            || player.hasVehicle()
            || player.getAbilities().flying;
    }

    private static int predictTicksFromJump() {
        double vy = 0.42D;
        for (int tick = 1; tick <= maxPredict; tick++) {
            vy = (vy - 0.08D) * 0.98D;
            if (vy < -1.0E-3D) {
                return tick;
            }
        }
        return maxPredict;
    }

    private static int predictFromAirborne(double vy, float fall) {
        double v = vy;
        for (int tick = 1; tick <= maxPredict; tick++) {
            if (v < 0.0D) {
                fall += (float) -v;
            }
            v = (v - 0.08D) * 0.98D;
            if (v < -1.0E-3D) {
                return tick;
            }
        }
        return maxPredict;
    }

    private static int predictLand(double vy, float fall) {
        double v = vy;
        float distance = fall;
        for (int tick = 1; tick <= maxPredict; tick++) {
            if (v < 0.0D) {
                distance += (float) -v;
            }
            v = (v - 0.08D) * 0.98D;
            if (v <= -0.08D && distance > 0.5F) {
                return tick;
            }
        }
        return maxPredict;
    }
}
