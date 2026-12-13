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
        float span = setting.max - setting.min;

        if (span <= 0.0F || region.width <= 9.0F * size) {
            return;
        }

        float knob = 11.0F * size;
        float fraction = clamp01((float) ((mouseX - region.x - knob / 2.0F)
            / (region.width - knob)));
        float steps = Math.max(1.0F, Math.round(span / Math.max(0.001F, setting.step)));
        setting.number = clamp(setting.min + Math.round(fraction * steps) * (span / steps),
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
