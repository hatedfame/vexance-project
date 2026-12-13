package wtf.vexance.mixin;

import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.combat.rotation.RotationManager;

@Mixin(PlayerMoveC2SPacket.class)
public abstract class PlayerLookRotationMixin {

    @Shadow
    @Final
    @Mutable
    protected float yaw;

    @Shadow
    @Final
    @Mutable
    protected float pitch;

    @Shadow
    @Final
    protected boolean changeLook;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void vexance$applySilentRotation(CallbackInfo info) {
        if (!this.changeLook) {
            return;
        }
        Float requestedYaw = RotationManager.get().getPacketYaw();
        if (requestedYaw == null) {
            return;
        }
        this.yaw = requestedYaw;
        this.pitch = RotationManager.get().getPacketPitch();
        RotationManager.get().onLookPacketSent(this.yaw, this.pitch);
    }
}
