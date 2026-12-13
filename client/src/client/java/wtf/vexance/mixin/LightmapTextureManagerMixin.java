package wtf.vexance.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.world.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import wtf.vexance.config.PlayerConfig;

@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/dimension/DimensionType;ambientLight()F"))
    private float vexance$fullbright(DimensionType instance) {
        return PlayerConfig.fullbrightEnabled ? 1.0F : instance.ambientLight();
    }
}
