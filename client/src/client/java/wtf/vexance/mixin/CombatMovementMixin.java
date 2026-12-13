package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.ui.Modules;
import wtf.vexance.modules.impl.combat.Aura;

@Mixin(LivingEntity.class)
public class CombatMovementMixin {

    @Redirect(method = "applyMovementInput", require = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/LivingEntity;updateVelocity(FLnet/minecraft/util/math/Vec3d;)V"))
    private void vexance$correctGroundInput(LivingEntity entity, float speed, Vec3d input) {
        entity.updateVelocity(speed, vexance$correctInput(entity, input));
    }

    @Redirect(method = "travelInWater", require = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/LivingEntity;updateVelocity(FLnet/minecraft/util/math/Vec3d;)V"))
    private void vexance$correctWaterInput(LivingEntity entity, float speed, Vec3d input) {
        entity.updateVelocity(speed, vexance$correctInput(entity, input));
    }

    @Redirect(method = "travelInLava", require = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/LivingEntity;updateVelocity(FLnet/minecraft/util/math/Vec3d;)V"))
    private void vexance$correctLavaInput(LivingEntity entity, float speed, Vec3d input) {
        entity.updateVelocity(speed, vexance$correctInput(entity, input));
    }

    private static Vec3d vexance$correctInput(LivingEntity entity, Vec3d input) {
        if (!(entity instanceof ClientPlayerEntity player)) {
            return input;
        }
        Aura aura = Modules.aura instanceof Aura module ? module : null;
        if (aura == null || !aura.correctsMovement()
            || !RotationManager.get().isControlling()) {
            return input;
        }
        float delta = MathHelper.wrapDegrees(RotationManager.get().movementYaw() - player.getYaw());
        if (Math.abs(delta) < 0.01F) {
            return input;
        }
        float rad = delta * MathHelper.RADIANS_PER_DEGREE;
        float sin = MathHelper.sin(rad);
        float cos = MathHelper.cos(rad);

        return new Vec3d(input.x * cos - input.z * sin, input.y,
            input.z * cos + input.x * sin);
    }
}
