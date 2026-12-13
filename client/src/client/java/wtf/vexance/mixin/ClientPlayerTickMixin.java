package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.ui.Modules;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerTickMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void vexance$combatBeforeMovementPackets(CallbackInfo info) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();

        if (player != client.player) {
            return;
        }

        Modules.preTick(client);
    }
}
