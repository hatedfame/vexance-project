package wtf.vexance.ui.clickgui.elements;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ColorPickerElement {
    private final ClickGuiModernScreen gui;

    public ColorPickerElement(ClickGuiModernScreen gui) {
        this.gui = gui;
    }

    public void openPicker(Setting setting) {
        gui.pickerSetting = setting;
        syncPicker();
        gui.textField.unfocus();
    }

    public void closePicker() {
        if (gui.pickerSetting != null) {
            gui.themeGui.syncDraft(MinecraftClient.getInstance());
        }

        gui.pickerSetting = null;
        gui.heldPickerSv = null;
        gui.heldPickerHue = null;
    }

    public void syncPicker() {
        if (gui.pickerSetting == null) {
            return;
        }

        float[] hsv = rgbToHsv(gui.pickerSetting.color);
        gui.pickerHue = hsv[0];
        gui.pickerSat = hsv[1];
        gui.pickerVal = Math.max(hsv[2], 0.04F);
        gui.hexBuffer = String.format(Locale.ROOT, "%06X", gui.pickerSetting.color & 0xFFFFFF);
    }

    public void applyPickerSv(ClickGuiRegion region, double mouseX, double mouseY) {
        gui.pickerSat = clamp01((float) ((mouseX - region.x) / region.width));
        gui.pickerVal = 1.0F - clamp01((float) ((mouseY - region.y) / region.height));

        if (gui.pickerSetting != null) {
            gui.pickerSetting.color = hsvToRgb(gui.pickerHue, gui.pickerSat, gui.pickerVal) & 0xFFFFFF;
            gui.hexBuffer = String.format(Locale.ROOT, "%06X", gui.pickerSetting.color);
        }
    }

    public void applyPickerHue(ClickGuiRegion region, double mouseX) {
        gui.pickerHue = clamp01((float) ((mouseX - region.x) / region.width));

        if (gui.pickerSetting != null) {
            gui.pickerSetting.color = hsvToRgb(gui.pickerHue, gui.pickerSat, gui.pickerVal) & 0xFFFFFF;
            gui.hexBuffer = String.format(Locale.ROOT, "%06X", gui.pickerSetting.color);
        }
    }

    public void copyHex() {
        if (gui.pickerSetting == null) {
            return;
        }

        String hex = "#" + String.format(Locale.ROOT, "%06X", gui.pickerSetting.color & 0xFFFFFF);
        MinecraftClient.getInstance().keyboard.setClipboard(hex);
    }
}
