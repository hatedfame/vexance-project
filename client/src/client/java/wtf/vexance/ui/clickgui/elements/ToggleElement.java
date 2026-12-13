package wtf.vexance.ui.clickgui.elements;

import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ToggleElement {
    private ToggleElement() {
    }

    public static void drawSwitch(Matrix4f matrix, float progress, float x, float y, float width,
        float height, float knob, float alpha) {
        float radius = height / 2.0F;
        int track = Ui.mix(Theme.toggleRest(), Theme.accent(), progress);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(track, opaque(alpha)));
        float inset = (height - knob) / 2.0F;
        float knobX = x + inset + (width - 2.0F * inset - knob) * clamp01(progress);
        RenderUtil.drawRoundedRect(matrix, knobX, y + inset, knob, knob, knob / 2.0F,
            Ui.withAlpha(0xF8F9FF, opaque(alpha)));
    }
}
