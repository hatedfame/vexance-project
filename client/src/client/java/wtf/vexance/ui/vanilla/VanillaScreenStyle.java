package wtf.vexance.ui.vanilla;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.cursor.StandardCursors;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.CharacterVisitor;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.ui.MainMenuScreen;
import wtf.vexance.ui.NeuroAuraScreen;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;

public final class VanillaScreenStyle {
    private static final float regularSize = 9.0F;
    private static final float controlRadius = 8.0F;
    private static final float fieldRadius = 7.0F;
    private static final float chatLeftInset = 4.0F;
    private static final float chatBottomMargin = 40.0F;
    private static final int panelMinWidth = 120;
    private static final int panelMinHeight = 60;

    private static final Deque<int[]> scissors = new ArrayDeque<>();
    private static final WeakHashMap<Screen, Float> screenAppear = new WeakHashMap<>();
    private static final WeakHashMap<Object, Float> hoverStates = new WeakHashMap<>();

    public static boolean splashActive;

    private static long lastNanos;
    private static long lastBackgroundNanos;
    private static float frameDelta = 0.016F;

    private VanillaScreenStyle() {
    }

    public static boolean active() {
        return styledScreen(MinecraftClient.getInstance().currentScreen);
    }

    public static boolean styledScreen(Screen screen) {
        return screen != null && !(screen instanceof MainMenuScreen)
            && !(screen instanceof ClickGuiModernScreen)
            && !(screen instanceof ClickGuiScreenOld)
            && !(screen instanceof NeuroAuraScreen);
    }

    public static boolean panelActive() {
        return active()
            && !(MinecraftClient.getInstance().currentScreen instanceof HandledScreen<?>);
    }

    public static boolean chatScreen() {
        return MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
    }

    public static void pushScissor(int left, int top, int right, int bottom) {
        scissors.push(new int[]{left, top, right - left, bottom - top});
    }

    public static void popScissor() {
        if (!scissors.isEmpty()) {
            scissors.pop();
        }
    }

