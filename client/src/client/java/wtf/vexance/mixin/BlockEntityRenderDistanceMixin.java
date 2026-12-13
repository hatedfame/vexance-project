package wtf.vexance.mixin;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.OptimizationConfig;

@Mixin(BlockEntityRenderManager.class)
public class BlockEntityRenderDistanceMixin {
    @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
    private void vexance$skipFarBlockEntity(BlockEntity blockEntity, float tickProgress,
        ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay,
        CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (!OptimizationConfig.enabled) {
            return;
        }

        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();

        if (camera == null) {
            return;
        }

        BlockEntityRenderer<?, ?> renderer = ((BlockEntityRenderManager) (Object) this).get(blockEntity);

        if (renderer == null || renderer.rendersOutsideBoundingBox()) {
            return;
        }

        double limit = Math.min(OptimizationConfig.blockEntityDistance, renderer.getRenderDistance());
        BlockPos position = blockEntity.getPos();
        Vec3d cameraPos = camera.getCameraPos();

        if (OptimizationConfig.beyond(position.getX() + 0.5D - cameraPos.x,
            position.getY() + 0.5D - cameraPos.y, position.getZ() + 0.5D - cameraPos.z, limit)) {
            cir.setReturnValue(null);
        }
    }
}
