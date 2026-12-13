package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.combat.rotation.RotationManager;

@Mixin(LivingEntityRenderer.class)
public class EntityVisualRotationMixin {
    @Unique
    private float vexance$origPrevHeadYaw;
    @Unique
    private float vexance$origHeadYaw;
    @Unique
    private float vexance$origPrevPitch;
    @Unique
    private float vexance$origHeadPitch;
    @Unique
    private float vexance$origBodyYaw;
    @Unique
    private float vexance$origPrevBodyYaw;
    @Unique
    private boolean vexance$replaced;

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;"
        + "Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
        at = @At("HEAD"))
    private void vexance$applyVisualRotation(LivingEntity entity, LivingEntityRenderState state,
        float tickDelta, CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity != client.player
            || !RotationManager.get().shouldOverrideVisuals()) {
            return;
        }
        if (client.currentScreen instanceof InventoryScreen) {
            return;
        }

        RotationManager rm = RotationManager.get();
        vexance$origPrevHeadYaw = entity.lastHeadYaw;
        vexance$origHeadYaw = entity.headYaw;
        vexance$origPrevPitch = entity.lastPitch;
        vexance$origHeadPitch = entity.getPitch();
        vexance$origBodyYaw = entity.bodyYaw;
        vexance$origPrevBodyYaw = entity.lastBodyYaw;

        entity.lastHeadYaw = rm.visualPrevHeadYaw();
        entity.headYaw = rm.visualHeadYaw();
        entity.lastPitch = rm.visualPrevHeadPitch();
        entity.setPitch(rm.visualHeadPitch());
        entity.lastBodyYaw = rm.visualPrevBodyYaw();
        entity.bodyYaw = rm.visualBodyYaw();

        vexance$replaced = true;
    }

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;"
        + "Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void vexance$restoreVisualRotation(LivingEntity entity, LivingEntityRenderState state,
        float tickDelta, CallbackInfo info) {
        if (!vexance$replaced) {
            return;
        }
        entity.lastHeadYaw = vexance$origPrevHeadYaw;
        entity.headYaw = vexance$origHeadYaw;
        entity.lastPitch = vexance$origPrevPitch;
        entity.setPitch(vexance$origHeadPitch);
        entity.lastBodyYaw = vexance$origPrevBodyYaw;
        entity.bodyYaw = vexance$origBodyYaw;
        vexance$replaced = false;
    }
}
