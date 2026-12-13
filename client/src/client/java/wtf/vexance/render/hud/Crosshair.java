package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec2f;
import org.joml.Matrix4f;
import wtf.vexance.config.CrosshairConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;

public final class Crosshair {
    private static final int outline = 0xFF0B0C11;
    private static final int entityColor = 0xFFFF5A6E;

    private static float lastYaw;
    private static float lastPitch;
    private static float animatedYaw;
    private static float animatedPitch;
    private static float animation;
    private static float animationSize;
    private static float visibility;
    private static long lastNanos;

    private Crosshair() {
    }

    public static boolean isVisible() {
        return visibility > 0.01F;
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null
            || !HudScreens.visible(client.currentScreen)
            || client.options.hudHidden
            || client.options.getPerspective() != Perspective.FIRST_PERSON) {
            visibility = 0.0F;
            lastNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        boolean wasHidden = visibility < 0.01F;

        visibility = fast(visibility, CrosshairConfig.enabled ? 1.0F : 0.0F, 14.0F, delta);

        if (visibility < 0.01F) {
            visibility = 0.0F;
            animation = 0.0F;
            animationSize = 0.0F;
            return;
        }

        float x = RenderUtil.scaledWidth() / 2.0F;
        float y = RenderUtil.scaledHeight() / 2.0F;
        float yaw = client.player.getYaw();
        float pitch = client.player.getPitch();
        Vec2f movement = client.player.input.getMovementInput();

        if (wasHidden) {
            lastYaw = yaw;
            lastPitch = pitch;
            animatedYaw = 0.0F;
            animatedPitch = 0.0F;
        }

        animation = fast(animation, client.targetedEntity != null ? 1.0F : 0.0F, 5.0F, delta);
        animationSize = fast(animationSize, (1.0F - client.player.getAttackCooldownProgress(0.0F)) * 3.0F,
            10.0F, delta);
        animatedYaw = fast(animatedYaw, ((lastYaw - yaw) + movement.x) * 5.0F, 5.0F, delta);
        animatedPitch = fast(animatedPitch, ((lastPitch - pitch) - movement.y) * 5.0F, 5.0F, delta);

        if (!CrosshairConfig.staticCrosshair) {
            x += animatedYaw;
            y += animatedPitch;
        }

        lastYaw = yaw;
        lastPitch = pitch;

        float radius = CrosshairConfig.radius;
        float drawX = x;
        float drawY = y;
        float fade = visibility;
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, drawX, drawY, radius, animationSize, fade));
    }

    private static void draw(Matrix4f matrix, float x, float y, float radius, float size,
        float fade) {
        float charge = size / 3.0F;
        int color = CrosshairConfig.mode == 2 && animation > 0.5F ? entityColor : Theme.accent();

        switch (CrosshairConfig.mode) {
            case 1 -> {
                float dot = 3.0F + size;
                RenderUtil.drawGlow(matrix, x, y, dot * 2.0F, 2.0F,
                    withAlpha(Theme.accent(), Math.round(64.0F * fade)));
                RenderUtil.drawCircle(matrix, x, y, dot,
                    withAlpha(Theme.accent(), Math.round(255.0F * fade)));
            }
            case 2 -> {
                float thickness = 1.0F;
                float length = 3.0F;
                float gap = 2.0F + 8.0F * charge;
                int lineColor = withAlpha(color, Math.round(255.0F * fade));
                int outlineColor = withAlpha(outline, Math.round(160.0F * fade));

                bar(matrix, x - thickness / 2.0F, y - gap - length, thickness, length, lineColor,
                    outlineColor);
                bar(matrix, x - thickness / 2.0F, y + gap, thickness, length, lineColor,
                    outlineColor);
                bar(matrix, x - gap - length, y - thickness / 2.0F, length, thickness, lineColor,
                    outlineColor);
                bar(matrix, x + gap, y - thickness / 2.0F, length, thickness, lineColor,
                    outlineColor);
            }
            default -> {
                float thickness = CrosshairConfig.thickness;
                float depletion = Math.max(0.05F, Math.min(1.0F, CrosshairConfig.depletion));
                float progress = 1.0F - charge * depletion;

                if (progress > 0.985F) {
                    progress = 1.0F;
                }

                RenderUtil.drawRing(matrix, x, y, radius, thickness,
                    withAlpha(color, Math.round(48.0F * fade)));
                RenderUtil.drawArc(matrix, x, y, radius, thickness, progress,
                    withAlpha(color, Math.round(255.0F * fade)));
            }
        }
    }

    private static void bar(Matrix4f matrix, float x, float y, float width, float height,
        int fill, int outline) {
        float pad = 0.5F;
        RenderUtil.drawRoundedRect(matrix, x - pad, y - pad, width + pad * 2.0F,
            height + pad * 2.0F, Math.min(width, height) / 2.0F + pad, outline);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height,
            Math.min(width, height) / 2.0F, fill);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static float fast(float current, float target, float speed, float delta) {
        return Motion.damp(current, target, speed, delta);
    }
}
