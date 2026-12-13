package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.joml.Matrix3x2fStack;
import wtf.vexance.mixin.GuiRendererAccessor;

public final class VanillaItemHud {
    private VanillaItemHud() {
    }

    public static void prepare(GuiRenderState state) {
        HotBar.prepare();

        if (!HotBar.ready()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        DrawContext context = new DrawContext(client, state, 0, 0);
        Matrix3x2fStack matrices = context.getMatrices();

        for (int index = 0; index < 9; index++) {
            if (!HotBar.itemVisible(index)) {
                continue;
            }

            float[] rect = HotBar.itemRect(index);
            float scale = rect[2] / 16.0F;
            float centerX = rect[0] + rect[2] / 2.0F;
            float centerY = rect[1] + rect[2] / 2.0F;
            matrices.pushMatrix();
            matrices.translate(centerX - 8.0F * scale, centerY - 8.0F * scale);
            matrices.scale(scale, scale);
            context.drawItemWithoutEntity(HotBar.stack(index), 0, 0);
            matrices.popMatrix();
        }
    }
}
