package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.render.fonts.Fonts;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class FontsGui {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public FontsGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildFontSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        int columns = 2;
        int rows = (Fonts.choices.length + columns - 1) / columns;
        float cardW = (innerW - (columns - 1) * 6.0F) / columns;
        float cardsHeight = rows * 52.0F + (rows - 1) * 6.0F;
        float sectionHeight = 30.0F + cardsHeight + 10.0F;
        y = gui.settingsLayout.addSection("Шрифты", left, y, gridW, sectionHeight, alpha);

        for (int i = 0; i < Fonts.choices.length; i++) {
            float cardX = left + 12.0F + (i % columns) * (cardW + 6.0F);
            float cardY = y + (i / columns) * 58.0F;
            style.add(cardX, cardY, cardW, 52.0F, RegionType.fontcard, null, i,
                alpha * edgeFade(cardY, 52.0F, topbarHeight, gui.panelH), true);
        }

        return y + cardsHeight + 10.0F;
    }
}
