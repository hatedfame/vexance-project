package wtf.vexance.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.combat.rotation.RotationManager;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerSendMixin {

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void vexance$swapServerRotation(CallbackInfo info) {
        RotationManager.get().onSendMovementPackets((ClientPlayerEntity) (Object) this);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/network/ClientPlayerEntity;sendMovementPackets()V",
        shift = At.Shift.AFTER))
    private void vexance$restoreViewRotation(CallbackInfo info) {
        RotationManager.get().afterSendMovementPackets((ClientPlayerEntity) (Object) this);
    }
}
