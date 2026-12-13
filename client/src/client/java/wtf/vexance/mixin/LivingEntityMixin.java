package wtf.vexance.mixin;

import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.effects.KillEffect;
import wtf.vexance.modules.impl.player.NoJumpDelay;
import wtf.vexance.render.hud.Notifications;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Shadow
    private int jumpingCooldown;

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void vexance$resetJumpCooldown(CallbackInfo info) {
        if (NoJumpDelay.instance.enabled && (Object) this == MinecraftClient.getInstance().player) {
            jumpingCooldown = 0;
        }
    }

    @Inject(method = "onDeath", at = @At("HEAD"))
    private void vexance$onDeath(DamageSource source, CallbackInfo info) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (entity.getEntityWorld().isClient()) {
            KillEffect.onDeath(entity);
        }
    }

    @Inject(method = "handleStatus(B)V", at = @At("TAIL"))
    private void vexance$totemPopped(byte status, CallbackInfo info) {
        if (status != EntityStatuses.USE_TOTEM_OF_UNDYING) {
            return;
        }

        if ((Object) this instanceof PlayerEntity player) {
            Notifications.totem(player.getGameProfile().name());
        }
    }
}
