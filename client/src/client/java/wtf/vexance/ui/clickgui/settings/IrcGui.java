package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.modules.Module;
import wtf.vexance.modules.impl.player.Irc;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class IrcGui {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public IrcGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildIrcSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        Module module = Modules.irc;
        float pad = 12.0F;
        float contentW = innerW;
        float enabledHeight = 32.0F;
        float relayHeight = 32.0F;
        float checksHeight = checksHeight(contentW);
        float bodyHeight = enabledHeight + 12.0F + checksHeight + 8.0F + relayHeight;
        float sectionHeight = 30.0F + bodyHeight + 12.0F;
        float contentX = left + pad;

        float bodyY = gui.settingsLayout.addSection("IRC", left, y, gridW, sectionHeight, alpha);
        style.add(contentX, bodyY, contentW, enabledHeight, RegionType.checkrow, module, null,
            alpha, true);

        float checksY = bodyY + enabledHeight + 12.0F;
        gui.modulesLayout.addSettingRows(module, contentX, checksY, contentW, alpha);

        float relayY = checksY + checksHeight + 8.0F;
        style.add(contentX, relayY, contentW, relayHeight, RegionType.relayrow, null, Irc.relayUrl,
            alpha, true);

        return y + sectionHeight + 10.0F;
    }

    private float checksHeight(float width) {
        boolean paired = width >= 300.0F;
        return paired ? 28.0F : 84.0F;
    }
}
