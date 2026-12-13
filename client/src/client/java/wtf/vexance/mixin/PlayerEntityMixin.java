package wtf.vexance.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.modules.impl.combat.Reach;
import wtf.vexance.modules.impl.world.Freecam;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    @Inject(method = "canInteractWithEntityIn", at = @At("HEAD"), cancellable = true)
    private void vexance$freecamEntityInteraction(Box box, double additionalRange,
        CallbackInfoReturnable<Boolean> info) {
        if (Freecam.active() || Reach.entityInRange(((Entity) (Object) this).getEyePos(), box)) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "canAttackEntityIn", at = @At("HEAD"), cancellable = true)
    private void vexance$freecamEntityAttack(Box box, double additionalRange,
        CallbackInfoReturnable<Boolean> info) {
        if (Freecam.active() || Reach.entityInRange(((Entity) (Object) this).getEyePos(), box)) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "canInteractWithBlockAt", at = @At("HEAD"), cancellable = true)
    private void vexance$freecamBlockInteraction(BlockPos pos, double additionalRange,
        CallbackInfoReturnable<Boolean> info) {
        if (Freecam.active() || Reach.blockInRange(((Entity) (Object) this).getEyePos(), pos)) {
            info.setReturnValue(true);
        }
    }
}
