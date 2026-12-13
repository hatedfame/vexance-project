package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.ui.Modules;
import wtf.vexance.modules.impl.combat.Aura;

@Mixin(PlayerEntity.class)
public class PlayerTravelMixin {

    @Redirect(method = "travel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/player/PlayerEntity;getRotationVector()Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d vexance$correctTravelRotation(PlayerEntity instance) {
        RotationManager rm = RotationManager.get();
        Aura aura = Modules.aura instanceof Aura module ? module : null;
        if (instance == MinecraftClient.getInstance().player
            && rm.isControlling()
            && (aura == null || !aura.correctsMovement())) {
            return instance.getRotationVector(rm.getPitch(), rm.getYaw());
        }
        return instance.getRotationVector(instance.getPitch(), instance.getYaw());
    }
}
