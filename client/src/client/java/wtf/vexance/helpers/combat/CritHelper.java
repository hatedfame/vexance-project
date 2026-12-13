package wtf.vexance.helpers.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import wtf.vexance.combat.CombatHelper;
import wtf.vexance.combat.Crits;

public final class CritHelper {
    public static final float critMultiplier = 1.5F;
    private static final float attackCooldownGate = 0.9F;

    private CritHelper() {
    }

    public static boolean restricted() {
        return Crits.isRestricted();
    }

    public static boolean critState(LivingEntity target) {
        return CombatHelper.critState(target);
    }

    public static boolean canCrit(LivingEntity target) {
        return CombatHelper.canCrit(target);
    }

    public static boolean critReady(LivingEntity target) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && target != null && !player.isSprinting()
            && hasAttackDamage(player) && CombatHelper.critState(target)
            && !Crits.isRestricted();
    }

    public static boolean inCritWindow() {
        return CombatHelper.critWindow();
    }

    public static int ticksUntilCrit() {
        return CombatHelper.ticksUntilCrit();
    }

    public static float cooldown() {
        return CombatHelper.cooldown();
    }

    public static boolean attackReady() {
        return cooldown() >= attackCooldownGate;
    }

    public static float critMultiplier() {
        return critMultiplier;
    }

    public static boolean falling() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && !player.isOnGround() && player.getVelocity().y < 0.0D;
    }

    public static boolean aboutToLand(double verticalVelocity) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && Crits.aboutToLand(player, verticalVelocity);
    }

    public static boolean hasAttackDamage(LivingEntity entity) {
        return entity != null
            && entity.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) > 0.0D;
    }

    public static boolean prepareJump() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player == null || !player.isOnGround()) {
            return false;
        }

        resetSprint();
        player.jump();
        return true;
    }

    public static boolean resetSprint() {
        return CombatHelper.stopSprint(true);
    }

    public static void resumeSprint(boolean wasSprinting) {
        CombatHelper.resumeSprint(wasSprinting);
    }
}
