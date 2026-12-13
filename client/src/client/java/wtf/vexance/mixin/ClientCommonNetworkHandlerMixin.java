package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

@Mixin(ClientCommonNetworkHandler.class)
public class ClientCommonNetworkHandlerMixin {
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void vexance$dropFakePlayerInteract(Packet<?> packet, CallbackInfo info) {
        ClientWorld world = MinecraftClient.getInstance().world;

        if (world == null || !(packet instanceof PlayerInteractEntityC2SPacket interact)) {
            return;
        }

        int entityId = ((PlayerInteractEntityAccessor) interact).vexance$entityId();
        Entity target = world.getEntityById(entityId);

        if (target instanceof FakePlayerEntity) {
            info.cancel();
        }
    }
}
