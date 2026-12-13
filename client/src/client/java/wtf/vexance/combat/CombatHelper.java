package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import wtf.vexance.mixin.ClientPlayerEntityAccessor;

public final class CombatHelper {
    public enum Hit {
        crit,
        ground,
        wait
    }

    public static final class Plan {
        public Hit hit = Hit.wait;
        public String reason = "";
        public boolean critical;
        public int cooldownTicks;
        public int windowStart;
        public int windowEnd;
    }

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final float attackCooldownGate = 0.9F;

    private CombatHelper() {
    }

    public static boolean critState(LivingEntity target) {
        ClientPlayerEntity player = mc.player;

        return player != null && target != null
            && player.fallDistance > 0.0D
            && !player.isOnGround()
            && !player.isClimbing()
            && !player.isTouchingWater()
            && !player.hasBlindnessEffect()
            && !player.hasVehicle();
    }

    public static boolean canCrit(LivingEntity target) {
        return critState(target) && mc.player != null && !mc.player.isSprinting();
    }

    public static boolean critWindow() {
        ClientPlayerEntity player = mc.player;

        return player != null && CritClock.get().canCritNow(0.0F);
    }

    public static int ticksUntilCrit() {
        return CritClock.get().ticksUntilCrit();
    }

    public static float cooldown() {
        return mc.player == null ? 0.0F : mc.player.getAttackCooldownProgress(0.5F);
    }

    public static Plan plan(LivingEntity target, float range, boolean onlyCrits,
        boolean jumpHeld) {
        Plan plan = new Plan();
        ClientPlayerEntity player = mc.player;

        if (player == null || target == null) {
            plan.reason = "нет цели";
            return plan;
        }

        CritClock clock = CritClock.get();
        clock.update(player);
        plan.cooldownTicks = ticksToReady(player.getAttackCooldownProgress(0.5F));
        plan.windowStart = clock.ticksUntilCrit();
        plan.windowEnd = clock.ticksUntilLand();

        if (player.distanceTo(target) > range) {
            plan.reason = "дистанция";
            return plan;
        }

        if (onlyCrits) {
            if (!critState(target)) {
                plan.reason = "ждём падение";
                return plan;
            }
            if (player.getAttackCooldownProgress(0.5F) < attackCooldownGate) {
                plan.reason = "кулдаун";
                return plan;
            }
            plan.hit = Hit.crit;
            plan.critical = true;
            plan.reason = "падение";
            return plan;
        }

        CritPlanner.Result result = CritPlanner.evaluate(false, true, jumpHeld, range,
            (float) player.distanceTo(target));
        plan.reason = result.reason;

        if (result.action == CritPlanner.Action.hitCrit) {
            plan.hit = Hit.crit;
            plan.critical = true;
        } else if (result.action == CritPlanner.Action.hitGround) {
            plan.hit = Hit.ground;
        }

        return plan;
    }

    public static boolean stopSprint(boolean allowed) {
        ClientPlayerEntity player = mc.player;

        if (!allowed || player == null || !player.isSprinting()) {
            return false;
        }

        player.setSprinting(false);
        ((ClientPlayerEntityAccessor) player).vexance$sendSprintingPacket();
        return true;
    }

    public static void resumeSprint(boolean wasSprinting) {
        ClientPlayerEntity player = mc.player;

        if (!wasSprinting || player == null || mc.getNetworkHandler() == null
            || player.input == null) {
            return;
        }

        if (!player.input.hasForwardMovement() || player.isGliding() || player.isUsingItem()
            || player.horizontalCollision || player.getHungerManager().getFoodLevel() <= 6
            || player.isSneaking()) {
            return;
        }

        player.setSprinting(true);
        ((ClientPlayerEntityAccessor) player).vexance$sendSprintingPacket();
    }

    private static int ticksToReady(float progress) {
        if (progress >= attackCooldownGate) {
            return 0;
        }
        float perTick = mc.player.getAttackCooldownProgressPerTick();

        if (perTick <= 1.0E-6F) {
            return CritClock.maxTicks;
        }

        int ticks = (int) Math.ceil((attackCooldownGate - progress) / perTick);
        return Math.max(1, Math.min(ticks, CritClock.maxTicks));
    }
}
