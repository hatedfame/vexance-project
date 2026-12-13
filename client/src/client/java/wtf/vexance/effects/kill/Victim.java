package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class Victim {
    private final LivingEntityRenderState state;
    private final EntityModel model;
    private final ModelPart head;
    private final ModelPart hat;
    public final Vec3d position;
    public final float bodyYaw;
    public final float height;
    public final float width;

    public Victim(LivingEntityRenderState state, EntityModel model, ModelPart head, ModelPart hat,
        Vec3d position, float bodyYaw, float height, float width) {
        this.state = state;
        this.model = model;
        this.head = head;
        this.hat = hat;
        this.position = position;
        this.bodyYaw = bodyYaw;
        this.height = height;
        this.width = width;
    }

    public void body(WorldRenderContext context, Vec3d cameraPos, float alpha, int tint,
        float extraYaw, float scale, float tiltX, float tiltZ, float lift) {
        if (alpha <= 0.012F) {
            return;
        }

        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(position.x - cameraPos.x, position.y - cameraPos.y + 0.04F + lift,
            position.z - cameraPos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - bodyYaw - extraYaw));
        matrices.scale(state.baseScale * scale, state.baseScale * scale, state.baseScale * scale);
        matrices.scale(-1.0F, -1.0F, 1.0F);
        matrices.translate(0.0F, -1.501F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tiltZ));
        render(context, matrices, alpha, tint);
        matrices.pop();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void render(WorldRenderContext context, MatrixStack matrices, float alpha, int tint) {
        boolean headVisible = head != null && head.visible;
        boolean hatVisible = hat != null && hat.visible;
        model.resetTransforms();
        model.setAngles(state);
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer outline = context.consumers().getBuffer(
            RenderLayers.entityTranslucent(KillRender.textures().white));
        matrices.push();
        matrices.scale(1.016F, 1.016F, 1.016F);
        model.render(matrices, outline, 0xF000F0, OverlayTexture.DEFAULT_UV,
            KillRender.withAlpha(0x101010, 95.0F * alpha));
        matrices.pop();
        VertexConsumer body = context.consumers().getBuffer(
            RenderLayers.entityTranslucentEmissive(KillRender.textures().white));
        model.render(matrices, body, 0xF000F0, OverlayTexture.DEFAULT_UV,
            KillRender.withAlpha(tint, 255.0F * alpha));

        if (head != null) {
            head.visible = headVisible;
        }

        if (hat != null) {
            hat.visible = hatVisible;
        }
    }
}
