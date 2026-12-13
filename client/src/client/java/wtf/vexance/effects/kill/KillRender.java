package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import wtf.vexance.render.image.ImagePipeline;

public final class KillRender {
    private static final int fullAlpha = 255;

    private KillRender() {
    }

    public static IdentifierHolder textures() {
        return IdentifierHolder.instance;
    }

    public static int withAlpha(int rgb, float alpha) {
        int value = Math.round(Math.max(0.0F, Math.min(255.0F, alpha)));
        return value << 24 | rgb & 0xFFFFFF;
    }

    public static int mix(int from, int to, float progress) {
        float t = clamp(progress);
        int red = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * t);
        int green = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * t);
        int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return red << 16 | green << 8 | blue;
    }

    public static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    public static float smoothstep(float edge0, float edge1, float value) {
        float progress = clamp((value - edge0) / Math.max(0.0001F, edge1 - edge0));
        return progress * progress * (3.0F - 2.0F * progress);
    }

    public static float easeOut(float value, float power) {
        return 1.0F - (float) Math.pow(1.0F - clamp(value), power);
    }

    public static void box(VertexConsumer consumer, MatrixStack.Entry entry,
        float centerX, float centerY, float centerZ, float sizeX, float sizeY, float sizeZ,
        int color) {
        float x0 = centerX - sizeX / 2.0F;
        float x1 = centerX + sizeX / 2.0F;
        float y0 = centerY - sizeY / 2.0F;
        float y1 = centerY + sizeY / 2.0F;
        float z0 = centerZ - sizeZ / 2.0F;
        float z1 = centerZ + sizeZ / 2.0F;

        quad(consumer, entry, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color,
            0.0F, 0.0F, 1.0F);
        quad(consumer, entry, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, color,
            0.0F, 0.0F, -1.0F);
        quad(consumer, entry, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color,
            -1.0F, 0.0F, 0.0F);
        quad(consumer, entry, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, color,
            1.0F, 0.0F, 0.0F);
        quad(consumer, entry, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color,
            0.0F, -1.0F, 0.0F);
        quad(consumer, entry, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, color,
            0.0F, 1.0F, 0.0F);
    }

    public static void quad(VertexConsumer consumer, MatrixStack.Entry entry,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        int color, float nx, float ny, float nz) {
        vertex(consumer, entry, x0, y0, z0, 0.5F, 0.5F, nx, ny, nz, color);
        vertex(consumer, entry, x1, y1, z1, 0.5F, 0.5F, nx, ny, nz, color);
        vertex(consumer, entry, x2, y2, z2, 0.5F, 0.5F, nx, ny, nz, color);
        vertex(consumer, entry, x3, y3, z3, 0.5F, 0.5F, nx, ny, nz, color);
        vertex(consumer, entry, x3, y3, z3, 0.5F, 0.5F, -nx, -ny, -nz, color);
        vertex(consumer, entry, x2, y2, z2, 0.5F, 0.5F, -nx, -ny, -nz, color);
        vertex(consumer, entry, x1, y1, z1, 0.5F, 0.5F, -nx, -ny, -nz, color);
        vertex(consumer, entry, x0, y0, z0, 0.5F, 0.5F, -nx, -ny, -nz, color);
    }

    public static void billboard(WorldRenderContext context, Quaternionf cameraRotation,
        Vec3d cameraPos, Vec3d position, float width, float height, float roll, int color,
        RenderLayer layer) {
        MatrixStack matrices = context.matrices();
        VertexConsumer consumer = context.consumers().getBuffer(layer);
        matrices.push();
        matrices.translate(position.x - cameraPos.x, position.y - cameraPos.y,
            position.z - cameraPos.z);
        matrices.multiply(cameraRotation);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        MatrixStack.Entry entry = matrices.peek();
        float halfWidth = width / 2.0F;
        float halfHeight = height / 2.0F;
        vertex(consumer, entry, -halfWidth, -halfHeight, 0.0F, 0.0F, 1.0F,
            0.0F, 0.0F, 1.0F, color);
        vertex(consumer, entry, halfWidth, -halfHeight, 0.0F, 1.0F, 1.0F,
            0.0F, 0.0F, 1.0F, color);
        vertex(consumer, entry, halfWidth, halfHeight, 0.0F, 1.0F, 0.0F,
            0.0F, 0.0F, 1.0F, color);
        vertex(consumer, entry, -halfWidth, halfHeight, 0.0F, 0.0F, 0.0F,
            0.0F, 0.0F, 1.0F, color);
        matrices.pop();
    }

    public static void flatRing(WorldRenderContext context, Vec3d cameraPos, Vec3d center,
        float radius, float width, int color, float innerAlpha, float outerAlpha, int segments) {
        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
        VertexConsumer consumer = context.consumers().getBuffer(
            RenderLayers.entityTranslucentEmissive(textures().white));
        MatrixStack.Entry entry = matrices.peek();
        float inner = Math.max(0.001F, radius - width);
        float outer = radius + width;
        float step = (float) (Math.PI * 2.0 / segments);

        for (int index = 0; index < segments; index++) {
            float angle0 = index * step;
            float angle1 = angle0 + step;
            float x0 = (float) Math.cos(angle0);
            float z0 = (float) Math.sin(angle0);
            float x1 = (float) Math.cos(angle1);
            float z1 = (float) Math.sin(angle1);
            int innerColor = withAlpha(color, innerAlpha * fullAlpha);
            int outerColor = withAlpha(color, outerAlpha * fullAlpha);
            vertex(consumer, entry, x0 * inner, 0.0F, z0 * inner, 0.5F, 0.5F,
                0.0F, 1.0F, 0.0F, innerColor);
            vertex(consumer, entry, x1 * inner, 0.0F, z1 * inner, 0.5F, 0.5F,
                0.0F, 1.0F, 0.0F, innerColor);
            vertex(consumer, entry, x1 * outer, 0.0F, z1 * outer, 0.5F, 0.5F,
                0.0F, 1.0F, 0.0F, outerColor);
            vertex(consumer, entry, x0 * outer, 0.0F, z0 * outer, 0.5F, 0.5F,
                0.0F, 1.0F, 0.0F, outerColor);
        }

        matrices.pop();
    }

    public static void line(WorldRenderContext context, Vec3d cameraPos, Vec3d from, Vec3d to,
        int color) {
        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(cameraPos.x * -1.0, cameraPos.y * -1.0, cameraPos.z * -1.0);
        VertexConsumer consumer = context.consumers().getBuffer(RenderLayers.LINES);
        MatrixStack.Entry entry = matrices.peek();
        float dx = (float) (to.x - from.x);
        float dy = (float) (to.y - from.y);
        float dz = (float) (to.z - from.z);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length > 0.00001F) {
            dx /= length;
            dy /= length;
            dz /= length;
        }
        consumer.vertex(entry, (float) from.x, (float) from.y, (float) from.z).color(color)
            .normal(dx, dy, dz).lineWidth(2.0F);
        consumer.vertex(entry, (float) to.x, (float) to.y, (float) to.z).color(color)
            .normal(dx, dy, dz).lineWidth(2.0F);
        matrices.pop();
    }

    public static void vertex(VertexConsumer consumer, MatrixStack.Entry entry,
        float x, float y, float z, float u, float v, float nx, float ny, float nz, int color) {
        consumer.vertex(entry, x, y, z)
            .color(color)
            .texture(u, v)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
            .normal(entry, nx, ny, nz);
    }

    public static RenderLayer glowLayer() {
        return RenderLayers.entityTranslucentEmissive(textures().glow);
    }

    public static RenderLayer solidLayer() {
        return RenderLayers.entityTranslucentEmissive(textures().white);
    }

    public static RenderLayer darkLayer() {
        return RenderLayers.entityTranslucent(textures().white);
    }

    public static final class IdentifierHolder {
        private static final IdentifierHolder instance = new IdentifierHolder();
        public final net.minecraft.util.Identifier white = ImagePipeline.whiteIdentifier();
        public final net.minecraft.util.Identifier glow = ImagePipeline.glowIdentifier();

        private IdentifierHolder() {
        }
    }
}
