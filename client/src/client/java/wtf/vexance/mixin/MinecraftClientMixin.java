package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.combat.CursorAimGuard;
import wtf.vexance.modules.impl.combat.Reach;
import wtf.vexance.modules.impl.player.MissDetector;
import wtf.vexance.modules.impl.player.NoDelay;
import wtf.vexance.modules.impl.world.Freecam;
import wtf.vexance.ui.Modules;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Shadow public int attackCooldown;
    @Shadow private int itemUseCooldown;

    @Inject(method = "render(Z)V", at = @At("HEAD"))
    private void vexance$frame(boolean tick, CallbackInfo callbackInfo) {
        Modules.frame();

        if (NoDelay.attack()) {
            attackCooldown = 0;
        }

        if (NoDelay.items()) {
            itemUseCooldown = 0;
        }
    }

    @Redirect(method = "doAttack()Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/component/type/AttackRangeComponent;isWithinRange(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/util/math/Vec3d;)Z"))
    private boolean vexance$freecamAttackRange(AttackRangeComponent component,
        LivingEntity entity, Vec3d position) {
        return Freecam.active() || Reach.entityInRange(position, entity)
            || component.isWithinRange(entity, position);
    }

    @Inject(method = "doAttack()Z", at = @At("HEAD"), cancellable = true)
    private void vexance$beforeAttack(CallbackInfoReturnable<Boolean> info) {
        MinecraftClient client = (MinecraftClient) (Object) this;

        if (CursorAimGuard.shouldBlockAttack(client)) {
            info.setReturnValue(false);
            return;
        }

        MissDetector.begin(attackCooldown <= 0);
    }

    @Inject(method = "doAttack()Z", at = @At("RETURN"))
    private void vexance$afterAttack(CallbackInfoReturnable<Boolean> info) {
        MissDetector.finish();
    }

    @Inject(method = "doItemUse()V", at = @At("HEAD"), cancellable = true)
    private void vexance$cursorAimItemUse(CallbackInfo info) {
        MinecraftClient client = (MinecraftClient) (Object) this;

        if (CursorAimGuard.shouldBlockItemUse(client)) {
            info.cancel();
        }
    }

    @Inject(method = "handleBlockBreaking(Z)V", at = @At("HEAD"), cancellable = true)
    private void vexance$cursorAimBlockBreaking(boolean breaking, CallbackInfo info) {
        if (!breaking) {
            return;
        }

        MinecraftClient client = (MinecraftClient) (Object) this;

        if (!CursorAimGuard.shouldBlockBlockBreaking(client)) {
            return;
        }

        if (client.interactionManager != null) {
            client.interactionManager.cancelBlockBreaking();
        }

        info.cancel();
    }
}