    public static void background(Screen screen, int width, int height) {
        advanceFrame();
        long now = System.nanoTime();

        if (now - lastBackgroundNanos < 1000000L) {
            return;
        }

        lastBackgroundNanos = now;

        float appear = screenAppear.compute(screen, (key, value) -> {
            float current = value == null ? 0.0F : value;
            return Motion.damp(current, 1.0F, 6.0F, frameDelta);
        });
        float eased = smoothstep(appear);
        float scale = 1.0F + (1.0F - eased) * 0.014F;
        float centerX = width / 2.0F;
        float centerY = height / 2.0F;
        Matrix4f scene = new Matrix4f(RenderUtil.projection());
        scene.translate(centerX, centerY, 0.0F);
        scene.scale(scale);
        scene.translate(-centerX, -centerY, 0.0F);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            MenuBackdrop.drawCurrent(scene, eased);
        } else {
            RenderUtil.drawRoundedRect(RenderUtil.projection(), 0.0F, 0.0F,
                width, height, 0.0F, Ui.withAlpha(Theme.dim(), 150));
        }
    }

    public static void panel(float x, float y, float width, float height, float radius,
        float alpha) {
        if (width <= 0.0F || height <= 0.0F || alpha <= 0.001F) {
            return;
        }

        drawPanel(RenderUtil.projection(), x, y, width, height, radius, alpha);
    }

    public static boolean panelFill(int left, int top, int right, int bottom, int color) {
        int width = right - left;
        int height = bottom - top;
        int sourceAlpha = color >>> 24;

        if (width <= 0 || height <= 0 || sourceAlpha == 0
            || width >= RenderUtil.scaledWidth() * 0.95F
            || height >= RenderUtil.scaledHeight() * 0.95F) {
            return false;
        }

        if (width >= panelMinWidth && height >= panelMinHeight) {
            float alpha = sourceAlpha == 255 ? 0.86F : sourceAlpha / 255.0F;
            panel(left, top, width, height, controlRadius + 2.0F, alpha);
            return true;
        }

        float radius = Math.min(controlRadius, Math.min(width, height) / 2.0F);
        int fill = Ui.mix(Theme.cardBackground(), color & 0xFFFFFF, 0.25F);
        RenderUtil.drawRoundedRect(RenderUtil.projection(), left, top, width, height, radius,
            Theme.withAlpha(fill, sourceAlpha));
        return true;
    }

    public static void button(DrawContext context, ClickableWidget widget) {
        float hover = hover(widget, widget.isHovered());
        setButtonCursor(context, widget);

        int fill = !widget.active ? Theme.cardDisabled()
            : Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover);
        int border = widget.isFocused() || hover > 0.5F
            ? Theme.cardBorderHover() : Theme.cardBorder();
        int borderAlpha = Math.round((55.0F + 55.0F * hover) * opacity(widget));
        int fillAlpha = Math.round((190.0F + 40.0F * hover) * opacity(widget));
        float x = widget.getX();
        float y = widget.getY();
        float width = widget.getWidth();
        float height = widget.getHeight();

        Matrix4f matrix = RenderUtil.projection();
        drawOutline(matrix, x, y, width, height, controlRadius, border, borderAlpha);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, controlRadius,
            Theme.withAlpha(fill, fillAlpha));
    }

    public static void slider(ClickableWidget widget, double value) {
        float hover = hover(widget, widget.isHovered());
        float x = widget.getX();
        float y = widget.getY();
        float width = widget.getWidth();
        float height = widget.getHeight();
        float trackY = y + height / 2.0F - 3.0F;
        float handleX = x + 4.0F + (float) value * (width - 8.0F);
        int fillAlpha = Math.round(200.0F * opacity(widget));

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.drawRoundedRect(matrix, x + 4.0F, trackY, width - 8.0F, 6.0F, 3.0F,
            Theme.withAlpha(Theme.trackRest(), fillAlpha));
        RenderUtil.drawRoundedRect(matrix, x + 4.0F, trackY, Math.max(0.0F, handleX - x - 4.0F),
            6.0F, 3.0F, Theme.withAlpha(Theme.accent(), fillAlpha));
        RenderUtil.drawRoundedRect(matrix, handleX - 4.0F, y, 8.0F, height, 4.0F,
            Theme.withAlpha(hover > 0.35F ? Theme.accent() : Theme.toggleKnobRest(), 255));

        int labelColor = Ui.withAlpha(Theme.textColor(), Math.round(255.0F * widget.getAlpha()));
        centeredLabel(widget.getMessage(), x, y, width, height, labelColor);
    }

    public static void field(ClickableWidget widget, float x, float y, float width,
        float height) {
        float focus = hover(widget, widget.isFocused());
        int border = focus > 0.05F ? Theme.accent() : Theme.searchBorder();
        float pulse = 0.5F + 0.5F * (float) Math.sin(System.nanoTime() * 1.0E-9 * 5.7);
        int borderAlpha = Math.round((60.0F + 80.0F * focus + 20.0F * focus * pulse) * opacity(widget));
        Matrix4f matrix = RenderUtil.projection();
        drawOutline(matrix, x, y, width, height, fieldRadius, border, borderAlpha);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, fieldRadius,
            Theme.withAlpha(Theme.searchBackground(), Math.round(220.0F * opacity(widget))));
    }

    public static float rowHover(Object row, boolean hovered) {
        return hover(row, hovered);
    }

    public static boolean queuedText(OrderedText value, int x, int y, int color, ScreenRect clip,
        Matrix3x2fc pose, int vanillaLineHeight) {
        Screen screen = MinecraftClient.getInstance().currentScreen;

        if (splashActive || screen == null || chatScreen() || chatHudLine(x, y, pose)
            || value == null) {
            return false;
        }

        int[] scissor = clip == null ? null
            : new int[]{clip.getLeft(), clip.getTop(), clip.getRight(), clip.getBottom()};
        MsdfFont font = Msdf.font("inter");
        float top = textOrigin(font, y, regularSize, vanillaLineHeight);
        Matrix4f matrix = new Matrix4f(RenderUtil.projection());

        if (pose != null) {
            matrix.mul(pose);
        }

        drawText(matrix, plain(value), x, top, regularSize, textColor(color), scissor);
        return true;
    }

    public static void regularText(String value, int x, int y, int color, int vanillaLineHeight,
        Matrix3x2fc pose) {
        MsdfFont font = Msdf.font("inter");
        Matrix4f matrix = new Matrix4f(RenderUtil.projection());

        if (pose != null) {
            matrix.mul(pose);
        }

        drawText(matrix, value, x, textOrigin(font, y, regularSize, vanillaLineHeight),
            regularSize, color, currentScissor());
    }

    public static void centeredText(String value, int centerX, int y, int color,
        int vanillaLineHeight, Matrix3x2fc pose) {
        MsdfFont font = Msdf.font("inter");
        float textWidth = Ui.width(font, value, regularSize);
        regularText(value, Math.round(centerX - textWidth / 2.0F), y, color, vanillaLineHeight,
            pose);
    }

    public static void centeredLabel(Text label, float left, float top, float width,
        float height, int color) {
        String value = label == null ? "" : label.getString();
        MsdfFont font = Msdf.font("inter");
        String fitted = Ui.ellipsize(font, value, regularSize, width);
        float textWidth = Ui.width(font, fitted, regularSize);
        int vanillaLineHeight = MinecraftClient.getInstance().textRenderer.fontHeight;
        int lineTop = Math.round(top) + (Math.round(height) - vanillaLineHeight) / 2 + 1;
        float labelX = left + (width - textWidth) / 2.0F;
        float labelY = textOrigin(font, lineTop, regularSize, vanillaLineHeight);
        drawText(RenderUtil.projection(), fitted, labelX, labelY, regularSize, color,
            currentScissor());
    }

    public static void label(ClickableWidget widget) {
        int color = Ui.withAlpha(Theme.textColor(), Math.round(255.0F * widget.getAlpha()));
        centeredLabel(widget.getMessage(), widget.getX(), widget.getY(), widget.getWidth(),
            widget.getHeight(), color);
    }

    public static String plain(OrderedText orderedText) {
        StringBuilder builder = new StringBuilder();
        CharacterVisitor visitor = (index, style, codePoint) -> {
            builder.appendCodePoint(codePoint);
            return true;
        };
        orderedText.accept(visitor);
        return builder.toString();
    }

    private static boolean chatHudLine(int x, int y, Matrix3x2fc pose) {
        if (x != 0 || pose == null || pose.m00() != pose.m11()) {
            return false;
        }

        if (pose.m01() != 0.0F || pose.m10() != 0.0F || pose.m21() != 0.0F) {
            return false;
        }

        if (pose.m20() != chatLeftInset * pose.m00()) {
            return false;
        }

        return pose.m11() * y <= RenderUtil.scaledHeight() - chatBottomMargin;
    }

    public static int textColor(int vanillaColor) {
        int rgb = vanillaColor & 0xFFFFFF;
        int mapped = Theme.textColor();

        if (rgb == 0x808080 || rgb == 0xAAAAAA) {
            mapped = Theme.mutedColor();
        } else if (rgb == 0xFF5555 || rgb == 0xFF0000) {
            mapped = Theme.danger();
        } else if (rgb == 0x55FF55 || rgb == 0xFFFF55) {
            mapped = Theme.accent();
        }

        return Ui.withAlpha(mapped, vanillaColor >>> 24);
    }

    private static float textOrigin(MsdfFont font, float lineTop, float size,
        int vanillaLineHeight) {
        if (font == null) {
            return lineTop;
        }

        if (font.getEmSize() <= 0.0F) {
            return lineTop;
        }

        float ratio = size / font.getEmSize();
        float ascent = font.getAscender() * ratio;
        float lineHeight = font.getLineHeight() * ratio;

        if (lineHeight <= 0.0F || vanillaLineHeight <= 0) {
            return lineTop;
        }
        float vanillaAscent = vanillaLineHeight * ascent / lineHeight;
        return lineTop + vanillaAscent - ascent;
    }

    private static int[] currentScissor() {
        int[] value = scissors.peek();
        return value == null ? null : value.clone();
    }

    private static void drawText(Matrix4f matrix, String value, float x, float y, float size,
        int color, int[] scissor) {
        if (value == null || value.isEmpty()) {
            return;
        }

        if (scissor != null) {
            RenderUtil.pushScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
        }

        int alpha = Math.round((color >>> 24) * screenAlpha());
        MsdfFont font = Msdf.font("inter");
        Ui.text(matrix, font, value, x, y, size, Theme.withAlpha(color, alpha));

        if (scissor != null) {
            RenderUtil.popScissor();
        }
    }

    private static void drawPanel(Matrix4f matrix, float x, float y, float width, float height,
        float radius, float alpha) {
        if (MinecraftClient.getInstance().world == null) {
            MenuBackdrop.frosted(matrix, x, y, width, height, radius, alpha * 0.62F);
        }
        drawOutline(matrix, x, y, width, height, radius, Theme.panelBorder(),
            Math.round(90.0F * alpha));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Theme.withAlpha(Theme.panelBackground(), Math.round(205.0F * alpha)));
    }

    private static void drawOutline(Matrix4f matrix, float x, float y, float width, float height,
        float radius, int color, int alpha) {
        RenderUtil.drawRoundedRect(matrix, x - 1.0F, y - 1.0F, width + 2.0F, height + 2.0F,
            radius + 1.0F, Theme.withAlpha(color, alpha));
    }

    private static void setButtonCursor(DrawContext context, ClickableWidget widget) {
        if (widget.isHovered()) {
            context.setCursor(widget.isInteractable()
                ? StandardCursors.POINTING_HAND : StandardCursors.NOT_ALLOWED);
        }
    }

    private static void advanceFrame() {
        long now = System.nanoTime();
        frameDelta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
    }

    private static float hover(Object key, boolean hovered) {
        float value = hoverStates.getOrDefault(key, 0.0F);
        value = Motion.damp(value, hovered ? 1.0F : 0.0F, 13.0F, frameDelta);
        hoverStates.put(key, value);
        return value;
    }

    private static float opacity(ClickableWidget widget) {
        return widget.getAlpha() * screenAlpha();
    }

    private static float screenAlpha() {
        Screen screen = MinecraftClient.getInstance().currentScreen;
        Float appear = screen == null ? null : screenAppear.get(screen);
        return appear == null ? 1.0F : smoothstep(appear);
    }

    private static float smoothstep(float value) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }
}
