package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import wtf.vexance.modules.impl.combat.AimAssist;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.ui.Modules;

public final class CursorAimGuard {
    private CursorAimGuard() {
    }

    public static boolean shouldBlockAttack(MinecraftClient client) {
        if (!active(client)) {
            return false;
        }

        HitResult hitResult = client.crosshairTarget;

        if (hitResult == null) {
            return false;
        }

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            return true;
        }

        if (hitResult.getType() != HitResult.Type.ENTITY) {
            return false;
        }

        Entity entity = ((EntityHitResult) hitResult).getEntity();
        return !isCombatTarget(entity);
    }

    public static boolean shouldBlockItemUse(MinecraftClient client) {
        if (!active(client)) {
            return false;
        }

        HitResult hitResult = client.crosshairTarget;

        if (hitResult == null) {
            return false;
        }

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            return true;
        }

        if (hitResult.getType() != HitResult.Type.ENTITY) {
            return false;
        }

        Entity entity = ((EntityHitResult) hitResult).getEntity();
        return !isCombatTarget(entity);
    }

    public static boolean shouldBlockBlockBreaking(MinecraftClient client) {
        if (!active(client)) {
            return false;
        }

        HitResult hitResult = client.crosshairTarget;

        if (!(hitResult instanceof BlockHitResult blockHitResult)) {
            return false;
        }

        return client.world != null
            && !client.world.getBlockState(blockHitResult.getBlockPos()).isAir();
    }

    private static boolean active(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) {
            return false;
        }

        return auraActive() || aimAssistActive();
    }

    private static boolean auraActive() {
        return Modules.aura instanceof Aura module && module.enabled && module.isCursorAim()
            && module.currentTarget() != null;
    }

    private static boolean aimAssistActive() {
        return Modules.aimAssist instanceof AimAssist module && module.enabled
            && module.isCursorAim() && module.currentTarget() != null;
    }

    private static boolean isCombatTarget(Entity entity) {
        if (entity == null) {
            return false;
        }

        if (Modules.aura instanceof Aura aura && aura.enabled
            && aura.currentTarget() == entity) {
            return true;
        }

        return Modules.aimAssist instanceof AimAssist aimAssist && aimAssist.enabled
            && aimAssist.currentTarget() == entity;
    }
}
