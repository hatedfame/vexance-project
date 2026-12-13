package wtf.vexance.ui.clickgui.settings;

import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.ThemeStore;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ThemeGui {
    private static final float colorRowH = 20.0F;
    private static final float colorRowGap = 6.0F;
    private static final float buttonH = 26.0F;

    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;
    private final Setting accentSetting = Setting.color("Основной цвет", 0);
    private final Setting primarySetting = Setting.color("Примари цвет", 0);
    private final Setting textSetting = Setting.color("Цвет текста", 0);
    private final Setting mutedSetting = Setting.color("Цвет текста приглушённый", 0);
    private boolean editorOpen;

    public ThemeGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildThemeSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        int columns = 3;
        int rows = (Theme.themeCount + columns - 1) / columns;
        float chipW = (innerW - (columns - 1) * 6.0F) / columns;
        float chipH = 58.0F;
        float cardsHeight = rows * chipH + (rows - 1) * 6.0F;
        y = gui.settingsLayout.addSection("Тема", left, y, gridW, cardsHeight + 40.0F, alpha);

        for (int i = 0; i < Theme.themeCount; i++) {
            float chipX = left + 12.0F + (i % columns) * (chipW + 6.0F);
            float chipY = y + (i / columns) * (chipH + 6.0F);
            style.add(chipX, chipY, chipW, chipH, RegionType.themchip, null, i,
                alpha * edgeFade(chipY, chipH, topbarHeight, gui.panelH), true);
        }

        float editorTop = y + cardsHeight + 18.0F;
        float contentEnd = 4 * (colorRowH + colorRowGap) + 10.0F
            + buttonH + colorRowGap + buttonH + 10.0F;
        float editorHeight = 30.0F + contentEnd;
        float rowY = gui.settingsLayout.addSection("Редактор темы", left, editorTop, gridW,
            editorHeight, alpha);

        addColorRow(accentSetting, left, rowY, innerW, alpha);
        rowY += colorRowH + colorRowGap;
        addColorRow(primarySetting, left, rowY, innerW, alpha);
        rowY += colorRowH + colorRowGap;
        addColorRow(textSetting, left, rowY, innerW, alpha);
        rowY += colorRowH + colorRowGap;
        addColorRow(mutedSetting, left, rowY, innerW, alpha);
        rowY += colorRowH + colorRowGap + 10.0F;

        style.add(left + 12.0F, rowY, innerW - 88.0F, buttonH, RegionType.themerandom, null,
            null, alpha, true);
        style.add(left + 12.0F + innerW - 82.0F, rowY, 82.0F, buttonH, RegionType.themdelete,
            null, null, alpha, true);
        rowY += buttonH + colorRowGap;

        style.add(left + 12.0F, rowY, innerW - 88.0F, buttonH, RegionType.themename, null, null,
            alpha, true);
        style.add(left + 12.0F + innerW - 82.0F, rowY, 82.0F, buttonH, RegionType.themesave, null,
            null, alpha, true);

        return editorTop + editorHeight + 10.0F;
    }

    private void addColorRow(Setting setting, float left, float top, float innerW, float alpha) {
        style.add(left + 12.0F, top, innerW, colorRowH, RegionType.setrow, setting, null, alpha,
            true);
    }

    public void syncDraft(MinecraftClient client) {
        if (client == null || client.currentScreen != gui) {
            return;
        }

        boolean active = gui.page == pageSettings && gui.settingsTab == settingsTheme;

        if (!active) {
            editorOpen = false;
            Theme.draftActive = false;
            return;
        }

        if (!editorOpen) {
            editorOpen = true;
            Theme.beginDraft();
            refreshDraftSettings();
        }

        Setting editing = gui.pickerSetting;
        int editingSlot = slotOf(editing);

        if (editingSlot >= 0) {
            if (!Theme.draftActive) {
                Theme.beginDraft();
            }

            Theme.draftPalette[editingSlot] = editing.color & 0xFFFFFF;
            return;
        }

        if (editing != null) {
            return;
        }

        if (!Theme.draftActive) {
            Theme.syncDraftFromSelection();
        }

        accentSetting.color = Theme.draftPalette[Theme.accent] & 0xFFFFFF;
        primarySetting.color = Theme.draftPalette[Theme.navActiveBg] & 0xFFFFFF;
        textSetting.color = Theme.draftPalette[Theme.text] & 0xFFFFFF;
        mutedSetting.color = Theme.draftPalette[Theme.textMuted] & 0xFFFFFF;
        Theme.draftPalette[Theme.accent] = accentSetting.color & 0xFFFFFF;
        Theme.draftPalette[Theme.navActiveBg] = primarySetting.color & 0xFFFFFF;
        Theme.draftPalette[Theme.text] = textSetting.color & 0xFFFFFF;
        Theme.draftPalette[Theme.textMuted] = mutedSetting.color & 0xFFFFFF;
    }

    public void refreshDraftSettings() {
        accentSetting.color = Theme.draftPalette[Theme.accent] & 0xFFFFFF;
        primarySetting.color = Theme.draftPalette[Theme.navActiveBg] & 0xFFFFFF;
        textSetting.color = Theme.draftPalette[Theme.text] & 0xFFFFFF;
        mutedSetting.color = Theme.draftPalette[Theme.textMuted] & 0xFFFFFF;

        if (slotOf(gui.pickerSetting) >= 0) {
            gui.colorPicker.syncPicker();
        }
    }

    private int slotOf(Setting setting) {
        if (setting == accentSetting) {
            return Theme.accent;
        }

        if (setting == primarySetting) {
            return Theme.navActiveBg;
        }

        if (setting == textSetting) {
            return Theme.text;
        }

        if (setting == mutedSetting) {
            return Theme.textMuted;
        }

        return -1;
    }

    public void saveDraft() {
        String name = gui.themeNameBuffer.trim();

        if (name.isEmpty()) {
            return;
        }

        ThemeStore.save(name, Theme.draftPalette);
        int index = Theme.findTheme(name);

        if (index >= 0) {
            Theme.select(index);
        }

        gui.themeNameBuffer = "";
        gui.textField.unfocus();
    }

    public void drawRandomButton(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        int fill = Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(),
            pointer ? 1.0F : 0.0F);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, Ui.withAlpha(fill, opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            region.alpha * 0.35F);
        Ui.glyph(matrix, gui.iconFont, glyph(iconShuffle), region.x + 9.0F * size,
            region.y + region.height / 2.0F, 9.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        style.rtextCenter(matrix, "Рандомная тема", region.x + 22.0F * size,
            region.y + region.height / 2.0F, 7.5F,
            style.ct(pointer ? Theme.textColor() : Theme.mutedColor(), region.alpha));
    }

    public void drawNameBox(Matrix4f matrix, ClickGuiRegion region) {
        gui.textField.drawField(matrix, region.x, region.y, region.width, region.height,
            gui.themeNameBuffer, "Название темы...", gui.focusType == focusThemeName, region.alpha);
    }

    public void drawSaveButton(Matrix4f matrix, ClickGuiRegion region) {
        boolean pointer = style.pointer(region);
        int fill = Ui.withAlpha(Theme.accent(),
            Math.round((150.0F + 60.0F * (pointer ? 1.0F : 0.0F)) * region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        String label = "Сохранить";
        float textW = Ui.width(gui.textFont, label, 7.5F * size);
        style.rtextCenter(matrix, label, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.5F,
            Ui.withAlpha(0xFF0C0D12, opaque(region.alpha)));
    }

    public void drawDeleteButton(Matrix4f matrix, ClickGuiRegion region) {
        boolean removable = Theme.removable(Theme.index());
        boolean pointer = removable && style.pointer(region);
        float fade = removable ? 1.0F : 0.4F;
        int fill = Ui.withAlpha(Theme.danger(),
            Math.round((150.0F + 60.0F * (pointer ? 1.0F : 0.0F)) * region.alpha * fade));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        String label = "Удалить";
        float textW = Ui.width(gui.textFont, label, 7.5F * size);
        style.rtextCenter(matrix, label, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.5F,
            Ui.withAlpha(0xFF0C0D12, opaque(region.alpha)));
    }

    public void deleteSelected() {
        int index = Theme.index();

        if (!Theme.removable(index)) {
            return;
        }

        ThemeStore.delete(Theme.themeNames[index]);
        Theme.syncDraftFromSelection();
        refreshDraftSettings();
    }
}
