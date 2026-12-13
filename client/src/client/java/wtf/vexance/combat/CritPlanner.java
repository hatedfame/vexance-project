package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Box;

public final class CritPlanner {
    public enum Action {
        hitCrit,
        hitGround,
        wait
    }

    public static final class Result {
        public Action action = Action.wait;
        public String reason = "";
        public int cdIn;
        public int winStart;
        public int winEnd;
        public boolean inWindow;
        public boolean jumpHeld;
        public float distance;
        public float predictedDistance;
    }

    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private static float lastDistance = -1.0F;
    private static int lastDistanceTick = Integer.MIN_VALUE;

    private CritPlanner() {
    }

    public static void reset() {
        lastDistance = -1.0F;
        lastDistanceTick = Integer.MIN_VALUE;
    }

    public static Result evaluate(boolean strict, boolean smart, boolean jumpHeld,
        float range, float distance) {
        Result result = new Result();
        ClientPlayerEntity player = mc.player;
        if (player == null || player.getEntityWorld() == null) {
            result.reason = "нет игрока";
            return result;
        }

        CritClock clock = CritClock.get();
        clock.update(player);

        result.jumpHeld = jumpHeld;
        result.distance = distance;
        result.cdIn = ticksToReady(player.getAttackCooldownProgress(0.5F));
        result.winStart = clock.ticksUntilCrit();
        result.winEnd = clock.ticksUntilLand();
        result.inWindow = inCritWindow(player, clock);

        float speed = 0.0F;
        if (lastDistance >= 0.0F && player.age > lastDistanceTick
            && player.age - lastDistanceTick <= 5) {
            speed = (lastDistance - distance) / (float) (player.age - lastDistanceTick);
        }
        lastDistance = distance;
        lastDistanceTick = player.age;
        int untilWindow = result.inWindow ? 0 : result.winStart;
        result.predictedDistance = distance - speed * untilWindow;

        if (Crits.isRestricted()) {
            result.action = Action.hitGround;
            result.reason = "заблокирован";
            return result;
        }
        if (player.isGliding()) {
            result.action = Action.hitGround;
            result.reason = "полёт";
            return result;
        }
        if (jumpBlockedByCeiling(player)) {
            result.action = Action.hitGround;
            result.reason = "потолок";
            return result;
        }

        if (!player.isOnGround()) {
            boolean reachNow = distance <= range;
            boolean reachAtWindow = result.predictedDistance <= range;
            if (!reachNow && !reachAtWindow) {
                result.reason = "вне досягаемости";
                return result;
            }
            if (result.inWindow) {
                if (result.cdIn <= 0) {
                    result.action = Action.hitCrit;
                    result.reason = "окно падения";
                    return result;
                }
                result.reason = result.cdIn <= result.winEnd
                    ? "заряжается в окне"
                    : "окно короче кулдауна";
                return result;
            }
            if (result.cdIn <= result.winEnd) {
                result.reason = "ждём окно";
            } else {
                result.reason = "окно пропущено, ждём прыжок";
            }
            return result;
        }

        if (jumpHeld) {
            result.reason = "прыжок зажат, ждём окно";
            return result;
        }
        if (strict && !smart) {
            result.reason = "только криты в стойке";
            return result;
        }
        if (result.cdIn > 0) {
            result.reason = "кулдаун";
            return result;
        }
        if (distance > range) {
            result.reason = "вне досягаемости";
            return result;
        }
        result.action = Action.hitGround;
        result.reason = "удар в стойке";
        return result;
    }

    private static boolean inCritWindow(ClientPlayerEntity player, CritClock clock) {
        if (player.isOnGround()) {
            return false;
        }
        if (player.getVelocity().y >= 0.0D) {
            return false;
        }
        return clock.fallDistance() > 0.0F && clock.phase() == CritClock.Phase.crit;
    }

    private static int ticksToReady(float progress) {
        if (progress >= 0.9F) {
            return 0;
        }
        float perTick = mc.player.getAttackCooldownProgressPerTick();
        if (perTick <= 1.0E-6F) {
            return CritClock.maxTicks;
        }
        int ticks = (int) Math.ceil((0.9F - progress) / perTick);
        return Math.max(1, Math.min(ticks, CritClock.maxTicks));
    }

    private static boolean jumpBlockedByCeiling(ClientPlayerEntity player) {
        if (!player.isOnGround()) {
            return false;
        }
        if (player.isTouchingWater() || player.isClimbing() || player.getAbilities().flying) {
            return false;
        }
        double top = player.getY() + player.getHeight();
        Box above = new Box(player.getX() - 0.3D, top, player.getZ() - 0.3D,
            player.getX() + 0.3D, top + 0.6D, player.getZ() + 0.3D);
        return !player.getEntityWorld().isSpaceEmpty(player, above);
    }
}
