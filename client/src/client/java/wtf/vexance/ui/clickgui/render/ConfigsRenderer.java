package wtf.vexance.ui.clickgui.render;

import org.joml.Matrix4f;
import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ConfigsRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ConfigsRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawImportBox(Matrix4f matrix, ClickGuiRegion region) {
        gui.textField.drawField(matrix, region.x, region.y, region.width, region.height, gui.importBuffer,
            "Код друга: vexance-…", gui.focusType == focusImport, region.alpha);
    }

    public void drawActivate(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        String name = "Активировать";
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, Ui.withAlpha(Theme.accent(), Math.round((150.0F + 60.0F * (pointer
            ? 1.0F : 0.0F)) * region.alpha)));
        float textW = Ui.width(gui.textFont, name, 7.5F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.5F, Ui.withAlpha(0xFF0C0D12, opaque(region.alpha)));
    }

    public void drawNameBox(Matrix4f matrix, ClickGuiRegion region) {
        gui.textField.drawField(matrix, region.x, region.y, region.width, region.height, gui.nameBuffer,
            "Название...", gui.focusType == focusName, region.alpha);
    }

    public void drawConfigRow(Matrix4f matrix, ClickGuiRegion region) {
        CloudConfigEntry entry = (CloudConfigEntry) region.owner;
        boolean selected = gui.configsSelected == entry;
        boolean pointer = style.pointer(region);
        int fill = selected ? Theme.navActiveBackground()
            : Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(),
            pointer ? 1.0F : 0.0F);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, Ui.withAlpha(fill, opaque(region.alpha)));
        String name = style.fitTitle(gui.textFont, entry.name, 8.5F, (region.width - 110.0F * size) / size);
        style.rtextCenter(matrix, name, region.x + 9.0F * size, region.y + region.height / 2.0F,
            8.5F, style.ct(entry.autoload ? Theme.accent() : Theme.textColor(), region.alpha));
        String code = entry.code.isEmpty() ? "" : entry.code;
        float codeW = Ui.width(gui.textFont, code, 7.0F * size);
        style.rtextCenter(matrix, code, region.x + region.width - codeW - 24.0F * size,
            region.y + region.height / 2.0F, 7.0F, style.ct(Theme.mutedColor(), region.alpha));

        if (entry.sealed || entry.locked) {
            Ui.glyph(matrix, gui.iconFont, glyph(iconLock), region.x + region.width - 12.0F * size,
                region.y + region.height / 2.0F, 8.5F * size,
                Ui.withAlpha(entry.sealed ? Theme.accent() : Theme.mutedColor(),
                opaque(region.alpha)));
        }

        if (entry.autoload) {
            Ui.glyph(matrix, gui.iconFont, glyph(iconConfigAuto), region.x + region.width - codeW
                - 40.0F * size, region.y + region.height / 2.0F, 8.0F * size,
                Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }
    }

    public void drawStatus(Matrix4f matrix, ClickGuiRegion region) {
        if (gui.configsStatus.isEmpty()) {
            return;
        }

        style.rtextCenter(matrix, gui.configsStatus, region.x, region.y + region.height / 2.0F, 7.5F,
            style.ct(Theme.mutedColor(), region.alpha));
    }
}
