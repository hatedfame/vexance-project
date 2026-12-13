package wtf.vexance.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.player.NoDelay;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class InteractionDelayMixin {
    @Shadow private int blockBreakingCooldown;

    @Inject(method = "tick", at = @At("TAIL"))
    private void vexance$noBlockDelay(CallbackInfo info) {
        if (NoDelay.blocks()) {
            blockBreakingCooldown = 0;
        }
    }
}
