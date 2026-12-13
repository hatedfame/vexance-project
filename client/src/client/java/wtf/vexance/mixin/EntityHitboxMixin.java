package wtf.vexance.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.modules.impl.combat.BackTrack;
import wtf.vexance.modules.impl.combat.HitboxExpand;

@Mixin(Entity.class)
public abstract class EntityHitboxMixin {
    @Shadow private Box boundingBox;

    @Inject(method = "getBoundingBox()Lnet/minecraft/util/math/Box;", at = @At("HEAD"), cancellable = true)
    private void vexance$expandedHitbox(CallbackInfoReturnable<Box> info) {
        Entity entity = (Entity) (Object) this;
        Box delayed = BackTrack.delayedBox(entity);

        if (delayed != null) {
            info.setReturnValue(delayed);
            return;
        }

        Box expanded = HitboxExpand.expanded(entity, boundingBox);

        if (expanded != null) {
            info.setReturnValue(expanded);
        }
    }
}
