package wtf.vexance.helpers.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import wtf.vexance.helpers.movement.ElytraHelper;
import wtf.vexance.helpers.movement.MovementHelper;

public final class PlayerHelper {
    private static final double movingEpsilon = 0.01D;

    private PlayerHelper() {
    }

    public record State(boolean onGround, boolean sprinting, boolean jumping, boolean inWater,
        boolean gliding) {
    }

    public static State state(ClientPlayerEntity player) {
        return new State(player.isOnGround(), player.isSprinting(),
            !player.isOnGround() && player.getVelocity().y > 0.0D,
            MovementHelper.inWater(player), ElytraHelper.isGliding(player));
    }

    public static float effectiveHealth(LivingEntity entity) {
        return Math.max(0.0F, entity.getHealth()) + Math.max(0.0F, entity.getAbsorptionAmount());
    }

    public static float healthRatio(LivingEntity entity) {
        float maxHealth = Math.max(1.0F, entity.getMaxHealth());
        return Math.min(1.0F, effectiveHealth(entity) / maxHealth);
    }

    public static boolean hasEffect(LivingEntity entity, RegistryEntry<StatusEffect> effect) {
        return entity.hasStatusEffect(effect);
    }

    public static int effectAmplifier(LivingEntity entity, RegistryEntry<StatusEffect> effect) {
        StatusEffectInstance instance = entity.getStatusEffect(effect);
        return instance == null ? 0 : instance.getAmplifier() + 1;
    }

    public static float distanceTo(Entity from, Entity to) {
        return from.distanceTo(to);
    }

    public static double eyeDistanceTo(LivingEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || entity == null) {
            return Double.MAX_VALUE;
        }

        return client.player.getEyePos().distanceTo(entity.getBoundingBox().getCenter());
    }

    public static boolean isLowHealth(ClientPlayerEntity player, float threshold) {
        return player.getHealth() <= threshold;
    }

    public static boolean isMoving(ClientPlayerEntity player) {
        return MovementHelper.horizontalSpeed(player) > movingEpsilon;
    }

    public static float attackDamage(LivingEntity entity) {
        return (float) entity.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
    }

    public static double fallDistance(LivingEntity entity) {
        return entity.fallDistance;
    }
}
