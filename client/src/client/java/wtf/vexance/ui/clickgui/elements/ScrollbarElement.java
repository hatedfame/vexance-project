package wtf.vexance.ui.clickgui.elements;

import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ScrollbarElement {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ScrollbarElement(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void scrollbar(float x, int slot, float top, float bottom, float viewport,
        float alpha) {
        if (gui.maxScrolls[slot] <= 0.0F || viewport <= 0.0F) {
            return;
        }

        float height = bottom - top;
        float thumb = Math.max(24.0F, height * viewport / (viewport + gui.maxScrolls[slot]));
        float travel = Math.max(1.0F, height - thumb);
        float progress = clamp(gui.scrolls[slot] / gui.maxScrolls[slot], 0.0F, 1.0F);
        style.add(x, top + travel * progress, 2.0F, thumb, RegionType.scrollbar, null, null,
            alpha * 0.6F, false);
    }

    public int scrollSlot(double mouseX, double mouseY) {
        if (gui.page == pageModules) {
            if (inside(mouseX, mouseY, gui.panelX + colLeft * size, gui.panelY + topbarHeight * size,
                (contentRight - colLeft) * size, (gui.panelH - topbarHeight) * size)) {
                return 0;
            }

            return -1;
        }

        if (inside(mouseX, mouseY, gui.panelX + colLeft * size, gui.panelY + topbarHeight * size,
            (contentRight - colLeft) * size, (gui.panelH - topbarHeight) * size)) {
            return gui.page == pageSettings ? 2 : gui.page == pageTracks ? 1
                : gui.page == pageCosmetics ? 4 : 3;
        }

        return -1;
    }

    public void drawScrollbarRegion(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.width / 2.0F, Ui.withAlpha(Theme.scrollbarColor(), opaque(region.alpha)));
    }
}
