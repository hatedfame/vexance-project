package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import wtf.vexance.combat.CombatHelper;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.player.MissDetector;
import wtf.vexance.modules.impl.world.FakePlayerEntity;
import wtf.vexance.ui.Modules;

public final class TriggerBot extends Module {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final float cooldownGate = 0.9F;
    private static final int attackPauseTicks = 10;

    private int lastAttackTick = -1000;

    public TriggerBot() {
        super(0, "TriggerBot", "Бьет по цели под прицелом", 0xE45D, false,
            Setting.check("Только криты", false),
            Setting.slider("Радиус", 3.0F, 6.0F, 0.1F, 4.5F, ""));
    }

    @Override
    public void preTick(MinecraftClient client) {
        if (!enabled || mc.player == null || mc.world == null) {
            return;
        }

        LivingEntity target = crosshairTarget();
        if (target == null || auraHoldsTarget()) {
            return;
        }

        if (lastAttackTick > mc.player.age) {
            lastAttackTick = -1000;
        }
        if (mc.player.age - lastAttackTick < attackPauseTicks) {
            return;
        }
        if (mc.player.getAttackCooldownProgress(0.5F) < cooldownGate) {
            return;
        }

        float radius = settings.get(1).number;
        float distance = mc.player.distanceTo(target);
        if (distance > radius) {
            return;
        }

        boolean onlyCrits = settings.get(0).checked;
        boolean groundReady = mc.player.isOnGround()
            && mc.player.getAttackCooldownProgress(0.5F) >= cooldownGate;

        if (onlyCrits && !CombatHelper.critState(target) && !groundReady) {
            return;
        }

        boolean wasSprinting = onlyCrits && CombatHelper.stopSprint(true);

        mc.interactionManager.attackEntity(mc.player, target);
        MissDetector.attack(target);
        mc.player.swingHand(Hand.MAIN_HAND);
        mc.player.resetTicksSinceLastAttack();
        lastAttackTick = mc.player.age;
        CombatHelper.resumeSprint(wasSprinting);
    }

    private static LivingEntity crosshairTarget() {
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)) {
            return null;
        }
        if (!(hit.getEntity() instanceof LivingEntity entity)) {
            return null;
        }
        if (entity == mc.player || entity instanceof FakePlayerEntity || !entity.isAlive()
            || entity.getHealth() <= 0.0F) {
            return null;
        }
        return entity;
    }

    private static boolean auraHoldsTarget() {
        if (!(Modules.aura instanceof Aura aura) || !aura.enabled) {
            return false;
        }
        return aura.currentTarget() != null;
    }
}
