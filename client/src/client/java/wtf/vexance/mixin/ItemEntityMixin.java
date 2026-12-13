package wtf.vexance.mixin;

import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.player.NoDelay;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Shadow private int pickupDelay;

    @Inject(method = "tick", at = @At("TAIL"))
    private void vexance$noPickupDelay(CallbackInfo info) {
        if (NoDelay.pickup()) {
            pickupDelay = 0;
        }
    }
}
