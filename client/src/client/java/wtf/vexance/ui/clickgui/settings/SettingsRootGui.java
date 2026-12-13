package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class SettingsRootGui {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public SettingsRootGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildSettingsRoot(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        int shelfCount = 6;

        for (int i = 0; i < shelfCount; i++) {
            style.add(left, y, gridW, 44.0F, RegionType.setshelf, null, i,
                alpha * edgeFade(y, 44.0F, topbarHeight, gui.panelH), true);
            y += 50.0F;
        }

        float styleTop = y;
        gui.settingsLayout.addSection("Стиль кликгуи", left, styleTop, gridW, 68.0F, alpha);
        float segW = (innerW - 6.0F) / 2.0F;

        for (int i = 0; i < 2; i++) {
            style.add(left + 12.0F + i * (segW + 6.0F), styleTop + 30.0F, segW, 26.0F,
                RegionType.styleseg, null, i,
                alpha * edgeFade(styleTop + 30.0F, 26.0F, topbarHeight, gui.panelH), true);
        }

        return styleTop + 68.0F + 10.0F;
    }
}
