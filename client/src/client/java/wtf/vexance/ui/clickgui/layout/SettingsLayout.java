package wtf.vexance.ui.clickgui.layout;

import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class SettingsLayout {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public SettingsLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildSettings(float alpha) {
        float left = colLeft;
        float gridW = contentRight - colLeft;
        float viewport = gui.panelH - topbarHeight;
        float baseY = topbarHeight - gui.scrolls[2];

        gui.maxScrolls[2] = 0.0F;
        float start = baseY;
        float pad = 12.0F;
        float innerW = gridW - pad * 2.0F;
        float reveal = clamp01((1.0F - gui.itemAnim) / 0.55F);
        alpha *= clamp01(reveal * 1.2F);
        left += (1.0F - reveal) * 34.0F * gui.pageDir;
        float y = baseY + (1.0F - reveal) * 10.0F;

        if (gui.settingsTab != settingsRoot) {
            style.add(left + pad, y, innerW, 26.0F, RegionType.setback, null, null, alpha, true);
            y += 34.0F;
        }

        switch (gui.settingsTab) {
            case settingsBlur -> y = gui.blurGui.buildBlurSettings(left, gridW, innerW, y, start, alpha);
            case settingsTheme -> y = gui.themeGui.buildThemeSettings(left, gridW, innerW, y, start, alpha);
            case settingsHud -> y = gui.hudGui.buildHudSettings(left, gridW, innerW, y, start, alpha);
            case settingsFonts -> y = gui.fontsGui.buildFontSettings(left, gridW, innerW, y, start, alpha);
            case settingsBaritone -> y = gui.baritoneGui.buildBaritoneSettings(left, gridW, innerW, y,
                start, alpha);
            case settingsIrc -> y = gui.ircGui.buildIrcSettings(left, gridW, innerW, y, start, alpha);
            default -> y = gui.settingsRootGui.buildSettingsRoot(left, gridW, innerW, y, start, alpha);
        }

        gui.maxScrolls[2] = Math.max(0.0F, (y - start) - viewport);
        gui.scrollbarElement.scrollbar(left + gridW - 5.0F, 2, topbarHeight, gui.panelH, viewport, alpha);
    }

    public float addSection(String title, float left, float top, float gridW, float height,
        float alpha) {
        float pad = 12.0F;
        style.add(left, top, gridW, height, RegionType.section, null, null, alpha, true);
        style.add(left + pad, top + pad, gridW - pad * 2.0F, 10.0F, RegionType.sectitle, null, title,
            alpha * 0.9F, true);
        return top + pad + 18.0F;
    }
}
