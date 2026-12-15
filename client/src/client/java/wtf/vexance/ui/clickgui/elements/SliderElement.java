package wtf.vexance.ui.clickgui.elements;

import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class SliderElement {
    private SliderElement() {
    }

    public static void applySettingSlider(ClickGuiRegion region, double mouseX) {
        Setting setting = (Setting) region.owner;

        if (!sliderAvailable(region, setting)) {
            return;
        }

        setting.number = snappedSliderValue(region, setting, mouseX);
    }

    public static void applySettingRange(ClickGuiRegion region, double mouseX,
        boolean highHandle) {
        Setting setting = (Setting) region.owner;

        if (!sliderAvailable(region, setting)) {
            return;
        }

        float value = snappedSliderValue(region, setting, mouseX);
        boolean aligned = setting.low == setting.high;

        if (highHandle) {
            if (aligned && value < setting.low) {
                setting.low = value;
                setting.high = value;
            } else {
                setting.high = clamp(value, setting.low, setting.max);
            }
        } else if (aligned && value > setting.high) {
            setting.low = value;
            setting.high = value;
        } else {
            setting.low = clamp(value, setting.min, setting.high);
        }

        setting.normalizeRange();
    }

    public static boolean isHighRangeHandle(ClickGuiRegion region, double mouseX) {
        Setting setting = (Setting) region.owner;

        if (!sliderAvailable(region, setting)) {
            return false;
        }

        float value = snappedSliderValue(region, setting, mouseX);

        if (setting.low == setting.high) {
            return value >= setting.low;
        }

        return Math.abs(value - setting.high) < Math.abs(value - setting.low);
    }

    private static boolean sliderAvailable(ClickGuiRegion region, Setting setting) {
        return setting.max - setting.min > 0.0F && region.width > 9.0F * size;
    }

    private static float snappedSliderValue(ClickGuiRegion region, Setting setting,
        double mouseX) {
        float span = setting.max - setting.min;
        float knob = 11.0F * size;
        float fraction = clamp01((float) ((mouseX - region.x - knob / 2.0F)
            / (region.width - knob)));
        float steps = Math.max(1.0F, Math.round(span / Math.max(0.001F, setting.step)));
        return clamp(setting.min + Math.round(fraction * steps) * (span / steps),
            setting.min, setting.max);
    }

    public static void applyBlurSlider(ClickGuiRegion region, double mouseX) {
        float fraction = clamp01((float) ((mouseX - region.x) / region.width));
        int index = (Integer) region.data;

        switch (index) {
            case 0 -> HudConfig.blurStrength = Math.round(fraction * 30.0F) * 0.05F;
            case 1 -> HudConfig.blurSaturation = Math.round(fraction * 100.0F) * 0.01F;
            case 2 -> HudConfig.blurDarken = Math.round(fraction * 100.0F) * 0.01F;
            case 3 -> HudConfig.cornerSmoothing = Math.round(fraction * 100.0F) * 0.01F;
        }
    }
}
