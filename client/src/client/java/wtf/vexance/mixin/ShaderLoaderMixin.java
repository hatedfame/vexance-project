package wtf.vexance.mixin;

import com.mojang.blaze3d.shaders.ShaderType;
import net.minecraft.client.gl.ShaderLoader;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.render.PipelineGuard;

@Mixin(ShaderLoader.class)
public class ShaderLoaderMixin {
    @Inject(method = "getSource", at = @At("RETURN"), cancellable = true)
    private void vexance$fallbackShaderSource(Identifier id, ShaderType type,
        CallbackInfoReturnable<String> info) {
        if (info.getReturnValue() != null || id == null || type == null
            || !"vexance".equals(id.getNamespace())) {
            return;
        }

        String source = PipelineGuard.shaderSource(id, type);

        if (source != null) {
            info.setReturnValue(source);
        }
    }
}
