package wtf.vexance.ui.clickgui.layout;

import wtf.vexance.render.RenderUtil;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import wtf.vexance.ui.clickgui.elements.BlockPickerElement;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class DialogLayout {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public DialogLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildShareDialog(float alpha) {
        float dialogAlpha = alpha * gui.shareAnim;
        style.add(-gui.panelX / size, -gui.panelY / size, RenderUtil.scaledWidth() / size,
            RenderUtil.scaledHeight() / size, RegionType.sharebg, null, null, dialogAlpha * 0.9F,
            false);

        float boxW = 240.0F;
        float boxH = 116.0F;
        float boxX = (gui.panelW - boxW) / 2.0F;
        float boxY = (gui.panelH - boxH) / 2.0F;
        style.add(boxX, boxY, boxW, boxH, RegionType.sharebox, null, null, dialogAlpha, false);
        style.add(boxX + boxW - 28.0F, boxY + 8.0F, 20.0F, 20.0F, RegionType.shareact, null, 2,
            dialogAlpha, false);

        float buttonW = (boxW - 32.0F - 10.0F) / 2.0F;
        style.add(boxX + 16.0F, boxY + boxH - 40.0F, buttonW, 24.0F, RegionType.shareact, null, 0,
            dialogAlpha, false);
        style.add(boxX + 16.0F + buttonW + 10.0F, boxY + boxH - 40.0F, buttonW, 24.0F,
            RegionType.shareact, null, 1, dialogAlpha, false);
    }

    public void buildPicker(float alpha) {
        float dialogAlpha = alpha * gui.pickerAnim;
        style.add(-gui.panelX / size, -gui.panelY / size, RenderUtil.scaledWidth() / size,
            RenderUtil.scaledHeight() / size, RegionType.pickerbg, null, null, dialogAlpha, false);

        float boxW = 224.0F;
        float boxH = 204.0F;
        float boxX = (gui.panelW - boxW) / 2.0F;
        float boxY = (gui.panelH - boxH) / 2.0F;
        style.add(boxX, boxY, boxW, boxH, RegionType.pickerbox, null, null, dialogAlpha, false);
        style.add(boxX + boxW - 26.0F, boxY + 8.0F, 20.0F, 20.0F, RegionType.pickerclose, null, null,
            dialogAlpha, false);
        style.add(boxX + 14.0F, boxY + 30.0F, 196.0F, 96.0F, RegionType.pickersv, null, null,
            dialogAlpha, false);
        style.add(boxX + 14.0F, boxY + 136.0F, 196.0F, 10.0F, RegionType.pickerhue, null, null,
            dialogAlpha, false);

        for (int i = 0; i < colorPresets.length; i++) {
            style.add(boxX + 28.0F + i * 22.0F, boxY + 158.0F, 14.0F, 14.0F, RegionType.pickerpreset,
                null, i, dialogAlpha, false);
        }

        style.add(boxX + 14.0F, boxY + 182.0F, 120.0F, 18.0F, RegionType.pickerhex, null, null,
            dialogAlpha, false);
        style.add(boxX + 142.0F, boxY + 182.0F, 68.0F, 18.0F, RegionType.pickercopy, null, null,
            dialogAlpha, false);
    }

    public void buildBlockPicker(float alpha) {
        float dialogAlpha = alpha * gui.blockPickerAnim;
        style.add(-gui.panelX / size, -gui.panelY / size, RenderUtil.scaledWidth() / size,
            RenderUtil.scaledHeight() / size, RegionType.blockbg, null, null, dialogAlpha, false);

        float boxW = 320.0F;
        float boxH = 360.0F;
        float boxX = (gui.panelW - boxW) / 2.0F;
        float boxY = (gui.panelH - boxH) / 2.0F;
        style.add(boxX, boxY, boxW, boxH, RegionType.blockbox, null, null, dialogAlpha, false);
        style.add(boxX + boxW - 28.0F, boxY + 8.0F, 20.0F, 20.0F, RegionType.blockclose, null, null,
            dialogAlpha, false);
        style.add(boxX + 14.0F, boxY + 30.0F, 226.0F, 20.0F, RegionType.blocksearch, null, null,
            dialogAlpha, false);
        style.add(boxX + 246.0F, boxY + 30.0F, 60.0F, 20.0F, RegionType.blockclear, null, null,
            dialogAlpha, false);

        float listTop = boxY + 58.0F;
        float scroll = gui.blockPicker.scroll();
        int first = Math.max(0, (int) (scroll / BlockPickerElement.rowHeight) - 1);
        int last = Math.min(gui.blockPicker.results().size(),
            first + (int) (BlockPickerElement.listHeight / BlockPickerElement.rowHeight) + 2);

        for (int index = first; index < last; index++) {
            float rowY = listTop + index * BlockPickerElement.rowHeight - scroll;

            if (rowY + BlockPickerElement.rowHeight < listTop
                || rowY > listTop + BlockPickerElement.listHeight) {
                continue;
            }

            style.add(boxX + 14.0F, rowY, 292.0F, BlockPickerElement.rowHeight,
                RegionType.blockrow, gui.blockPicker.results().get(index), index, dialogAlpha,
                false);
        }

        style.add(boxX + 14.0F, boxY + 322.0F, 292.0F, 24.0F, RegionType.blockdone, null, null,
            dialogAlpha, false);
    }
}
