package wtf.vexance.ui.clickgui.render;

import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.cosmetica.CosmeticArt;
import wtf.vexance.render.cosmetica.Cosmetica;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class CosmeticsRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public CosmeticsRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawCosmSearch(Matrix4f matrix, ClickGuiRegion region) {
        boolean focused = gui.focusType == focusCosmetic;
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

        String shown = gui.cosmeticQuery.isEmpty() && !focused ? "Найти косметику..." : gui.cosmeticQuery;
        int color = shown.isEmpty() ? Theme.searchPlaceholder() : Theme.searchText();
        style.rtextCenter(matrix, shown, region.x + 10.0F * size, region.y + region.height / 2.0F,
            7.5F, style.ct(color, region.alpha));

        if (focused) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(System.nanoTime() * 1.0E-9 * 5.7);
            float caret = region.x + 10.0F * size + Ui.width(gui.textFont, shown, 7.5F * size);
            RenderUtil.drawRoundedRect(matrix, caret, region.y + region.height / 2.0F - 5.5F * size,
                size, 11.0F * size, 0.0F,
                Ui.withAlpha(Theme.accent(), Math.round(opaque(region.alpha) * (0.45F + 0.55F * pulse))));
        }

        if (!gui.cosmeticStatus.isEmpty()) {
            int statusColor = gui.cosmeticError ? 0xFFFF8080 : Theme.mutedColor();
            float statusW = Ui.width(gui.textFont, gui.cosmeticStatus, 7.5F * size);
            style.rtextCenter(matrix, gui.cosmeticStatus, region.x + region.width - statusW - 22.0F * size,
                region.y + region.height / 2.0F, 7.5F, style.ct(statusColor, region.alpha));
        }
    }

    public void drawCosmRow(Matrix4f matrix, ClickGuiRegion region) {
        Cosmetica.Cosmetic cosmetic = (Cosmetica.Cosmetic) region.owner;
        boolean wornState = (Integer) region.data == 1;
        float alpha = region.alpha;
        boolean pointer = style.pointer(region);

        Ui.border(matrix, region.x, region.y, region.width, region.height, 6.0F * size,
            wornState ? region.alpha : region.alpha * (pointer ? 0.9F : 0.5F));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, Ui.withAlpha(pointer ? Theme.navHoverBackground() : Theme.cardDisabled(),
            opaque(alpha)));

        if (wornState) {
            RenderUtil.drawRoundedRect(matrix, region.x + 2.0F * size, region.y + 5.0F * size,
                2.0F * size, region.height - 10.0F * size, size,
                Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float tile = region.height - 6.0F * size;

        if (!CosmeticArt.draw(matrix, cosmetic.id(), region.x + 3.0F * size,
            region.y + 3.0F * size, tile, 5.0F * size, opaque(alpha))) {
            RenderUtil.drawRoundedRect(matrix, region.x + 3.0F * size, region.y + 3.0F * size,
                tile, tile, 5.0F * size, Ui.withAlpha(Theme.accent(), Math.round(38.0F * alpha)));
            Ui.glyph(matrix, gui.iconFont, glyph(iconCosmetic),
                region.x + 3.0F * size + tile / 2.0F, region.y + region.height / 2.0F,
                9.0F * size, Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float textX = region.x + 36.0F * size;
        float textMax = region.width - 100.0F * size;
        style.rtextCenter(matrix, style.fitTitle(gui.textFont, cosmetic.name(), 8.5F, textMax / size),
            textX, region.y + 13.0F * size, 8.5F,
            style.ct(wornState ? Theme.accent() : Theme.textColor(), alpha));

        String type = attachmentName(cosmetic.attachment());
        style.rtextCenter(matrix, type, textX, region.y + 25.0F * size, 7.0F,
            style.ct(Theme.mutedColor(), alpha * 0.85F));

        boolean busy = gui.cosmeticBusy.contains(cosmetic.id());
        int wearTint = busy ? Theme.accent() : wornState ? Theme.accent()
            : pointer ? Theme.mutedColor() : Theme.cardBorder();
        Ui.glyph(matrix, gui.iconFont, glyph(busy ? iconLoader : iconCosmetic),
            region.x + region.width - 39.0F * size, region.y + region.height / 2.0F,
            9.0F * size, Ui.withAlpha(wearTint, opaque(alpha)));

        if (pointer && !wornState) {
            Ui.glyph(matrix, gui.iconFont, glyph(iconConfigTrash),
                region.x + region.width - 13.0F * size, region.y + region.height / 2.0F,
                8.0F * size, Ui.withAlpha(Theme.mutedColor(), opaque(alpha * 0.9F)));
        }
    }

    public String attachmentName(String attachment) {
        for (int i = 0; i < Cosmetica.attachments.length; i++) {
            if (Cosmetica.attachments[i].equals(attachment)) {
                return Cosmetica.attachmentNames[i];
            }
        }

        return attachment;
    }
}
