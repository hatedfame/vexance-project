package wtf.vexance.ui.vanilla;

import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ResourceTexture;

public final class MenuBackdrop {
    private static final String[] wallpaperFiles = {"background", "wall_lake", "wall_dunes",
        "wall_snow"};
    private static final int wildVariants = 4;
    private static final int menuBackdropColor = 0xFF0E1118;
    private static final float aspectRatio = 16.0F / 9.0F;
    private static final ResourceTexture[] wallpapers = new ResourceTexture[wallpaperFiles.length];
    private static final ResourceTexture[] wallpaperThumbs = new ResourceTexture[wallpaperFiles.length];

    private static int shownWallpaper = -1;
    private static int previousWallpaper = -1;
    private static int shownStyle = -1;
    private static float wallpaperFade;
    private static long lastNanos;
    private static float backdropX;
    private static float backdropY;
    private static float backdropWidth;
    private static float backdropHeight;

    private MenuBackdrop() {
    }

    public static int wallpaperCount() {
        return isWild() ? wildVariants : wallpaperFiles.length;
    }

    public static ResourceTexture wallpaper(int index) {
        if (wallpapers[index] == null) {
            wallpapers[index] = new ResourceTexture(Identifier.of("vexance",
                "textures/gui/menu/" + wallpaperFiles[index] + ".png"));
        }

        return wallpapers[index];
    }

    public static ResourceTexture wallpaperThumb(int index) {
        if (wallpaperThumbs[index] == null) {
            wallpaperThumbs[index] = new ResourceTexture(Identifier.of("vexance",
                "textures/gui/menu/thumb_" + wallpaperFiles[index] + ".png"));
        }

        return wallpaperThumbs[index];
    }

    public static void frosted(Matrix4f matrix, float x, float y, float width, float height,
        float radius, float alpha) {
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.panelBackground(), Math.round(alpha * 220.0F)));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.cardBackground(), Math.round(alpha * 28.0F)));
        wtf.vexance.render.shape.ShapePipeline.outline(matrix, x, y, width, height, radius, 1.0F,
            Ui.withAlpha(Theme.panelBorder(), Math.round(alpha * 180.0F)));
    }

    public static void draw(Matrix4f matrix, float alpha) {
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        updateWallpaper();
        layout(width, height);

        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, width, height, 0.0F, menuBackdropColor);

        float switchFade = smoothstep(wallpaperFade);
        boolean crossing = previousWallpaper >= 0 && previousWallpaper != shownWallpaper
            && shownStyle == HudConfig.menuStyle && switchFade < 0.995F;

        if (crossing) {
            wallpaper(previousWallpaper).drawRegion(matrix, backdropX, backdropY, backdropWidth,
                backdropHeight, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, alpha);
        }

        wallpaper(shownWallpaper).drawRegion(matrix, backdropX, backdropY, backdropWidth,
            backdropHeight, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F,
            alpha * (crossing ? switchFade : 1.0F));

        int left = Math.round(218.0F * alpha);
        int right = Math.round(36.0F * alpha);
        RenderUtil.drawHorizontalGradient(matrix, 0.0F, 0.0F, width, height, 0.0F,
            Theme.withAlpha(menuBackdropColor, left), Theme.withAlpha(menuBackdropColor, right));
        RenderUtil.drawRoundedGradient(matrix, 0.0F, height * 0.52F, width, height * 0.48F,
            0.0F, Theme.withAlpha(menuBackdropColor, 0),
            Theme.withAlpha(menuBackdropColor, Math.round(184.0F * alpha)));
    }

    public static void drawCurrent(Matrix4f matrix, float alpha) {
        if (isWild()) {
            drawWild(matrix, alpha);
        } else {
            draw(matrix, alpha);
        }
    }

    public static void drawWild(Matrix4f matrix, float alpha) {
        drawWild(matrix, alpha, 0.5F, 0.5F);
    }

    public static void drawWild(Matrix4f matrix, float alpha, float cursorX, float cursorY) {
        updateWallpaper();
        MenuAbstractPipeline.draw(alpha, shownWallpaper, Theme.accent(), menuBackdropColor,
            RenderUtil.scaledWidth() / Math.max(1.0F, RenderUtil.scaledHeight()), cursorX, cursorY);
    }

    public static void drawWildSwatch(Matrix4f matrix, float x, float y, float width,
        float height, float radius, int index, float alpha) {
        int color = Ui.mix(menuBackdropColor, Theme.accent(), 0.04F + index * 0.02F);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(color, Math.round(alpha * 255.0F)));
        RenderUtil.drawRoundedGradient(matrix, x, y + height * 0.45F, width, height * 0.55F,
            radius, Ui.withAlpha(color, 0),
            Ui.withAlpha(menuBackdropColor, Math.round(70.0F * alpha)));
    }

    private static void updateWallpaper() {
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        int chosen = selectedWallpaper();
        boolean styleChanged = shownStyle != HudConfig.menuStyle;

        if (styleChanged || chosen != shownWallpaper) {
            previousWallpaper = styleChanged ? -1 : shownWallpaper;
            shownWallpaper = chosen;
            shownStyle = HudConfig.menuStyle;
            wallpaperFade = 0.0F;
        }

        wallpaperFade = Motion.damp(wallpaperFade, 1.0F, 5.0F, delta);
    }

    private static int selectedWallpaper() {
        int chosen = isWild() ? HudConfig.wildWallpaper : HudConfig.menuWallpaper;
        return Math.max(0, Math.min(wallpaperCount() - 1, chosen));
    }

    private static boolean isWild() {
        return HudConfig.menuStyle == HudConfig.menuWild;
    }

    private static void layout(float width, float height) {
        float baseWidth;
        float baseHeight;

        if (width / height > aspectRatio) {
            baseWidth = width;
            baseHeight = width / aspectRatio;
        } else {
            baseHeight = height;
            baseWidth = height * aspectRatio;
        }

        backdropX = (width - baseWidth) / 2.0F;
        backdropY = (height - baseHeight) / 2.0F;
        backdropWidth = baseWidth;
        backdropHeight = baseHeight;
    }

    private static float smoothstep(float value) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }
}
