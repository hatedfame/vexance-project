package wtf.vexance.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.FlowerbedBlock;
import net.minecraft.block.TallFlowerBlock;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.model.BlockModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.config.RemovalsConfig;

@Mixin(BlockRenderManager.class)
public class BlockRenderManagerMixin {
    @Inject(method = "renderBlock", at = @At("HEAD"), cancellable = true)
    private void vexance$remove(BlockState state, BlockPos pos, BlockRenderView view,
        MatrixStack matrices, VertexConsumer vertices, boolean cull, List<BlockModelPart> parts,
        CallbackInfo info) {
        if (!RemovalsConfig.enabled) {
            return;
        }

        if (RemovalsConfig.grass
            && (state.isOf(Blocks.SHORT_GRASS) || state.isOf(Blocks.FERN))) {
            info.cancel();
            return;
        }

        if (RemovalsConfig.tallGrass
            && (state.isOf(Blocks.TALL_GRASS) || state.isOf(Blocks.LARGE_FERN))) {
            info.cancel();
            return;
        }

        if (RemovalsConfig.flowers && (state.getBlock() instanceof FlowerBlock
            || state.getBlock() instanceof TallFlowerBlock
            || state.getBlock() instanceof FlowerbedBlock)) {
            info.cancel();
            return;
        }

        if (RemovalsConfig.fire && (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE))) {
            info.cancel();
        }
    }
}
