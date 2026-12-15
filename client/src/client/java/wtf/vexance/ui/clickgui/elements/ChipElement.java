package wtf.vexance.ui.clickgui.elements;

import org.joml.Matrix4f;
import wtf.vexance.config.EspConfig;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.cosmetica.Cosmetica;
import wtf.vexance.render.hud.media.TrackLibrary;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ChipElement {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ChipElement(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawModeChip(Matrix4f matrix, ClickGuiRegion region) {
        Setting setting = (Setting) region.owner;
        String option = (String) region.data;
        String label = setting.soundPicker ? wtf.vexance.sound.VexanceSounds.label(option) : option;
        drawSelectableChip(matrix, region, setting.selected.contains(option), label,
            System.identityHashCode(setting) + ":" + option);
    }

    public void drawEspTargetChip(Matrix4f matrix, ClickGuiRegion region) {
        String target = (String) region.data;
        drawSelectableChip(matrix, region, EspConfig.targets.contains(target), target,
            "esptarget:" + target);
    }

    private void drawSelectableChip(Matrix4f matrix, ClickGuiRegion region, boolean selected,
        String label, String key) {
        boolean pointer = style.pointer(region);
        float anim = gui.chipAnims.compute(key, (k, current) -> {
            float target = selected ? 1.0F : 0.0F;
            return current == null ? target
                : Motion.damp(current, target, 11.0F, gui.frameDelta);
        });
        int idle = pointer ? Theme.segmentHoverBackground() : Theme.segmentIdleBackground();
        int fill = Ui.mix(idle, Ui.mix(Theme.cardDisabled(), Theme.accent(), 0.16F), anim);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.height / 2.0F, Ui.withAlpha(fill, opaque(region.alpha)));

        if (anim > 0.01F) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height,
                region.height / 2.0F, Theme.accent(), Math.round(170.0F * anim * region.alpha));
        }

        wtf.vexance.render.Warnings.checkContrast("chip",
            Ui.mix(Theme.mutedColor(), Theme.accent(), anim), fill);
        float textW = Ui.width(gui.textFont, label, 7.0F * size);
        style.rtextCenter(matrix, label, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 7.0F,
            style.ct(Ui.mix(Theme.mutedColor(), Theme.accent(), anim), region.alpha));
    }

    public void drawThemeChip(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean selected = HudConfig.uiTheme == index;
        float select = gui.chipAnims.compute("themchip" + index, (key, current) -> {
            float target = selected ? 1.0F : 0.0F;
            return current == null ? target
                : Motion.damp(current, target, 11.0F, gui.frameDelta);
        });
        float hover = style.trackHover("themchip" + index, style.pointer(region));
        int accent = Theme.accentOf(index);
        int alpha = opaque(region.alpha);
        float radius = 8.0F * size;

        if (select > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x - 1.5F * size, region.y - 1.5F * size,
                region.width + 3.0F * size, region.height + 3.0F * size, radius + 1.5F * size,
                Ui.withAlpha(accent, Math.round(185.0F * select * region.alpha)));
        }

        int base = Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(), hover);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            radius, Ui.withAlpha(base, alpha));
        RenderUtil.drawRoundedGradient(matrix, region.x + size, region.y + size,
            region.width - 2.0F * size, region.height - 2.0F * size, radius - size,
            Ui.withAlpha(accent, Math.round((24.0F + 32.0F * select) * region.alpha)),
            Ui.withAlpha(accent, Math.round(4.0F * region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, radius,
            region.alpha * (0.35F + 0.65F * select));

        float tile = 18.0F * size;
        float tileX = region.x + 8.0F * size;
        float tileY = region.y + 8.0F * size;
        RenderUtil.drawRoundedRect(matrix, tileX, tileY, tile, tile, 5.0F * size,
            Ui.withAlpha(accent, Math.round(36.0F * region.alpha)));
        Ui.glyph(matrix, gui.iconFont, glyph(iconGear), tileX + tile / 2.0F,
            tileY + tile / 2.0F, 10.0F * size, Ui.withAlpha(accent, alpha));

        float nameSize = 8.5F * size;
        Ui.text(matrix, gui.textFont, Theme.themeNames[index],
            tileX + tile + 7.0F * size,
            Ui.textTop(gui.textFont, tileY + tile / 2.0F, nameSize), nameSize,
            Ui.withAlpha(Ui.mix(Theme.mutedColor(), Theme.textColor(), 0.35F + 0.65F * select),
                alpha));

        float pillW = 21.0F * size;
        float pillH = 11.0F * size;
        float pillX = region.x + region.width - pillW - 9.0F * size;
        float pillY = tileY + (tile - pillH) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, pillX, pillY, pillW, pillH, pillH / 2.0F,
            Ui.withAlpha(accent, Math.round((42.0F + 38.0F * select) * region.alpha)));
        float knobSize = pillH - 3.0F * size;
        RenderUtil.drawCircle(matrix, pillX + pillW - knobSize / 2.0F - 1.5F * size,
            pillY + pillH / 2.0F, knobSize / 2.0F, Ui.withAlpha(accent, alpha));

        float trackX = region.x + 9.0F * size;
        float trackW = region.width - 18.0F * size;
        float trackY = region.y + region.height - 15.0F * size;
        float trackH = 2.6F * size;
        RenderUtil.drawRoundedRect(matrix, trackX, trackY, trackW, trackH, trackH / 2.0F,
            Ui.withAlpha(Theme.trackRest(), alpha));
        RenderUtil.drawRoundedRect(matrix, trackX, trackY, trackW * 0.58F, trackH,
            trackH / 2.0F, Ui.withAlpha(accent, alpha));
        float knob = 7.0F * size;
        RenderUtil.drawCircle(matrix, trackX + trackW * 0.58F, trackY + trackH / 2.0F,
            knob / 2.0F, Ui.withAlpha(0xFFF8F9FF, alpha));
    }

    public void drawStyleSeg(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean selected = index == 0;
        boolean pointer = style.pointer(region);
        int fill = selected ? Ui.withAlpha(Theme.accent(), Math.round(52.0F * region.alpha))
            : Ui.withAlpha(pointer ? Theme.segmentHoverBackground()
            : Theme.segmentIdleBackground(), opaque(region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            selected ? region.alpha : region.alpha * 0.35F);
        String name = index == 0 ? "новая (эта)" : "старая";
        float textW = Ui.width(gui.textFont, name, 8.0F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 8.0F,
            style.ct(selected ? Theme.accent() : Theme.mutedColor(), region.alpha));
    }

    public void drawHudCard(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean selected = HudConfig.hudStyle == index;
        float hover = style.trackHover("hudcard" + index, style.pointer(region));
        int fill = selected ? Ui.withAlpha(Theme.accent(), Math.round(52.0F * region.alpha))
            : Ui.withAlpha(hover > 0.01F
                ? Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(), hover)
                : Theme.segmentIdleBackground(), opaque(region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            selected ? region.alpha : region.alpha * 0.35F);
        String name = HudConfig.hudStyleNames[index];
        float textW = Ui.width(gui.textFont, name, 8.0F * size);
        style.rtextCenter(matrix, name, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 8.0F,
            style.ct(selected ? Theme.accent() : Theme.mutedColor(), region.alpha));
    }

    public void drawConfigChip(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean pointer = style.pointer(region);
        int[] icons = {iconConfigLoad, iconConfigSave, iconConfigAuto, iconConfigShare,
            iconConfigTrash};
        String[] names = {"Загрузить", "Сохранить", "Авто", "Шерить", "Удалить"};
        int fill = Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(),
            pointer ? 1.0F : 0.0F);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, Ui.withAlpha(fill, opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            region.alpha * 0.35F);
        int tint = index == 4 ? Theme.accent() : pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, gui.iconFont, glyph(icons[index]), region.x + 9.0F * size,
            region.y + region.height / 2.0F, 9.0F * size, Ui.withAlpha(tint, opaque(region.alpha)));
        style.rtextCenter(matrix, names[index], region.x + 21.0F * size, region.y + region.height / 2.0F,
            7.0F, style.ct(pointer ? Theme.textColor() : Theme.mutedColor(), region.alpha));
    }

    public void drawTrackChip(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean on = index == 0 ? TrackLibrary.repeat() : TrackLibrary.shuffle();
        boolean pointer = style.pointer(region);
        String label = index == 0 ? "Повтор" : "Рандом";
        int icon = index == 0 ? iconRepeat : iconShuffle;
        int fill = on ? Ui.mix(Theme.cardDisabled(), Theme.accent(), 0.2F)
            : pointer ? Theme.navHoverBackground() : Theme.cardDisabled();
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.height / 2.0F, Ui.withAlpha(fill, opaque(region.alpha)));

        if (on) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height,
                region.height / 2.0F, Theme.accent(), Math.round(160.0F * region.alpha));
        }

        float centerY = region.y + region.height / 2.0F;
        int tint = on ? Theme.accent() : pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, gui.iconFont, glyph(icon), region.x + 14.0F * size, centerY, 10.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
        style.rtextCenter(matrix, label, region.x + 24.0F * size, centerY, 8.0F,
            style.ct(on ? Theme.accent() : tint, region.alpha));
    }

    public void drawCosmChip(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean on = Cosmetica.attachments[index].equals(gui.cosmeticType);
        boolean pointer = style.pointer(region);
        int fill = on ? Ui.mix(Theme.cardDisabled(), Theme.accent(), 0.2F)
            : pointer ? Theme.navHoverBackground() : Theme.cardDisabled();
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.height / 2.0F, Ui.withAlpha(fill, opaque(region.alpha)));

        if (on) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height,
                region.height / 2.0F, Theme.accent(), Math.round(160.0F * region.alpha));
        }

        String label = Cosmetica.attachmentNames[index];
        int tint = on ? Theme.accent() : pointer ? Theme.textColor() : Theme.mutedColor();
        float textW = Ui.width(gui.textFont, label, 8.0F);
        style.rtextCenter(matrix, label, region.x + (region.width - textW) / 2.0F,
            region.y + region.height / 2.0F, 8.0F, style.ct(tint, region.alpha));
    }
}
