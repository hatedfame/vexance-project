package wtf.vexance.ui.clickgui.render;

import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class PanelRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public PanelRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawDim(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, RenderUtil.scaledWidth(),
            RenderUtil.scaledHeight(), 0.0F, Ui.withAlpha(Theme.dim(),
                Math.round(52.0F * region.alpha)));
    }

    public void drawPanel(Matrix4f matrix, ClickGuiRegion region) {
        float alpha = region.alpha;
        float radius = panelR * size;

        if (HudConfig.blurEnabled) {
            RenderUtil.drawBlur(matrix, region.x, region.y, region.width, region.height, radius,
                0.9F * HudConfig.blurStrength, alpha);
        }

        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            radius, Ui.withAlpha(Theme.panelBackground(), Math.round(243.0F * alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, radius, alpha);

        Ui.glyph(matrix, gui.logoFont, "A", region.x + 21.0F * size, region.y + 28.0F * size,
            14.0F * size, Ui.withAlpha(Theme.accent(), opaque(alpha)));

        RenderUtil.drawRoundedRect(matrix, region.x + radius, region.y + topbarHeight * size,
            region.width - radius * 2.0F, size, 0.0F,
            Ui.withAlpha(Theme.topbarBorder(), Math.round(150.0F * alpha)));
    }

    public void drawCategoryIcon(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean active = gui.page == pageModules && index == gui.activeCategory;
        float hover = style.hover((Object) region.owner);

        if (!active && hover > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                6.0F * size, Ui.withAlpha(Theme.navHoverBackground(),
                    Math.round(70.0F * hover * region.alpha)));
        }

        int tint = active ? Theme.accent() : Ui.mix(Theme.navIdle(), Theme.navHoverText(), hover);
        Ui.glyph(matrix, gui.iconFont, Modules.categories.get(index).icon,
            region.x + region.width / 2.0F, region.y + region.height / 2.0F, 11.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawRailLabel(Matrix4f matrix, ClickGuiRegion region) {
        float slide = gui.crumbAnim * 8.0F * gui.pageDir;
        float textAlpha = region.alpha * clamp01(1.0F - gui.crumbAnim);
        style.rtextCenter(matrix, (String) region.data, region.x + slide,
            region.y + region.height / 2.0F, 9.0F, style.ct(Theme.textColor(), textAlpha));
    }

    public void drawTopButton(Matrix4f matrix, ClickGuiRegion region) {
        float hover = style.hover(region.owner);
        int button = (Integer) region.data;
        int icon = button == 0 ? iconGear : button == 2 ? iconConfigs
            : button == 3 ? iconMusic : iconCosmetic;

        if (hover > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                8.0F * size, Ui.withAlpha(Theme.segmentHoverBackground(),
                    Math.round(160.0F * hover * region.alpha)));
        }

        int tint = Ui.mix(Theme.mutedColor(), Theme.textColor(), hover);
        Ui.glyph(matrix, gui.iconFont, glyph(icon), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 10.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawSearch(Matrix4f matrix, ClickGuiRegion region) {
        boolean focused = gui.focusType == focusSearch;
        boolean pointer = style.pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            8.0F * size, Ui.withAlpha(Theme.searchBackground(), opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 8.0F * size,
            focused ? region.alpha : region.alpha * (pointer ? 1.0F : 0.5F));

        if (focused) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, 8.0F * size,
                Theme.accent(), Math.round(150.0F * region.alpha));
        }

        Ui.glyph(matrix, gui.iconFont, glyph(iconSearch), region.x + region.width - 13.0F * size,
            region.y + region.height / 2.0F, 8.0F * size,
            Ui.withAlpha(Theme.searchIcon(), opaque(region.alpha)));

        String shown = gui.searchQuery.isEmpty() && !focused ? "поиск модулей…" : gui.searchQuery;
        int color = shown.isEmpty() ? Theme.searchPlaceholder() : Theme.searchText();
        style.rtextCenter(matrix, shown, region.x + 10.0F * size,
            region.y + region.height / 2.0F, 7.5F, style.ct(color, region.alpha));

        if (focused && blink()) {
            float textW = Ui.width(gui.textFont, shown, 7.5F * size);
            RenderUtil.drawRoundedRect(matrix,
                region.x + 10.0F * size + textW + 1.5F * size,
                region.y + region.height / 2.0F - 4.0F * size, 1.0F * size, 8.0F * size, 0.0F,
                Ui.withAlpha(Theme.searchText(), opaque(region.alpha)));
        }
    }
}
