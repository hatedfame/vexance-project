package wtf.vexance.ui.clickgui.layout;

import java.util.List;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.EspConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ModulesLayout {
    private static final float moduleTopInset = 8.0F;

    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ModulesLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildModules(float alpha) {
        if (gui.activeCategory == Modules.espCategory) {
            buildEsp(alpha);
            return;
        }

        List<Module> visible = Modules.visible(gui.activeCategory, gui.searchQuery);

        float y = topbarHeight + moduleTopInset - gui.scrolls[0];
        int order = 0;
        float[] cursors = new float[3];

        for (int i = 0; i < visible.size(); i++) {
            Module module = visible.get(i);
            int column = i % 3;
            float height = cardHeight(module, colW - 24.0F);
            order = addCard(module, colLeft + column * (colW + colGap), y + cursors[column],
                colW, alpha, order, true, 0.0F);
            cursors[column] += height + 8.0F;
        }

        float bottom = Math.max(cursors[0], Math.max(cursors[1], cursors[2]));
        gui.maxScrolls[0] = Math.max(0.0F, topbarHeight + moduleTopInset + bottom + 6.0F
            - gui.panelH);
        gui.maxScrolls[1] = 0.0F;

        if (visible.isEmpty()) {
            style.add(colLeft, topbarHeight + 40.0F, contentRight - colLeft, 20.0F,
                RegionType.empty, null, null, alpha, true);
        }

        gui.scrollbarElement.scrollbar(contentRight - 5.0F, 0, topbarHeight, gui.panelH,
            gui.panelH - topbarHeight, alpha);
    }


    public void buildEsp(float alpha) {
        Module esp = Modules.esp;
        float viewport = gui.panelH - topbarHeight;
        float y = topbarHeight + moduleTopInset - gui.scrolls[0];
        float width = colW;
        float espHeight = cardHeight(esp, width - 24.0F);
        float nametagHeight = cardHeight(Modules.nametag, width - 24.0F);
        float chamsHeight = cardHeight(Modules.chams, width - 24.0F);

        float targetsHeight = 56.0F;
        float targetsTop = y + espHeight + nametagHeight + chamsHeight + 24.0F;
        gui.maxScrolls[0] = Math.max(0.0F, topbarHeight + moduleTopInset + espHeight
            + nametagHeight + chamsHeight + 24.0F + targetsHeight + 6.0F - gui.panelH);
        gui.maxScrolls[1] = 0.0F;
        addCard(esp, colLeft, y, width, alpha, 0, true, 0.0F);
        addCard(Modules.nametag, colLeft, y + espHeight + 8.0F, width, alpha, 1, true, 0.0F);
        addCard(Modules.chams, colLeft, y + espHeight + nametagHeight + 16.0F, width, alpha, 2,
            true, 0.0F);
        gui.settingsLayout.addSection("Цели", colLeft, targetsTop, width, targetsHeight, alpha);
        float chipWidth = (width - 32.0F) / EspConfig.targetNames.length;
        float chipTop = targetsTop + 34.0F;

        for (int index = 0; index < EspConfig.targetNames.length; index++) {
            style.add(colLeft + 12.0F + index * (chipWidth + 4.0F), chipTop, chipWidth, 16.0F,
                RegionType.esptarget, null, EspConfig.targetNames[index], alpha, true);
        }

        gui.scrollbarElement.scrollbar(colLeft + width - 5.0F, 0, topbarHeight, gui.panelH, viewport, alpha);
        style.add(colRight, topbarHeight, contentRight - colRight, viewport - 8.0F, RegionType.preview,
            null, null, alpha, true);
    }

    public int addCard(Module module, float x, float y, float w, float alpha, int order,
        boolean allowGear, float stretch) {
        float rowW = w - 24.0F;
        float total = Math.max(cardHeight(module, rowW), stretch);
        float revealTime = clamp01((1.0F - gui.itemAnim - order * 0.032F) / 0.42F);
        float reveal = Motion.easeOutBack(revealTime);
        float settle = Motion.easeOutCubic(revealTime);
        float cardAlpha = alpha * clamp01(reveal * 1.35F);
        float hover = Motion.smoothstep(style.hover(module));
        float cardX = x + (1.0F - settle) * 40.0F * gui.pageDir
            - (reveal - settle) * 10.0F * gui.pageDir;
        float cardY = y + (1.0F - settle) * 9.0F - (reveal - settle) * 4.0F
            - hover * 2.5F;
        boolean pointer = cardAlpha > 0.01F && inside(gui.lastMouseX, gui.lastMouseY, gui.panelX + cardX * size,
            gui.panelY + cardY * size, w * size, total * size);
        style.trackHover(module, pointer);

        if (cardAlpha > 0.01F) {
            style.add(cardX, cardY, w, total, RegionType.card, module, null, cardAlpha, true);

            if (allowGear && !module.settings.isEmpty()) {
                style.add(cardX + w - 62.0F, cardY + 14.0F, 20.0F, 20.0F, RegionType.gear, module, null,
                    cardAlpha, true);
            }

            boolean waiting = gui.bindingModule == module;

            if (module.bind != GLFW.GLFW_KEY_UNKNOWN || waiting) {
                float chipW = style.bindWidth(module);
                style.add(cardX + w - 66.0F - chipW, cardY + 17.0F, chipW, 14.0F, RegionType.bindchip,
                    module, null, cardAlpha, true);
            }

            if (module.expand > 0.01F) {
                float header = style.headerHeight(module, w);
                addSettingRows(module, cardX + 12.0F, cardY + header, rowW,
                    cardAlpha * module.expand);
            }
        }

        return order + 1;
    }

    public void addSettingRows(Module module, float x, float y, float w, float alpha) {
        if (module.settings.isEmpty() || alpha < 0.01F) {
            return;
        }

        boolean paired = w >= 300.0F;
        float columnW = paired ? (w - 12.0F) / 2.0F : w;
        float[] cursors = {y, y};

        for (Setting setting : module.settings) {
            if (!setting.isVisible()) {
                continue;
            }

            int column = paired && cursors[1] < cursors[0] ? 1 : 0;
            float h = rowHeight(setting, columnW);
            float rx = x + (column == 1 ? columnW + 12.0F : 0.0F);
            style.add(rx, cursors[column], columnW, h, RegionType.setrow, setting, module, alpha, true);

            if (setting.type == Setting.Type.MODES) {
                float cx = 0.0F;
                float cy = 16.0F;

                for (String option : setting.options) {
                    String label = setting.soundPicker ? wtf.vexance.sound.VexanceSounds.label(option) : option;
                    float chipW = Math.min(13.0F + style.dw(label, 7.0F), columnW);

                    if (cx > 0.0F && cx + chipW > columnW) {
                        cx = 0.0F;
                        cy += 18.0F;
                    }

                    style.add(rx + cx, cursors[column] + cy, chipW, 14.0F, RegionType.modechip,
                        setting, option, alpha, true);
                    cx += chipW + 4.0F;
                }
            }

            cursors[column] += h + 12.0F;
        }
    }

    public float cardHeight(Module module, float rowW) {
        float header = style.headerHeight(module, rowW + 24.0F);
        float collapsed = Math.max(cardH, header - 8.0F);

        if (module.settings.isEmpty() || module.expand < 0.02F) {
            return collapsed;
        }

        boolean paired = rowW >= 300.0F;
        float columnW = paired ? (rowW - 12.0F) / 2.0F : rowW;
        float[] cursors = {0.0F, 0.0F};

        for (Setting setting : module.settings) {
            if (!setting.isVisible()) {
                continue;
            }

            int column = paired && cursors[1] < cursors[0] ? 1 : 0;
            cursors[column] += rowHeight(setting, columnW) + 12.0F;
        }

        float total = Math.max(collapsed, header + 2.0F + Math.max(cursors[0], cursors[1]));
        return collapsed + (total - collapsed) * clamp01(module.expand);
    }

    public float rowHeight(Setting setting, float w) {
        return switch (setting.type) {
            case MODES -> 12.0F + 18.0F * modeLines(setting, w);
            case SLIDER, RANGE -> 26.0F;
            case CHECK -> 16.0F;
            case TEXT -> 32.0F;
            case COLOR -> 16.0F;
            case BIND -> 16.0F;
        };
    }

    public int modeLines(Setting setting, float w) {
        int lines = 1;
        float cx = 0.0F;

        for (String option : setting.options) {
            String label = setting.soundPicker ? wtf.vexance.sound.VexanceSounds.label(option) : option;
            float chipW = Math.min(13.0F + style.dw(label, 7.0F), w);

            if (cx > 0.0F && cx + chipW > w) {
                lines++;
                cx = 0.0F;
            }

            cx += chipW + 4.0F;
        }

        return lines;
    }
}
