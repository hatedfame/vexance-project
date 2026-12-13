package wtf.vexance.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.systems.ProjectionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.ProjectionMatrix2;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import wtf.vexance.config.EspConfig;
import wtf.vexance.modules.impl.render.Esp;
import wtf.vexance.modules.impl.render.Nametag;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class StevePreview {
    private static final float lift = -1.601F;
    private static final float fill = 0.97F;
    private static final float modelHeight = 2.125F;
    private static final float modelWidth = 1.05F;
    private static final float defaultModelShare = 1.0F;
    private static final float boxHalf = 0.32F;
    private static final float boxTop = -0.42F;
    private static final float boxBottom = 1.5F;
    private static final int light = 15728880;

    private static PlayerEntityModel model;
    private static ProjectionMatrix2 projection;
    private static GpuTexture texture;
    private static GpuTextureView textureView;
    private static GpuTexture depth;
    private static GpuTextureView depthView;
    private static int textureWidth;
    private static int textureHeight;

    private static boolean requested;
    private static float rectX;
    private static float rectY;
    private static float rectW;
    private static float rectH;
    private static float rectAlpha;

    private static final float grid = 10.0F;
    private static final float grabPad = 4.0F;

    private static final float hitBoxWidth = boxHalf * 2.0F;
    private static final float hitBoxHeight = boxBottom - boxTop;
    private static final float hitPivotY = (boxTop + boxBottom) * 0.5F;
    private static final float yawPerPixel = 0.45F;
    private static final float pitchPerPixel = 0.22F;
    private static final float pitchLimit = 26.0F;
    private static final float spinDamp = 16.0F;
    private static final float spinFallbackDelta = 0.016F;
    private static final float spinMaxDelta = 0.1F;
    private static final int maxHitDots = 32;
    private static final float hitDotRadius = 2.0F;
    private static final float hitDotCore = 0.9F;
    private static final float hitGlowRadius = 7.0F;
    private static final float hitGlowPower = 1.6F;
    private static final float hitDotAlpha = 226.0F;
    private static final float hitGlowAlpha = 58.0F;
    private static final float hitFrontAlpha = 0.45F;

    private enum Target {
        none, tag, bar, gear, effects, distance
    }

    private static Target target = Target.none;
    private static Target hovered = Target.none;
    private static float[] pressRect;
    private static float[] dragDefault;
    private static float dragFromX;
    private static float dragFromY;
    private static float pointerX;
    private static float pointerY;
    private static int tagPart = -1;
    private static float lastBoxX;
    private static float lastBoxY;
    private static float lastBoxW;
    private static float lastBoxH;

    private static boolean neutral;
    private static float spinYaw;
    private static float spinPitch;
    private static float targetYaw;
    private static float targetPitch;
    private static long spinNanos;
    private static List<float[]> hitPoints = List.of();

    private StevePreview() {
    }

    public static void request(float x, float y, float width, float height, float alpha) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }

        requested = true;
        neutral = false;
        rectX = x;
        rectY = y;
        rectW = width;
        rectH = height;
        rectAlpha = alpha;
    }

    public static void requestNeutral(float x, float y, float width, float height, float alpha) {
        request(x, y, width, height, alpha);
        neutral = true;
    }

    public static void rotate(float deltaX, float deltaY) {
        targetYaw += deltaX * yawPerPixel;
        targetPitch = Math.max(-pitchLimit, Math.min(pitchLimit,
            targetPitch + deltaY * pitchPerPixel));
    }

    public static float yaw() {
        return spinYaw;
    }

    public static float pitch() {
        return spinPitch;
    }

    public static void resetRotation() {
        spinYaw = 0.0F;
        spinPitch = 0.0F;
        targetYaw = 0.0F;
        targetPitch = 0.0F;
        spinNanos = 0L;
    }

    public static void hitPoints(List<float[]> points) {
        hitPoints = points == null ? List.of() : points;
    }

    public static void draw() {
        if (!requested) {
            return;
        }

        requested = false;

        MinecraftClient client = MinecraftClient.getInstance();
        int factor = client.getWindow().getScaleFactor();
        int width = Math.max(1, Math.round(rectW * factor));
        int height = Math.max(1, Math.round(rectH * factor));
        ensureTargets(width, height);

        client.gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.PLAYER_SKIN);

        if (model == null) {
            model = new PlayerEntityModel(client.getLoadedEntityModels()
                .getModelPart(EntityModelLayers.PLAYER), false);
        }

        float modelShare = neutral ? 1.0F : defaultModelShare;
        float unit = factor * Math.min(rectW * modelShare / modelWidth,
            fill * rectH / modelHeight);

        RenderSystem.backupProjectionMatrix();

        if (projection == null) {
            projection = new ProjectionMatrix2("vexance:steve_preview", -1000.0F, 1000.0F, true);
        }

        RenderSystem.setProjectionMatrix(projection.set(width, height),
            ProjectionType.ORTHOGRAPHIC);
        RenderSystem.outputColorTextureOverride = textureView;
        RenderSystem.outputDepthTextureOverride = depthView;

        MatrixStack stack = new MatrixStack();
        stack.translate(width * modelShare * 0.5F, height, 0.0F);
        stack.scale(unit, unit, -unit);
        stack.translate(0.0F, lift, 0.0F);

        if (neutral) {
            applySpin(stack);
        }

        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders()
            .getEntityVertexConsumers();
        model.render(stack, consumers.getBuffer(model.getLayer(DefaultSkinHelper.getTexture())),
            light, OverlayTexture.DEFAULT_UV);
        consumers.draw();

        RenderSystem.outputColorTextureOverride = null;
        RenderSystem.outputDepthTextureOverride = null;
        RenderSystem.restoreProjectionMatrix();

        ImagePipeline.drawRegion(textureView, RenderUtil.projection(), rectX, rectY, rectW, rectH,
            0.0F, 1.0F, 1.0F, 0.0F, 0.0F, rectAlpha, FilterMode.NEAREST);

        if (neutral) {
            drawHitSpots(unit);
            return;
        }

        drawHitbox(unit);
        drawOverlays();
    }

    private static void applySpin(MatrixStack stack) {
        float delta = frameDelta();
        float step = Math.min(1.0F, delta * spinDamp);
        spinYaw += (targetYaw - spinYaw) * step;
        spinPitch += (targetPitch - spinPitch) * step;
        stack.translate(0.0F, hitPivotY, 0.0F);
        stack.multiply(rotation());
        stack.translate(0.0F, -hitPivotY, 0.0F);
    }

    private static Quaternionf rotation() {
        return new Quaternionf().rotateY((float) Math.toRadians(spinYaw))
            .rotateX((float) Math.toRadians(spinPitch));
    }

    private static float frameDelta() {
        long now = System.nanoTime();
        float delta = spinNanos == 0L ? spinFallbackDelta
            : Math.min(spinMaxDelta, (now - spinNanos) / 1.0E9F);
        spinNanos = now;
        return delta;
    }

    private static void drawHitSpots(float unit) {
        List<float[]> points = hitPoints;

        if (points.isEmpty() || textureWidth <= 0 || textureHeight <= 0) {
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        Quaternionf rotation = rotation();
        Vector3f point = new Vector3f();
        float scaleX = rectW / textureWidth;
        float scaleY = rectH / textureHeight;
        int start = Math.max(0, points.size() - maxHitDots);

        for (int index = start; index < points.size(); index++) {
            float[] hit = points.get(index);

            if (hit == null || hit.length < 3) {
                continue;
            }

            point.set(hit[0] * hitBoxWidth, boxBottom - hit[1] * hitBoxHeight,
                hit[2] * hitBoxWidth);
            point.sub(0.0F, hitPivotY, 0.0F);
            rotation.transform(point);
            point.add(0.0F, hitPivotY, 0.0F);

            float x = rectX + (textureWidth / 2.0F + unit * point.x) * scaleX;
            float y = rectY + (textureHeight + unit * (point.y + lift)) * scaleY;
            float front = clamp01(0.5F - point.z / hitBoxWidth) * hitFrontAlpha
                + (1.0F - hitFrontAlpha);

            RenderUtil.drawGlow(matrix, x, y, hitGlowRadius, hitGlowPower,
                Ui.withAlpha(Theme.accent(), Math.round(hitGlowAlpha * rectAlpha * front)));
            RenderUtil.drawCircle(matrix, x, y, hitDotRadius,
                Ui.withAlpha(Theme.accent(), Math.round(hitDotAlpha * rectAlpha * front)));
            RenderUtil.drawCircle(matrix, x, y, hitDotCore,
                Ui.withAlpha(Theme.textColor(), Math.round(hitDotAlpha * rectAlpha * front)));
        }
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static void ensureTargets(int width, int height) {
        if (textureView != null && textureWidth == width && textureHeight == height) {
            RenderSystem.getDevice().createCommandEncoder()
                .clearColorAndDepthTextures(texture, 0, depth, 1.0);
            return;
        }

        releaseTargets();
        texture = RenderSystem.getDevice().createTexture(() -> "vexance:steve_preview",
            GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
            TextureFormat.RGBA8, width, height, 1, 1);
        textureView = RenderSystem.getDevice().createTextureView(texture);
        depth = RenderSystem.getDevice().createTexture(() -> "vexance:steve_preview_depth",
            GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, width, height, 1, 1);
        depthView = RenderSystem.getDevice().createTextureView(depth);
        textureWidth = width;
        textureHeight = height;
        RenderSystem.getDevice().createCommandEncoder()
            .clearColorAndDepthTextures(texture, 0, depth, 1.0);
    }

    private static void releaseTargets() {
        if (textureView != null) {
            textureView.close();
        }

        if (texture != null) {
            texture.close();
        }

        if (depthView != null) {
            depthView.close();
        }

        if (depth != null) {
            depth.close();
        }

        textureView = null;
        texture = null;
        depthView = null;
        depth = null;
    }

    private static void drawHitbox(float unit) {
        if (EspConfig.thickness <= 0.0F || (EspConfig.color >>> 24) == 0) {
            return;
        }

        float halfW = boxHalf * unit;
        float top = textureHeight + (boxTop + lift) * unit;
        float bottom = textureHeight + (boxBottom + lift) * unit;
        float pad = Math.max(2.0F, halfW * 2.0F * 0.06F);
        float boxX = rectX + (textureWidth * defaultModelShare / 2.0F - halfW - pad) / textureWidth
            * rectW;
        float boxY = rectY + (top - pad) / textureHeight * rectH;
        float boxW = (halfW * 2.0F + pad * 2.0F) / textureWidth * rectW;
        float boxH = (bottom - top + pad * 2.0F) / textureHeight * rectH;

        Esp.drawPreviewPanel(RenderUtil.projection(), rectX, rectY, rectW, rectH, boxX, boxY,
            boxW, boxH);
        Nametag.drawPreviewTag(RenderUtil.projection(), boxX, boxY, boxW, boxH);

        lastBoxX = boxX;
        lastBoxY = boxY;
        lastBoxW = boxW;
        lastBoxH = boxH;
    }

    public static void pointer(float mouseX, float mouseY) {
        pointerX = mouseX;
        pointerY = mouseY;
        hovered = target == Target.none ? hitTest(mouseX, mouseY) : target;
    }

    public static boolean dragging() {
        return target != Target.none;
    }

    public static boolean press(float mouseX, float mouseY) {
        if (lastBoxW <= 0.0F) {
            return false;
        }

        Target hit = hitTest(mouseX, mouseY);

        if (hit == Target.none) {
            return false;
        }

        target = hit;
        hovered = hit;
        pressRect = offsetRect(hit);
        dragDefault = zeroOffsetRect(hit);
        dragFromX = mouseX;
        dragFromY = mouseY;
        pointerX = mouseX;
        pointerY = mouseY;
        tagPart = hit == Target.tag ? tagPartAt(mouseX, mouseY) : -1;
        return true;
    }

    public static void drag(float mouseX, float mouseY) {
        if (target == Target.none || pressRect == null || dragDefault == null) {
            return;
        }

        pointerX = mouseX;
        pointerY = mouseY;

        if (target == Target.tag && tagPart >= 0 && insideTag(mouseX, mouseY)) {
            return;
        }

        float x = pressRect[0] + mouseX - dragFromX;
        float y = pressRect[1] + mouseY - dragFromY;
        x = Math.max(rectX, Math.min(rectX + rectW - pressRect[2], x));
        y = Math.max(rectY, Math.min(rectY + rectH - pressRect[3], y));
        x = rectX + Math.round((x - rectX) / grid) * grid;
        y = rectY + Math.round((y - rectY) / grid) * grid;

        applyOffset(target, x - dragDefault[0], y - dragDefault[1]);
    }

    private static void applyOffset(Target which, float offsetX, float offsetY) {
        switch (which) {
            case tag -> {
                EspConfig.tagOffsetX = offsetX;
                EspConfig.tagOffsetY = offsetY;
            }
            case bar -> {
                EspConfig.hpOffsetX = offsetX;
                EspConfig.hpOffsetY = offsetY;
            }
            case gear -> {
                EspConfig.gearOffsetX = offsetX;
                EspConfig.gearOffsetY = offsetY;
            }
            case effects -> {
                EspConfig.effectsOffsetX = offsetX;
                EspConfig.effectsOffsetY = offsetY;
            }
            case distance -> {
                EspConfig.distanceOffsetX = offsetX;
                EspConfig.distanceOffsetY = offsetY;
            }
            default -> {
            }
        }
    }

    public static void release() {
        if (target == Target.tag && tagPart >= 0) {
            int dropPart = tagPartAt(pointerX, pointerY);

            if (dropPart >= 0 && dropPart != tagPart) {
                Nametag.swapTagParts(tagPart, dropPart);
            }
        }

        target = Target.none;
        tagPart = -1;
    }

    private static boolean insideTag(float mouseX, float mouseY) {
        float[] tag = Nametag.previewTagRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
        return tag != null && mouseX >= tag[0] && mouseX <= tag[0] + tag[2]
            && mouseY >= tag[1] && mouseY <= tag[1] + tag[3];
    }

    private static int tagPartAt(float mouseX, float mouseY) {
        for (int part = 0; part < 3; part++) {
            float[] rect = Nametag.previewTagPartRect(part, lastBoxX, lastBoxY, lastBoxW, lastBoxH);

            if (rect != null && mouseX >= rect[0] && mouseX <= rect[0] + rect[2]
                && mouseY >= rect[1] && mouseY <= rect[1] + rect[3]) {
                return part;
            }
        }

        return -1;
    }

    private static Target hitTest(float mouseX, float mouseY) {
        Target hit = Target.none;
        float[] bar = Esp.previewBarRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);

        if (bar != null && inside(mouseX, mouseY, bar)) {
            hit = Target.bar;
        }

        float[] gear = Esp.previewGearRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);

        if (gear != null && inside(mouseX, mouseY, gear)) {
            hit = Target.gear;
        }

        float[] effects = Esp.previewEffectsRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);

        if (effects != null && inside(mouseX, mouseY, effects)) {
            hit = Target.effects;
        }

        float[] tag = Nametag.previewTagRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);

        if (tag != null && inside(mouseX, mouseY, tag)) {
            hit = Target.tag;
        }

        float[] distance = Esp.previewDistanceRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);

        if (distance != null && inside(mouseX, mouseY, distance)) {
            hit = Target.distance;
        }

        return hit;
    }

    private static boolean inside(float mouseX, float mouseY, float[] rect) {
        return mouseX >= rect[0] - grabPad && mouseX <= rect[0] + rect[2] + grabPad
            && mouseY >= rect[1] - grabPad && mouseY <= rect[1] + rect[3] + grabPad;
    }

    private static float[] offsetRect(Target which) {
        return switch (which) {
            case tag -> Nametag.previewTagRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
            case bar -> Esp.previewBarRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
            case gear -> Esp.previewGearRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
            case effects -> Esp.previewEffectsRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
            case distance -> Esp.previewDistanceRect(lastBoxX, lastBoxY, lastBoxW, lastBoxH);
            default -> null;
        };
    }

    private static float[] zeroOffsetRect(Target which) {
        float tagX = EspConfig.tagOffsetX;
        float tagY = EspConfig.tagOffsetY;
        float hpX = EspConfig.hpOffsetX;
        float hpY = EspConfig.hpOffsetY;
        float gearX = EspConfig.gearOffsetX;
        float gearY = EspConfig.gearOffsetY;
        float effectsX = EspConfig.effectsOffsetX;
        float effectsY = EspConfig.effectsOffsetY;
        float distanceX = EspConfig.distanceOffsetX;
        float distanceY = EspConfig.distanceOffsetY;
        EspConfig.tagOffsetX = 0.0F;
        EspConfig.tagOffsetY = 0.0F;
        EspConfig.hpOffsetX = 0.0F;
        EspConfig.hpOffsetY = 0.0F;
        EspConfig.gearOffsetX = 0.0F;
        EspConfig.gearOffsetY = 0.0F;
        EspConfig.effectsOffsetX = 0.0F;
        EspConfig.effectsOffsetY = 0.0F;
        EspConfig.distanceOffsetX = 0.0F;
        EspConfig.distanceOffsetY = 0.0F;
        float[] rect = offsetRect(which);
        EspConfig.tagOffsetX = tagX;
        EspConfig.tagOffsetY = tagY;
        EspConfig.hpOffsetX = hpX;
        EspConfig.hpOffsetY = hpY;
        EspConfig.gearOffsetX = gearX;
        EspConfig.gearOffsetY = gearY;
        EspConfig.effectsOffsetX = effectsX;
        EspConfig.effectsOffsetY = effectsY;
        EspConfig.distanceOffsetX = distanceX;
        EspConfig.distanceOffsetY = distanceY;
        return rect;
    }

    private static void drawOverlays() {
        Matrix4f matrix = RenderUtil.projection();
        float[] rect = hovered == Target.none ? null : offsetRect(hovered);

        if (rect != null && hovered != Target.none) {
            float pad = 3.0F;
            int glow = Ui.withAlpha(Theme.accent(),
                Math.round((target == Target.none ? 110.0F : 220.0F) * rectAlpha));
            ShapePipeline.outline(matrix, rect[0] - pad, rect[1] - pad, rect[2] + pad * 2.0F,
                rect[3] + pad * 2.0F, 0.0F, 1.0F, glow);
        }

        MsdfFont font = Msdf.font("inter");

        if (font == null) {
            return;
        }

        String hint = "тяни элементы по сетке, части неймтега местами";
        float size = 6.5F;
        float width = Msdf.width(font, hint, size);

        if (width > rectW - 8.0F && width > 0.0F) {
            size *= (rectW - 8.0F) / width;
            width = Msdf.width(font, hint, size);
        }

        float x = rectX + (rectW - width) * 0.5F;
        float y = rectY + rectH - size * 1.9F - 6.0F;

        Msdf.text(matrix, font, hint, x + 1.0F, y + 1.0F, size,
            Ui.withAlpha(0xFF0C0D12, Math.round(170.0F * rectAlpha)));
        Msdf.text(matrix, font, hint, x, y, size,
            Ui.withAlpha(Theme.textColor(), Math.round(175.0F * rectAlpha)));
    }
}
