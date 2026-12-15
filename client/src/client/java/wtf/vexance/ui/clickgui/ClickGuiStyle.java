package wtf.vexance.ui.clickgui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfGlyph;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;

public final class ClickGuiStyle {
    public static final float designWidth = 608.0F;
    public static final float designHeight = 490.0F;
    public static final float topbarHeight = 56.0F;
    public static final float colGap = 8.0F;
    public static final float colLeft = 14.0F;
    public static final float colW = 188.0F;
    public static final float colRight = colLeft + colW + colGap;
    public static final float colThird = colRight + colW + colGap;
    public static final float contentRight = colThird + colW;
    public static final float panelR = 12.0F;
    public static final float cardR = 8.0F;
    public static final float cardH = 48.0F;
    public static final float cardStep = 56.0F;

    public static final int pageModules = 0;
    public static final int pageSettings = 1;
    public static final int pageConfigs = 2;
    public static final int pageTracks = 3;
    public static final int pageCosmetics = 4;
    public static final int settingsRoot = 0;
    public static final int settingsBlur = 1;
    public static final int settingsTheme = 2;
    public static final int settingsHud = 3;
    public static final int settingsFonts = 4;
    public static final int settingsBaritone = 5;
    public static final int settingsIrc = 6;

    public static final int iconSearch = 0xE572;
    public static final int iconClose = 0xE72B;
    public static final int iconBack = 0xE161;
    public static final int iconGear = 0xE5B6;
    public static final int iconConfigs = 0xE2B1;
    public static final int iconConfigLoad = 0xE246;
    public static final int iconConfigSave = 0xE556;
    public static final int iconConfigAuto = 0xE523;
    public static final int iconConfigShare = 0xE581;
    public static final int iconConfigTrash = 0xE6A1;
    public static final int iconLock = 0xE3DE;
    public static final int iconMusic = 0xE474;
    public static final int iconPlay = 0xE4E6;
    public static final int iconPause = 0xE4BA;
    public static final int iconRepeat = 0xE52A;
    public static final int iconShuffle = 0xE5A6;
    public static final int iconLoader = 0xE3D5;
    public static final int iconSkipBack = 0xE5B1;
    public static final int iconSkipNext = 0xE5B2;
    public static final int iconHeart = 0xE356;
    public static final int iconCosmetic = 0xE599;
    public static final int iconBlurShelf = 0xE24C;
    public static final int iconThemeShelf = 0xE399;
    public static final int iconHudShelf = 0xE3A1;
    public static final int iconBaritoneShelf = 0xE401;

    public static final String[] shaderNames = {"Base", "Cloud", "System", "Atheryx", "Flow",
        "Swift", "Flower"};
    public static final int[] colorPresets = {0xFFFFFF, 0xFFE18A, 0xFF9F9F, 0xFFB8D5, 0xC8FF9D,
        0x91EAFF, 0x9D7BFF, 0xD98BFF};
    public static final int dotBorder = 0x25FFFFFF;

    public static final int focusNone = 0;
    public static final int focusSearch = 1;
    public static final int focusText = 2;
    public static final int focusHex = 3;
    public static final int focusImport = 4;
    public static final int focusName = 5;
    public static final int focusTrack = 6;
    public static final int focusCosmetic = 7;
    public static final int focusThemeName = 8;
    public static final int focusBlockSearch = 9;

    public static float size;

    private final ClickGuiModernScreen gui;

    public ClickGuiStyle(ClickGuiModernScreen gui) {
        this.gui = gui;
    }

    public ClickGuiRegion add(float x, float y, float width, float height, RegionType type, Object owner,
        Object data, float alpha, boolean clipped) {
        ClickGuiRegion region = new ClickGuiRegion(type, owner, data);
        region.x = gui.panelX + x * size;
        region.y = gui.panelY + y * size;
        region.width = width * size;
        region.height = height * size;
        region.alpha = alpha;
        region.clipped = clipped;
        gui.regions.add(region);
        return region;
    }

