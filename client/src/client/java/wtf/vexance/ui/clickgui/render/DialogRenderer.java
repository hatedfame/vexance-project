package wtf.vexance.ui.clickgui.render;

import java.util.Locale;
import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.shape.ShapePipeline;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import wtf.vexance.ui.clickgui.elements.BlockPickerElement;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class DialogRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public DialogRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawShareBackground(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, gui.panelX, gui.panelY, gui.panelW * size, gui.panelH * size,
            panelR * size, Ui.withAlpha(0xFF0A0B10, Math.round(120.0F * region.alpha)));
    }

    public void drawShareBox(Matrix4f matrix, ClickGuiRegion region) {
        Ui.border(matrix, region.x, region.y, region.width, region.height, 10.0F * size,
            region.alpha);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            10.0F * size, Ui.withAlpha(Theme.panelBackground(), opaque(region.alpha)));
        style.rtitleCenter(matrix, "Шерить конфиг", region.x + 16.0F * size, region.y + 20.0F * size,
            9.5F, style.ct(Theme.textColor(), region.alpha));
        String name = gui.configsSelected == null ? "" : gui.configsSelected.name;
        style.rtextCenter(matrix, style.fitTitle(gui.textFont, name, 7.0F, (region.width - 32.0F * size) / size),
            region.x + 16.0F * size, region.y + 34.0F * size, 7.0F,
            style.ct(Theme.mutedColor(), region.alpha));
        style.rtextCenter(matrix, "Защитный конфиг открывается только по соли.", region.x + 16.0F * size,
            region.y + 54.0F * size, 7.0F, style.ct(Theme.mutedColor(), region.alpha * 0.8F));
    }

    public void drawShareAction(Matrix4f matrix, ClickGuiRegion region) {
        int action = (Integer) region.data;

        if (action == 2) {
            boolean pointer = style.pointer(region);
            int tint = pointer ? Theme.textColor() : Theme.mutedColor();
            Ui.glyph(matrix, gui.iconFont, glyph(iconClose), region.x + region.width / 2.0F,
                region.y + region.height / 2.0F, 9.0F * size,
                Ui.withAlpha(tint, opaque(region.alpha)));
            return;
        }

        boolean pointer = style.pointer(region);
        boolean protect = action == 0;
        int fill = protect ? Ui.withAlpha(Theme.accent(), Math.round((160.0F
            + 60.0F * (pointer ? 1.0F : 0.0F)) * region.alpha))
            : Ui.withAlpha(Theme.segmentIdleBackground(), opaque(region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        String name = protect ? "Защитить" : "Просто шарить";
        float textW = Ui.width(gui.textFont, name, 7.5F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.5F,
            Ui.withAlpha(protect ? 0xFF0C0D12 : Theme.textColor(), opaque(region.alpha)));
    }

    public void drawPickerBackground(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, gui.panelX, gui.panelY, gui.panelW * size, gui.panelH * size,
            panelR * size, Ui.withAlpha(0xFF0A0B10, Math.round(130.0F * region.alpha)));
    }

    public void drawPickerBox(Matrix4f matrix, ClickGuiRegion region) {
        Ui.border(matrix, region.x, region.y, region.width, region.height, 12.0F * size,
            region.alpha);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            12.0F * size, Ui.withAlpha(Theme.panelBackground(), opaque(region.alpha)));
        style.rtitleCenter(matrix, "Цвет", region.x + 14.0F * size, region.y + 16.0F * size, 9.0F,
            style.ct(Theme.textColor(), region.alpha));
    }

    public void drawPickerClose(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        int tint = pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, gui.iconFont, glyph(iconClose), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 8.5F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawPickerSv(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.pickerSetting == null) {
            return;
        }

        int slices = 64;
        float sliceW = region.width / slices;

        for (int i = 0; i < slices; i++) {
            float sat = (i + 0.5F) / slices;
            int top = hsvToRgb(gui.pickerHue, sat, 1.0F);
            int bottom = hsvToRgb(gui.pickerHue, sat, 0.0F);
            RenderUtil.drawRoundedGradient(matrix, region.x + i * sliceW, region.y,
                sliceW + 0.4F, region.height, 0.0F, top, bottom);
        }

        ShapePipeline.outline(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, 1.0F * size, Ui.withAlpha(dotBorder, opaque(region.alpha)));

        drawPickerMarker(matrix, region, region.x + gui.pickerSat * region.width,
            region.y + (1.0F - gui.pickerVal) * region.height);
    }

    public void drawPickerHue(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.pickerSetting == null) {
            return;
        }

        int slices = 72;
        float sliceW = region.width / slices;
        float radius = 5.0F * size;

        for (int i = 0; i < slices; i++) {
            int color = hsvToRgb((i + 0.5F) / slices, 1.0F, 1.0F);
            RenderUtil.drawRoundedRect(matrix, region.x + i * sliceW, region.y,
                sliceW + 0.4F, region.height,
                i == 0 || i == slices - 1 ? radius : 0.0F, color);
        }

        ShapePipeline.outline(matrix, region.x, region.y, region.width, region.height,
            radius, 1.0F * size, Ui.withAlpha(dotBorder, opaque(region.alpha)));

        drawPickerMarker(matrix, region, region.x + gui.pickerHue * region.width,
            region.y + region.height / 2.0F);
    }

    private void drawPickerMarker(Matrix4f matrix, ClickGuiRegion region, float x, float y) {
        float radius = 6.0F * size;
        float cx = clamp(x, region.x + radius, region.x + region.width - radius);
        float cy = clamp(y, region.y + radius, region.y + region.height - radius);
        RenderUtil.drawRing(matrix, cx, cy, radius + 1.2F * size, 1.0F * size,
            Ui.withAlpha(0xFF0C0D12, Math.round(140.0F * region.alpha)));
        RenderUtil.drawRing(matrix, cx, cy, radius, 1.3F * size,
            Ui.withAlpha(0xFFFFFFFF, opaque(region.alpha)));
    }

    public void drawPickerPreset(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.pickerSetting == null) {
            return;
        }

        int color = colorPresets[(Integer) region.data];
        boolean selected = (gui.pickerSetting.color & 0xFFFFFF) == color;
        float radius = region.height / 2.0F;
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            radius, Ui.withAlpha(0xFF000000 | color, opaque(region.alpha)));
        Ui.ring(matrix, region.x, region.y, region.width, region.height, radius, dotBorder,
            opaque(region.alpha));

        if (selected) {
            Ui.ring(matrix, region.x - size, region.y - size, region.width + 2.0F * size,
                region.height + 2.0F * size, radius + size, Theme.accent(),
                Math.round(200.0F * region.alpha));
        }
    }

    public void drawPickerHex(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.pickerSetting == null) {
            return;
        }

        boolean focused = gui.focusType == focusHex && gui.focusSetting == gui.pickerSetting;
        gui.textField.drawField(matrix, region.x, region.y, region.width, region.height,
            focused ? gui.hexBuffer : String.format(Locale.ROOT, "#%06X", gui.pickerSetting.color
            & 0xFFFFFF), "#hex", focused, region.alpha);
    }

    public void drawPickerCopy(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.pickerSetting == null) {
            return;
        }

        boolean pointer = style.pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            5.0F * size, Ui.withAlpha(pointer ? Theme.segmentHoverBackground()
            : Theme.segmentIdleBackground(), opaque(region.alpha)));
        String name = "Копировать";
        float textW = Ui.width(gui.textFont, name, 6.5F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 6.5F,
            style.ct(pointer ? Theme.textColor() : Theme.mutedColor(), region.alpha));
    }

    public void drawBlockBackground(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, gui.panelX, gui.panelY, gui.panelW * size, gui.panelH * size,
            panelR * size, Ui.withAlpha(0xFF0A0B10, Math.round(130.0F * region.alpha)));
    }

    public void drawBlockBox(Matrix4f matrix, ClickGuiRegion region) {
        Ui.border(matrix, region.x, region.y, region.width, region.height, 12.0F * size,
            region.alpha);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            12.0F * size, Ui.withAlpha(Theme.panelBackground(), opaque(region.alpha)));
        style.rtitleCenter(matrix, "Выбор блоков", region.x + 14.0F * size,
            region.y + 17.0F * size, 9.5F, style.ct(Theme.textColor(), region.alpha));
        String hint = "Выбрано: " + selectedCount();
        style.rtextCenter(matrix, hint, region.x + region.width - 14.0F * size
            - Ui.width(gui.textFont, hint, 7.0F * size), region.y + 17.0F * size, 7.0F,
            style.ct(Theme.mutedColor(), region.alpha));
    }

    public void drawBlockClose(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        int tint = pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, gui.iconFont, glyph(iconClose), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 9.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawBlockSearch(Matrix4f matrix, ClickGuiRegion region) {
        boolean focused = gui.focusType == focusBlockSearch;
        gui.textField.drawField(matrix, region.x, region.y, region.width, region.height,
            gui.blockPicker.query(), "Поиск по названию или id...", focused, region.alpha);
    }

    public void drawBlockClear(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            5.0F * size, Ui.withAlpha(pointer ? Theme.segmentHoverBackground()
            : Theme.segmentIdleBackground(), opaque(region.alpha)));
        String name = "Сброс";
        float textW = Ui.width(gui.textFont, name, 6.5F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 6.5F,
            style.ct(pointer ? Theme.textColor() : Theme.mutedColor(), region.alpha));
    }

    public void drawBlockRow(Matrix4f matrix, ClickGuiRegion region) {
        BlockPickerElement.BlockEntry entry = (BlockPickerElement.BlockEntry) region.owner;
        boolean pointer = style.pointer(region);
        boolean selected = gui.blockPicker.selected(entry.id());
        int fill = selected ? Theme.accent()
            : pointer ? Theme.segmentHoverBackground() : Theme.segmentIdleBackground();
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            4.0F * size, Ui.withAlpha(fill, selected ? Math.round(150.0F * region.alpha)
            : opaque(region.alpha)));

        int textColor = selected ? 0xFF0C0D12 : Theme.textColor();
        String name = style.fitTitle(gui.textFont, entry.name(), 7.0F,
            (region.width - 34.0F * size) / size);
        style.rtextCenter(matrix, name, region.x + 23.0F * size,
            region.y + region.height / 2.0F, 7.0F, Ui.withAlpha(textColor, opaque(region.alpha)));

        if (selected) {
            RenderUtil.drawCircle(matrix, region.x + region.width - 12.0F * size,
                region.y + region.height / 2.0F, 3.0F * size,
                Ui.withAlpha(textColor, opaque(region.alpha)));
        }
    }

    public void drawBlockDone(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, Ui.withAlpha(pointer ? Theme.accent() : Theme.segmentIdleBackground(),
            opaque(region.alpha)));
        String name = "Готово";
        float textW = Ui.width(gui.textFont, name, 7.5F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.5F,
            Ui.withAlpha(pointer ? 0xFF0C0D12 : Theme.textColor(), opaque(region.alpha)));
    }

    private int selectedCount() {
        String value = gui.blockPicker.openSettingText();
        int count = 0;

        for (String entry : value.split(",")) {
            if (!entry.trim().isEmpty()) {
                count++;
            }
        }

        return count;
    }
}
