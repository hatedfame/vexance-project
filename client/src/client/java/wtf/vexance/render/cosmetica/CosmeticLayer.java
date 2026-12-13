package wtf.vexance.render.cosmetica;

import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerSkinType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class CosmeticLayer
    extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final float cosmeticLift = 0.25F;
    private static final float headLift = 4.0F;
    private static final float armLift = -6.0F;
    private static final float armInnerShift = 1.0F;
    private static final float bodyLift = -8.0F;
    private static final float slimArmShift = 0.5F / 16.0F;
    private static final Set<String> leftArmAttachments = Set.of("left_arm", "leftArm");
    private static final Set<String> rightArmAttachments = Set.of("right_arm", "rightArm");
    private static final Set<String> leftLegAttachments = Set.of("left_leg", "leftLeg");
    private static final Set<String> rightLegAttachments = Set.of("right_leg", "rightLeg");

    public CosmeticLayer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
        PlayerEntityRenderState state, float tickDelta, float ignored) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.player.isInvisible()
            || state.id != client.player.getId()) {
            return;
        }

        PlayerEntityModel model = getContextModel();
        boolean slim = state.skinTextures != null
            && state.skinTextures.model() == PlayerSkinType.SLIM;
        long time = client.world == null ? 0L : client.world.getTime();

        for (Cosmetica.Cosmetic cosmetic : Cosmetica.equipped()) {
            if (cosmetic.modelUrl() == null || cosmetic.uvRotations()) {
                continue;
            }

            ModelPart part = part(cosmetic.attachment(), model);

            if (part == null || !part.visible) {
                continue;
            }

            CosmeticModel baked = CosmeticModel.get(cosmetic);

            if (baked == null || baked.quads().isEmpty()) {
                continue;
            }

            CosmeticTextures.Texture texture = CosmeticTextures.get(cosmetic.id(),
                cosmetic.frames());

            if (texture == null) {
                continue;
            }

            int frames = Math.max(1, cosmetic.frames());
            int frame = (int) (time / Math.max(1L, cosmetic.ticksPerFrame()) % frames);

            matrices.push();
            part.applyTransform(matrices);
            matrices.scale(1.0F, -1.0F, -1.0F);
            matrices.multiply(new Quaternionf().rotationY((float) Math.PI));

            float[] outfitOffset = cosmetic.offset();
            float offsetX = (outfitOffset[0] + attachmentDx(cosmetic.attachment())) / 16.0F;
            float offsetY = (outfitOffset[1] + attachmentDy(cosmetic.attachment())) / 16.0F;
            float offsetZ = outfitOffset[2] / 16.0F;

            if (slim && leftArmAttachments.contains(cosmetic.attachment())) {
                offsetX += slimArmShift;
            } else if (slim && rightArmAttachments.contains(cosmetic.attachment())) {
                offsetX -= slimArmShift;
            }

            matrices.translate(offsetX, offsetY, offsetZ);
            matrices.translate(0.0F, cosmeticLift, 0.0F);
            matrices.translate(-0.5F, -0.5F, -0.5F);
            queue.submitCustom(matrices, RenderLayers.entityTranslucent(texture.id()),
                (entry, consumer) -> drawQuads(entry, consumer, baked, frame, frames, light));
            matrices.pop();
        }
    }

    private float attachmentDy(String attachment) {
        if ("head".equals(attachment)) {
            return headLift;
        }

        if (leftArmAttachments.contains(attachment) || rightArmAttachments.contains(attachment)) {
            return armLift;
        }

        return bodyLift;
    }

    private float attachmentDx(String attachment) {
        if (leftArmAttachments.contains(attachment)) {
            return -armInnerShift;
        }

        if (rightArmAttachments.contains(attachment)) {
            return armInnerShift;
        }

        return 0.0F;
    }

    private ModelPart part(String attachment, PlayerEntityModel model) {
        if ("head".equals(attachment)) {
            return model.head;
        }

        if ("body".equals(attachment)) {
            return model.body;
        }

        if (leftArmAttachments.contains(attachment)) {
            return model.leftArm;
        }

        if (rightArmAttachments.contains(attachment)) {
            return model.rightArm;
        }

        if (leftLegAttachments.contains(attachment)) {
            return model.leftLeg;
        }

        if (rightLegAttachments.contains(attachment)) {
            return model.rightLeg;
        }

        return null;
    }

    private static void drawQuads(MatrixStack.Entry entry, VertexConsumer consumer,
        CosmeticModel model, int frame, int frames, int light) {
        Matrix4f matrix = entry.getPositionMatrix();
        float frameStride = 1.0F / frames;
        float frameOffset = frame * frameStride;
        Vector3f normal = new Vector3f();
        Vector3f position = new Vector3f();

        for (CosmeticModel.Quad quad : model.quads()) {
            entry.transformNormal(new Vector3f(quad.nx(), quad.ny(), quad.nz()), normal);

            for (int vertex = 0; vertex < 4; vertex++) {
                float[] corner = quad.corners()[vertex];
                matrix.transformPosition(corner[0], corner[1], corner[2], position);
                consumer.vertex(position.x, position.y, position.z, 0xFFFFFFFF,
                    quad.uvs()[vertex][0], quad.uvs()[vertex][1] * frameStride + frameOffset,
                    0, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
