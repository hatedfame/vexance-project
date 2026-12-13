package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.config.HudConfig;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class HudGui {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public HudGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildHudSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        y = gui.settingsLayout.addSection("Стиль худ-элементов", left, y, gridW, 68.0F, alpha);
        float cardW = (innerW - 6.0F * (HudConfig.hudStyleNames.length - 1))
            / HudConfig.hudStyleNames.length;

        for (int i = 0; i < HudConfig.hudStyleNames.length; i++) {
            style.add(left + 12.0F + i * (cardW + 6.0F), y, cardW, 26.0F, RegionType.hudcard, null, i,
                alpha * edgeFade(y, 26.0F, topbarHeight, gui.panelH), true);
        }

        y += 26.0F + 10.0F;

        float previewTop = y;
        float previewH = 150.0F;
        style.add(left, previewTop, gridW, previewH, RegionType.hudpreview, null, null, alpha, true);
        y = previewTop + previewH + 10.0F;

        return y;
    }
}