    public String fitTitle(MsdfFont font, String value, float fontSize, float maxWidth) {
        if (maxWidth <= 0.0F || dw(font, value, fontSize) <= maxWidth) {
            return value;
        }

        for (int cut = value.length() - 1; cut > 0; cut--) {
            String candidate = value.substring(0, cut).stripTrailing() + "...";

            if (dw(font, candidate, fontSize) <= maxWidth) {
                return candidate;
            }
        }

        return "...";
    }

    public List<String> wrapText(MsdfFont font, String value, float fontSize, float maxWidth) {
        List<String> lines = new ArrayList<>();

        if (value == null || value.isEmpty()) {
            return lines;
        }

        if (dw(font, value, fontSize) <= maxWidth) {
            lines.add(value);
            return lines;
        }

        StringBuilder current = new StringBuilder();

        for (String word : value.trim().split("\\s+")) {
            String candidate = current.length() == 0 ? word : current + " " + word;

            if (dw(font, candidate, fontSize) <= maxWidth || current.length() == 0) {
                current.setLength(0);
                current.append(candidate);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }

        if (current.length() > 0) {
            lines.add(current.toString());
        }

        return lines;
    }

    public float descriptionWidth(Module module, float cardWidth) {
        float chipW = module.bind != GLFW.GLFW_KEY_UNKNOWN ? bindWidth(module) : 0.0F;
        float reserved = 78.0F + (chipW > 0.0F ? chipW + 6.0F : 0.0F);
        return cardWidth - reserved;
    }

    public int descriptionLines(Module module, float cardWidth) {
        if (module.description.isEmpty()) {
            return 0;
        }

        return wrapText(gui.textFont, module.description, 7.0F,
            descriptionWidth(module, cardWidth)).size();
    }

    public float headerHeight(Module module, float cardWidth) {
        return Math.max(58.0F, 36.0F + descriptionLines(module, cardWidth) * 9.0F);
    }

    public float bindWidth(Module module) {
        String label = gui.bindingModule == module ? "..." : bindLabel(module);
        return Math.max(26.0F, dw(label, 6.5F) + 12.0F);
    }

    public int ct(int color, float alpha) {
        return Ui.withAlpha(color, opaque(alpha));
    }

    public float hover(Object key) {
        return gui.hovers.getOrDefault(key, 0.0F);
    }

    public boolean pointer(ClickGuiRegion region) {
        return inside(gui.lastMouseX, gui.lastMouseY, region.x, region.y, region.width, region.height);
    }

    public boolean pointerAt(float x, float y, float width, float height) {
        return inside(gui.lastMouseX, gui.lastMouseY, gui.panelX + px(x), gui.panelY + py(y), px(width), px(height));
    }

    public float dw(MsdfFont font, String value, float fontSize) {
        return Ui.width(font, value, fontSize * size) / Math.max(0.01F, size);
    }

    public float dw(String value, float fontSize) {
        return dw(gui.textFont, value, fontSize);
    }

    public float capPx(MsdfFont font, float fontSize) {
        MsdfGlyph cap = font.getGlyph('H');
        return (cap == null ? 0.7F : cap.bearingY) * fontSize * size / font.getEmSize();
    }

    public void textAt(Matrix4f matrix, MsdfFont font, String value, float x, float y,
        float fontSize, int color) {
        MsdfGlyph cap = font.getGlyph('H');
        float capH = cap == null ? 0.7F : cap.bearingY;
        float px = fontSize * size;
        Ui.text(matrix, font, value, x, y - (font.getAscender() - capH) * px / font.getEmSize(),
            px, color);
    }

    public void rtext(Matrix4f matrix, String value, float x, float capTopY, float fontSize,
        int color) {
        textAt(matrix, gui.textFont, value, x, capTopY, fontSize, color);
    }

    public void rtextCenter(Matrix4f matrix, String value, float x, float centerY,
        float fontSize, int color) {
        textAt(matrix, gui.textFont, value, x, centerY - capPx(gui.textFont, fontSize) / 2.0F, fontSize,
            color);
    }

    public void rtitleCenter(Matrix4f matrix, String value, float x, float centerY,
        float fontSize, int color) {
        textAt(matrix, gui.titleFont, value, x, centerY - capPx(gui.titleFont, fontSize) / 2.0F, fontSize,
            color);
    }

    public float trackHover(Object key, boolean pointer) {
        float target = pointer ? 1.0F : 0.0F;
        float current = gui.hovers.getOrDefault(key, target);
        float next = Motion.damp(current, target, 18.0F, gui.frameDelta);

        if (target > 0.0F && current == 0.0F) {
            VexanceSounds.guiHover();
        }

        if (Math.abs(target - next) < 0.002F) {
            next = target;
        }

        gui.hovers.put(key, next);
        return next;
    }

    public static String glyph(int codepoint) {
        return String.valueOf((char) codepoint);
    }

    public static int opaque(float alpha) {
        return Math.round(255.0F * alpha);
    }

    public static boolean blink() {
        return System.currentTimeMillis() / 480L % 2L == 0L;
    }

    public static float edgeFade(float top, float height, float viewTop, float viewBottom) {
        float fade = 10.0F * size;
        return Math.min(clamp01((top + height - viewTop) / fade), clamp01((viewBottom - top) / fade));
    }

    public static boolean inside(double mouseX, double mouseY, float x, float y, float width,
        float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    public static float easeOut(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    public static void slider(Matrix4f matrix, float x, float y, float width,
        float shown, float alpha, boolean active) {
        float trackHeight = 4.0F * size;
        float trackY = y + 15.0F * size;
        float trackRadius = trackHeight / 2.0F;

        RenderUtil.drawRoundedRect(matrix, x, trackY, width, trackHeight, trackRadius,
            Ui.withAlpha(Theme.trackRest(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, x, trackY, width * shown, trackHeight, trackRadius,
            Ui.withAlpha(Theme.valueColor(), opaque(alpha * 0.92F)));

        float knob = 11.0F * size;
        float center = knob / 2.0F + shown * (width - knob);
        float knobY = trackY + trackHeight / 2.0F;

        RenderUtil.drawCircle(matrix, x + center, knobY, knob / 2.0F,
            Ui.withAlpha(Theme.toggleKnobRest(), opaque(alpha)));
        RenderUtil.drawRing(matrix, x + center, knobY, knob / 2.0F, size,
            Ui.withAlpha(0xFF0C0D12, Math.round(90.0F * alpha)));

        if (active) {
            RenderUtil.drawRing(matrix, x + center, knobY, 8.5F * size, size,
                Ui.withAlpha(Theme.accent(), Math.round(70.0F * alpha)));
        }
    }

    public static void rangeSlider(Matrix4f matrix, float x, float y, float width,
        float lowShown, float highShown, float alpha, boolean lowActive, boolean highActive) {
        float trackHeight = 4.0F * size;
        float trackY = y + 15.0F * size;
        float trackRadius = trackHeight / 2.0F;
        float knob = 11.0F * size;
        float lowCenter = knob / 2.0F + lowShown * (width - knob);
        float highCenter = knob / 2.0F + highShown * (width - knob);

        RenderUtil.drawRoundedRect(matrix, x, trackY, width, trackHeight, trackRadius,
            Ui.withAlpha(Theme.trackRest(), opaque(alpha)));

        if (highCenter > lowCenter) {
            RenderUtil.drawRoundedRect(matrix, x + lowCenter, trackY, highCenter - lowCenter,
                trackHeight, trackRadius,
                Ui.withAlpha(Theme.valueColor(), opaque(alpha * 0.92F)));
        }

        float[] centers = {lowCenter, highCenter};
        boolean[] actives = {lowActive, highActive};
        float knobY = trackY + trackHeight / 2.0F;

        for (int handle = 0; handle < centers.length; handle++) {
            RenderUtil.drawCircle(matrix, x + centers[handle], knobY, knob / 2.0F,
                Ui.withAlpha(Theme.toggleKnobRest(), opaque(alpha)));
            RenderUtil.drawRing(matrix, x + centers[handle], knobY, knob / 2.0F, size,
                Ui.withAlpha(0xFF0C0D12, Math.round(90.0F * alpha)));

            if (actives[handle]) {
                RenderUtil.drawRing(matrix, x + centers[handle], knobY, 8.5F * size, size,
                    Ui.withAlpha(Theme.accent(), Math.round(70.0F * alpha)));
            }
        }
    }

    public static float snapDamp(float current, float target, float speed, float delta) {
        if (Math.abs(target - current) < 0.002F) {
            return target;
        }

        return target + (current - target) * (float) Math.exp(-speed * delta);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    public static float px(float design) {
        return design * size;
    }

    public static float py(float design) {
        return design * size;
    }

    public static String bindLabel(Module module) {
        if (module.bind == GLFW.GLFW_KEY_UNKNOWN) {
            return "NONE";
        }

        String name = InputUtil.fromKeyCode(new KeyInput(module.bind, 0, 0)).getLocalizedText()
            .getString();
        return name.isEmpty() ? "KEY" : name;
    }

    public static String numberText(Setting setting) {
        String value = setting.step < 1.0F ? String.format(Locale.ROOT, "%.1f", setting.number)
            : String.valueOf(Math.round(setting.number));
        return setting.unit == null ? value : value + setting.unit;
    }

    public static String rangeText(Setting setting) {
        String unit = setting.unit == null || setting.unit.isEmpty() ? ""
            : " " + setting.unit;
        return rangeValueText(setting, setting.low) + " – "
            + rangeValueText(setting, setting.high) + unit;
    }

    private static String rangeValueText(Setting setting, float value) {
        return setting.step < 1.0F ? String.format(Locale.ROOT, "%.1f", value)
            : String.valueOf(Math.round(value));
    }

    public static float[] rgbToHsv(int rgb) {
        float red = (rgb >> 16 & 0xFF) / 255.0F;
        float green = (rgb >> 8 & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float d = max - min;
        float hue = 0.0F;

        if (d > 0.0F) {
            if (max == red) {
                hue = ((green - blue) / d) % 6.0F;
            } else if (max == green) {
                hue = (blue - red) / d + 2.0F;
            } else {
                hue = (red - green) / d + 4.0F;
            }

            hue /= 6.0F;

            if (hue < 0.0F) {
                hue += 1.0F;
            }
        }

        return new float[]{hue, max <= 0.0F ? 0.0F : d / max, max};
    }

    public static int hsvToRgb(float hue, float sat, float val) {
        float scaled = hue * 6.0F;
        int segment = Math.floorMod((int) Math.floor(scaled), 6);
        float f = scaled - (float) Math.floor(scaled);
        float p = val * (1.0F - sat);
        float q = val * (1.0F - f * sat);
        float t = val * (1.0F - (1.0F - f) * sat);
        float red;
        float green;
        float blue;

        switch (segment) {
            case 0 -> {
                red = val;
                green = t;
                blue = p;
            }
            case 1 -> {
                red = q;
                green = val;
                blue = p;
            }
            case 2 -> {
                red = p;
                green = val;
                blue = t;
            }
            case 3 -> {
                red = p;
                green = q;
                blue = val;
            }
            case 4 -> {
                red = t;
                green = p;
                blue = val;
            }
            default -> {
                red = val;
                green = p;
                blue = q;
            }
        }

        return 0xFF000000 | Math.round(red * 255.0F) << 16 | Math.round(green * 255.0F) << 8
            | Math.round(blue * 255.0F);
    }
}
