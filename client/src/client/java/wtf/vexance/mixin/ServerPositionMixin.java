package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.combat.rotation.RotationManager;

@Mixin(ClientPlayNetworkHandler.class)
public class ServerPositionMixin {

    @Inject(method = "onPlayerPositionLook", at = @At("TAIL"))
    private void vexance$keepViewOnPositionLook(PlayerPositionLookS2CPacket packet, CallbackInfo info) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            RotationManager.get().onServerPositionLook(player, player.getYaw(), player.getPitch());
        }
    }
}
