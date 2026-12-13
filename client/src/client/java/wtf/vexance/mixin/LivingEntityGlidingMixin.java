package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.impl.combat.ElytraTarget;

@Mixin(LivingEntity.class)
public class LivingEntityGlidingMixin {

    @Redirect(method = "calcGlidingVelocity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/LivingEntity;getRotationVector()Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d vexance$glideRotationVector(LivingEntity instance) {
        RotationManager rotationManager = RotationManager.get();

        if (ElytraTarget.correctsFlight() && instance == MinecraftClient.getInstance().player
            && rotationManager.isControlling()) {
            return instance.getRotationVector(rotationManager.getPitch(), rotationManager.getYaw());
        }

        return instance.getRotationVector(instance.getPitch(), instance.getYaw());
    }

    @Redirect(method = "calcGlidingVelocity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/LivingEntity;getPitch()F"))
    private float vexance$glidePitch(LivingEntity instance) {
        RotationManager rotationManager = RotationManager.get();

        if (ElytraTarget.correctsFlight() && instance == MinecraftClient.getInstance().player
            && rotationManager.isControlling()) {
            return rotationManager.getPitch();
        }

        return instance.getPitch();
    }
}
