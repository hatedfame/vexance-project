package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class BlurGui {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public BlurGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildBlurSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        int columns = 4;
        int rows = (shaderNames.length + columns - 1) / columns;
        float blurW = (innerW - (columns - 1) * 7.0F) / columns;
        float cardH = 54.0F;
        float cardsHeight = rows * cardH + (rows - 1) * 7.0F;
        float sectionHeight = 30.0F + cardsHeight + 6.0F + 4.0F * 28.0F + 10.0F;
        y = gui.settingsLayout.addSection("Блюр", left, y, gridW, sectionHeight, alpha);

        for (int i = 0; i < shaderNames.length; i++) {
            float cardX = left + 12.0F + (i % columns) * (blurW + 7.0F);
            float cardY = y + (i / columns) * (cardH + 7.0F);
            style.add(cardX, cardY, blurW, cardH, RegionType.blurcard, null, i,
                alpha * edgeFade(cardY, cardH, topbarHeight, gui.panelH), true);
        }

        y += cardsHeight + 6.0F;

        for (int i = 0; i < 4; i++) {
            style.add(left + 12.0F, y, innerW, 24.0F, RegionType.bslider, null, i,
                alpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);
            y += 28.0F;
        }

        return y + 10.0F;
    }
}
