package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.render.hud.Cooldowns;

@Mixin(ItemCooldownManager.class)
public abstract class ItemCooldownMixin {

    @Inject(method = "onCooldownUpdate(Lnet/minecraft/util/Identifier;I)V", at = @At("HEAD"))
    private void vexance$started(Identifier group, int ticks, CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && (Object) this == client.player.getItemCooldownManager()) {
            Cooldowns.started(group, ticks);
        }
    }

    @Inject(method = "onCooldownUpdate(Lnet/minecraft/util/Identifier;)V", at = @At("HEAD"))
    private void vexance$finished(Identifier group, CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && (Object) this == client.player.getItemCooldownManager()) {
            Cooldowns.finished(group);
        }
    }
}
