package wtf.vexance.ui.clickgui.render;

import java.util.List;
import java.util.Locale;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.StevePreview;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.elements.SliderElement;
import wtf.vexance.ui.clickgui.elements.ToggleElement;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ModuleRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ModuleRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawPreview(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            cardR * size, Ui.withAlpha(Theme.cardBackground(), opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, cardR * size,
            region.alpha);

        float pad = 10.0F * size;
        StevePreview.pointer(gui.lastMouseX, gui.lastMouseY);
        StevePreview.request(region.x + pad, region.y + pad, region.width - pad * 2.0F,
            region.height - pad * 2.0F, region.alpha);
        RenderUtil.pushScissor(region.x, region.y, region.width, region.height);
        StevePreview.draw();
        RenderUtil.popScissor();
    }

    public void drawCard(Matrix4f matrix, ClickGuiRegion region) {
        Module module = (Module) region.owner;
        float hover = style.hover(module);
        float alpha = region.alpha;
        boolean expandedBody = module.expand > 0.02F && !module.settings.isEmpty();
        int fill = Ui.mix(expandedBody ? Theme.cardBackground() : Theme.cardDisabled(),
            Theme.cardHover(), hover * 0.7F);

        if (expandedBody) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, cardR * size,
                Theme.cardBorderHover(), Math.round(60.0F * alpha));
        } else {
            Ui.border(matrix, region.x, region.y, region.width, region.height, cardR * size,
                alpha * 0.7F);
        }

        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            cardR * size, Ui.withAlpha(fill, opaque(alpha)));

        if (hover > 0.01F) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, cardR * size,
                Theme.accent(), Math.round(46.0F * hover * alpha));
        }

        float chipW = module.bind != GLFW.GLFW_KEY_UNKNOWN || gui.bindingModule == module
            ? style.bindWidth(module) : 0.0F;
        float reserved = 78.0F + (chipW > 0.0F ? chipW + 6.0F : 0.0F);
        String title = style.fitTitle(gui.titleFont, module.name, 9.5F,
            (region.width - reserved * size) / size);
        style.rtitleCenter(matrix, title, region.x + 12.0F * size, region.y + 16.0F * size, 9.5F,
            style.ct(Theme.textColor(), alpha));

        if (!module.description.isEmpty()) {
            List<String> lines = style.wrapText(gui.textFont, module.description, 7.0F,
                style.descriptionWidth(module, region.width / size));
            int color = style.ct(Theme.mutedColor(), alpha * 0.9F);

            for (int index = 0; index < lines.size(); index++) {
                style.rtextCenter(matrix, lines.get(index), region.x + 12.0F * size,
                    region.y + (31.0F + index * 9.0F) * size, 7.0F, color);
            }
        }

        ToggleElement.drawSwitch(matrix, module.toggle, region.x + region.width - 40.0F * size,
            region.y + 16.0F * size, 28.0F * size, 16.0F * size, 12.0F * size, alpha);
    }

    public void drawGear(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        int tint = pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, gui.iconFont, glyph(iconGear), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 10.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawBindChip(Matrix4f matrix, ClickGuiRegion region) {
        Module module = (Module) region.owner;
        boolean waiting = gui.bindingModule == module;
        float alpha = region.alpha;
        String label = waiting ? "..." : bindLabel(module);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.height / 2.0F, Ui.withAlpha(Theme.segmentIdleBackground(), opaque(alpha)));

        if (waiting) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, region.height / 2.0F,
                Theme.accent(), Math.round(180.0F * alpha));
        } else {
            Ui.border(matrix, region.x, region.y, region.width, region.height,
                region.height / 2.0F, alpha * 0.5F);
        }

        float textW = Ui.width(gui.textFont, label, 6.5F * size);
        style.rtextCenter(matrix, label, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 6.5F,
            style.ct(waiting || module.bind != GLFW.GLFW_KEY_UNKNOWN ? Theme.bindKey()
                : Theme.mutedColor(), alpha));
    }

    public void drawCheckRow(Matrix4f matrix, ClickGuiRegion region) {
        Module module = (Module) region.owner;
        float alpha = region.alpha;

        style.rtextCenter(matrix, "Включено", region.x, region.y + region.height / 2.0F,
            7.5F, style.ct(Theme.textColor(), alpha));
        ToggleElement.drawSwitch(matrix, module.toggle, region.x + region.width - 24.0F * size,
            region.y + (region.height - 13.0F * size) / 2.0F, 24.0F * size, 13.0F * size,
            9.0F * size, alpha);
    }

    public void drawRelayRow(Matrix4f matrix, ClickGuiRegion region) {
        float alpha = region.alpha;
        String value = (String) region.data;
        float valueW = Ui.width(gui.textFont, value, 7.0F * size);

        style.rtextCenter(matrix, "Relay", region.x, region.y + region.height / 2.0F,
            7.0F, style.ct(Theme.mutedColor(), alpha));
        style.rtextCenter(matrix, value, region.x + region.width - valueW, region.y + region.height / 2.0F,
            7.0F, style.ct(Theme.mutedColor(), alpha * 0.9F));
    }

    public void drawSetRow(Matrix4f matrix, ClickGuiRegion region) {
        Setting setting = (Setting) region.owner;
        float alpha = region.alpha;

        switch (setting.type) {
            case MODES -> {
                style.rtextCenter(matrix, setting.name, region.x, region.y + 5.0F * size, 7.0F,
                    style.ct(Theme.mutedColor(), alpha * 0.9F));

                if (!setting.single) {
                    String counter = setting.selected.size() + "/" + setting.options.length;
                    float w = Ui.width(gui.textFont, counter, 6.5F * size);
                    style.rtextCenter(matrix, counter, region.x + region.width - w,
                        region.y + 5.0F * size, 6.5F, style.ct(Theme.accent(), alpha));
                }
            }
            case SLIDER -> {
                float fraction = clamp01((setting.number - setting.min)
                    / Math.max(0.001F, setting.max - setting.min));
                float shown;

                if (gui.heldSlider == region) {
                    shown = fraction;
                    gui.sliderAnims.put(setting, fraction);
                } else {
                    Float previous = gui.sliderAnims.get(setting);
                    shown = previous == null ? fraction
                        : Motion.damp(previous, fraction, 14.0F, gui.frameDelta);
                    gui.sliderAnims.put(setting, shown);
                }

                style.rtextCenter(matrix, setting.name, region.x, region.y + 5.0F * size, 7.0F,
                    style.ct(Theme.textColor(), alpha * 0.78F));
                String value = numberText(setting);
                float valueW = Ui.width(gui.textFont, value, 7.0F * size);
                style.rtextCenter(matrix, value, region.x + region.width - valueW,
                    region.y + 5.0F * size, 7.0F, style.ct(Theme.textColor(), alpha));

                boolean active = gui.heldSlider == region || style.pointer(region);
                slider(matrix, region.x, region.y, region.width, shown, alpha, active);
            }
            case RANGE -> {
                float span = Math.max(0.001F, setting.max - setting.min);
                float lowFraction = clamp01((setting.low - setting.min) / span);
                float highFraction = clamp01((setting.high - setting.min) / span);
                float lowShown;
                float highShown;
                float[] previous = gui.rangeAnims.get(setting);

                if (gui.heldSlider == region || previous == null) {
                    lowShown = lowFraction;
                    highShown = highFraction;
                } else {
                    lowShown = Motion.damp(previous[0], lowFraction, 14.0F, gui.frameDelta);
                    highShown = Motion.damp(previous[1], highFraction, 14.0F, gui.frameDelta);
                }

                gui.rangeAnims.put(setting, new float[]{lowShown, highShown});

                style.rtextCenter(matrix, setting.name, region.x, region.y + 5.0F * size, 7.0F,
                    style.ct(Theme.textColor(), alpha * 0.78F));
                String value = rangeText(setting);
                float valueW = Ui.width(gui.textFont, value, 7.0F * size);
                style.rtextCenter(matrix, value, region.x + region.width - valueW,
                    region.y + 5.0F * size, 7.0F, style.ct(Theme.textColor(), alpha));

                boolean lowActive;
                boolean highActive;

                if (gui.heldSlider == region) {
                    lowActive = !gui.heldRangeHigh;
                    highActive = gui.heldRangeHigh;
                } else {
                    boolean pointerHigh = SliderElement.isHighRangeHandle(region,
                        gui.lastMouseX);
                    lowActive = style.pointer(region) && !pointerHigh;
                    highActive = style.pointer(region) && pointerHigh;
                }

                rangeSlider(matrix, region.x, region.y, region.width, lowShown, highShown,
                    alpha, lowActive, highActive);
            }
            case CHECK -> {
                style.rtextCenter(matrix, setting.name, region.x, region.y + region.height / 2.0F,
                    7.0F, style.ct(Theme.mutedColor(), alpha));
                ToggleElement.drawSwitch(matrix, clampedChecked(setting),
                    region.x + region.width - 24.0F * size, region.y + 1.5F * size,
                    24.0F * size, 13.0F * size, 9.0F * size, alpha);
            }
            case TEXT -> {
                style.rtextCenter(matrix, setting.name, region.x, region.y + 5.0F * size, 7.0F,
                    style.ct(Theme.mutedColor(), alpha));

                if (setting.blockPicker) {
                    drawBlockButton(matrix, region, setting, alpha);
                } else {
                    gui.textField.drawField(matrix, region.x, region.y + 13.0F * size, region.width,
                        15.0F * size, setting.text, setting.placeholder, gui.focusType == focusText
                        && gui.focusSetting == setting, alpha);
                }
            }
            case COLOR -> {
                style.rtextCenter(matrix, setting.name, region.x, region.y + region.height / 2.0F,
                    7.0F, style.ct(Theme.mutedColor(), alpha));
                String hex = "#" + String.format(Locale.ROOT, "%06X", setting.color & 0xFFFFFF);
                float hexW = Ui.width(gui.textFont, hex, 7.0F * size);
                style.rtextCenter(matrix, hex, region.x + region.width - 16.0F * size - 8.0F * size
                    - hexW, region.y + region.height / 2.0F, 7.0F, style.ct(Theme.hexColor(), alpha));
                RenderUtil.drawRoundedRect(matrix, region.x + region.width - 16.0F * size,
                    region.y, 16.0F * size, 16.0F * size, 5.0F * size,
                    Ui.withAlpha(0xFF000000 | (setting.color & 0xFFFFFF), opaque(alpha)));
                Ui.ring(matrix, region.x + region.width - 16.0F * size, region.y,
                    16.0F * size, 16.0F * size, 5.0F * size, dotBorder, opaque(alpha));
            }
            case BIND -> {
                boolean waiting = gui.bindingSetting == setting;
                style.rtextCenter(matrix, setting.name, region.x,
                    region.y + region.height / 2.0F, 7.0F,
                    style.ct(Theme.mutedColor(), alpha));
                String label = waiting ? "..." : setting.bindLabel();
                float chipW = Math.max(34.0F * size,
                    Ui.width(gui.textFont, label, 6.5F * size) + 14.0F * size);
                float chipH = 16.0F * size;
                float chipX = region.x + region.width - chipW;
                float chipY = region.y + (region.height - chipH) / 2.0F;
                RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipW, chipH, chipH / 2.0F,
                    Ui.withAlpha(Theme.bindBackground(), opaque(alpha)));
                Ui.ring(matrix, chipX, chipY, chipW, chipH, chipH / 2.0F,
                    waiting ? Theme.accent() : Theme.bindBorder(),
                    Math.round((waiting ? 180.0F : 60.0F) * alpha));
                float labelW = Ui.width(gui.textFont, label, 6.5F * size);
                style.rtextCenter(matrix, label, chipX + (chipW - labelW) / 2.0F,
                    chipY + chipH / 2.0F, 6.5F,
                    style.ct(waiting ? Theme.accent() : Theme.bindKey(), alpha));
            }
        }
    }

    private void drawBlockButton(Matrix4f matrix, ClickGuiRegion region, Setting setting,
        float alpha) {
        float fieldY = region.y + 13.0F * size;
        float fieldH = 15.0F * size;
        boolean pointer = style.pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, fieldY, region.width, fieldH, 5.0F * size,
            Ui.withAlpha(pointer ? Theme.segmentHoverBackground() : Theme.boxBackground(),
            opaque(alpha)));
        Ui.border(matrix, region.x, fieldY, region.width, fieldH, 5.0F * size,
            alpha * (pointer ? 1.0F : 0.5F));
        String label = blockCount(setting) + " блоков · выбрать";
        style.rtextCenter(matrix, style.fitTitle(gui.textFont, label, 7.0F,
            (region.width - 12.0F * size) / size), region.x + 6.0F * size,
            fieldY + fieldH / 2.0F, 7.0F,
            style.ct(pointer ? Theme.textColor() : Theme.mutedColor(), alpha));
    }

    private int blockCount(Setting setting) {
        int count = 0;

        for (String entry : setting.text.split(",")) {
            if (!entry.trim().isEmpty()) {
                count++;
            }
        }

        return count;
    }

    public void drawEmpty(Matrix4f matrix, ClickGuiRegion region) {
        style.rtextCenter(matrix, "Ничего не нашлось", region.x, region.y + region.height / 2.0F,
            8.0F, style.ct(Theme.mutedColor(), region.alpha * 0.7F));
    }

    public float clampedChecked(Setting setting) {
        float progress = setting.anim;
        return progress < 0.03F ? 0.0F : progress;
    }
}
