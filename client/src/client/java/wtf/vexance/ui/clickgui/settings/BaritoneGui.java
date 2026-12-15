package wtf.vexance.ui.clickgui.settings;

import wtf.vexance.modules.Setting;
import wtf.vexance.pathfinder.BaritoneTweaks;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class BaritoneGui {
    private static final float rowGap = 12.0F;

    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public BaritoneGui(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public float buildBaritoneSettings(float left, float gridW, float innerW, float y, float start,
        float alpha) {
        y = buildSection("Профиль", left, gridW, innerW, y, alpha, BaritoneTweaks.profile);
        y = buildSection("Камера", left, gridW, innerW, y, alpha, BaritoneTweaks.smoothCamera,
            BaritoneTweaks.cameraSpeed, BaritoneTweaks.jitter, BaritoneTweaks.jitterPower);
        y = buildSection("Движение", left, gridW, innerW, y, alpha, BaritoneTweaks.sprint,
            BaritoneTweaks.sprintWater, BaritoneTweaks.parkour, BaritoneTweaks.antiCheat);
        y = buildSection("Опасности", left, gridW, innerW, y, alpha, BaritoneTweaks.avoidMobs,
            BaritoneTweaks.avoidRadius, BaritoneTweaks.avoidPower, BaritoneTweaks.attackMobs);
        return buildSection("Ломание", left, gridW, innerW, y, alpha, BaritoneTweaks.breakOnWalk,
            BaritoneTweaks.breakRhythm, BaritoneTweaks.multiBreak,
            BaritoneTweaks.multiBreakRadius, BaritoneTweaks.multiBreakLimit);
    }

    private float buildSection(String title, float left, float gridW, float innerW, float y,
        float alpha, Setting... rows) {
        float rowsHeight = 0.0F;

        for (Setting row : rows) {
            rowsHeight += rowHeight(row);
        }

        rowsHeight += rowGap * (rows.length - 1);
        float sectionHeight = 30.0F + rowsHeight + 10.0F;
        y = gui.settingsLayout.addSection(title, left, y, gridW, sectionHeight, alpha);

        for (int i = 0; i < rows.length; i++) {
            Setting row = rows[i];
            float height = rowHeight(row);
            style.add(left + 12.0F, y, innerW, height, RegionType.setrow, row, null,
                alpha * edgeFade(y, height, topbarHeight, gui.panelH), true);
            y += height;

            if (i < rows.length - 1) {
                y += rowGap;
            }
        }

        return y + 10.0F;
    }

    private static float rowHeight(Setting setting) {
        return setting.type == Setting.Type.SLIDER || setting.type == Setting.Type.RANGE
            ? 26.0F : 16.0F;
    }
}
