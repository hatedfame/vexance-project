package wtf.vexance.ui.clickgui.render;

import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.hud.media.SoundCloud;
import wtf.vexance.render.hud.media.TrackArt;
import wtf.vexance.render.hud.media.TrackLibrary;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class TracksRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public TracksRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawTrackSearch(Matrix4f matrix, ClickGuiRegion region) {
        boolean focused = gui.focusType == focusTrack;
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

        String shown = gui.trackQuery.isEmpty() && !focused ? "Найти трек..." : gui.trackQuery;
        int color = shown.isEmpty() ? Theme.searchPlaceholder() : Theme.searchText();
        style.rtextCenter(matrix, shown, region.x + 10.0F * size, region.y + region.height / 2.0F,
            7.5F, style.ct(color, region.alpha));

        if (focused && blink()) {
            float caret = region.x + 10.0F * size + Ui.width(gui.textFont, shown, 7.5F * size);
            RenderUtil.drawRoundedRect(matrix, caret, region.y + region.height / 2.0F - 5.5F * size,
                size, 11.0F * size, 0.0F, Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }

        if (!gui.trackStatus.isEmpty()) {
            int statusColor = gui.trackError ? 0xFFFF8080 : Theme.mutedColor();
            float statusW = Ui.width(gui.textFont, gui.trackStatus, 7.5F * size);
            style.rtextCenter(matrix, gui.trackStatus, region.x + region.width - statusW - 22.0F * size,
                region.y + region.height / 2.0F, 7.5F, style.ct(statusColor, region.alpha));
        }
    }

    public void drawTrackControl(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        TrackLibrary.Status state = TrackLibrary.status();
        SoundCloud.Track current = TrackLibrary.current();
        boolean usable = index == 1 ? current != null
            : current != null && TrackLibrary.queueSize() > 0;
        boolean pointer = style.pointer(region) && usable;

        if (pointer) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                6.0F * size, Ui.withAlpha(Theme.navHoverBackground(),
                Math.round(120.0F * region.alpha)));
        }

        int tint = usable ? (pointer ? Theme.textColor() : Theme.mutedColor())
            : Ui.mix(Theme.mutedColor(), Theme.boxBackground(), 0.55F);
        int icon = switch (index) {
            case 0 -> iconSkipBack;
            case 1 -> state == TrackLibrary.Status.playing ? iconPause
                : state == TrackLibrary.Status.loading ? iconLoader : iconPlay;
            default -> iconSkipNext;
        };

        if (index == 1 && state == TrackLibrary.Status.loading) {
            tint = Theme.accent();
        }

        Ui.glyph(matrix, gui.iconFont, glyph(icon), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 11.0F * size, Ui.withAlpha(tint, opaque(region.alpha)));
    }

    public void drawTrackLabel(Matrix4f matrix, ClickGuiRegion region) {
        style.rtextCenter(matrix, (String) region.data, region.x, region.y + region.height / 2.0F,
            8.5F, style.ct(Theme.textColor(), region.alpha * 0.9F));
    }

    public void drawTrackHint(Matrix4f matrix, ClickGuiRegion region) {
        style.rtextCenter(matrix, (String) region.data, region.x, region.y + region.height / 2.0F,
            8.0F, style.ct(Theme.mutedColor(), region.alpha * 0.8F));
    }

    public void drawTrackRow(Matrix4f matrix, ClickGuiRegion region) {
        SoundCloud.Track track = (SoundCloud.Track) region.owner;
        float alpha = region.alpha;
        SoundCloud.Track current = TrackLibrary.current();
        boolean active = current != null && current.id() == track.id();
        boolean playing = active && TrackLibrary.status() == TrackLibrary.Status.playing;
        boolean pointer = style.pointer(region);

        Ui.border(matrix, region.x, region.y, region.width, region.height, 6.0F * size,
            active ? region.alpha : region.alpha * (pointer ? 0.9F : 0.5F));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, Ui.withAlpha(pointer ? Theme.navHoverBackground() : Theme.cardDisabled(),
            opaque(alpha)));

        if (active) {
            RenderUtil.drawRoundedRect(matrix, region.x + 2.0F * size, region.y + 5.0F * size,
                2.0F * size, region.height - 10.0F * size, size,
                Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float tile = region.height - 6.0F * size;

        if (!TrackArt.draw(matrix, track, region.x + 3.0F * size, region.y + 3.0F * size,
            tile, 5.0F * size, opaque(alpha))) {
            RenderUtil.drawRoundedRect(matrix, region.x + 3.0F * size, region.y + 3.0F * size,
                tile, tile, 5.0F * size, Ui.withAlpha(Theme.accent(), Math.round(38.0F * alpha)));
            Ui.glyph(matrix, gui.iconFont, glyph(playing ? iconPause : iconMusic),
                region.x + 3.0F * size + tile / 2.0F, region.y + region.height / 2.0F,
                9.0F * size, Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float titleSize = 8.5F;
        float authorSize = 7.0F;
        float textX = region.x + 36.0F * size;
        float textMax = region.width - 36.0F * size - 30.0F * size;
        style.rtextCenter(matrix, style.fitTitle(gui.textFont, track.title(), titleSize, textMax / size),
            textX, region.y + 13.0F * size, titleSize,
            style.ct(active ? Theme.accent() : Theme.textColor(), alpha));
        style.rtextCenter(matrix, style.fitTitle(gui.textFont, track.artist(), authorSize, textMax / size),
            textX, region.y + 25.0F * size, authorSize, style.ct(Theme.mutedColor(), alpha * 0.85F));

        boolean loved = TrackLibrary.isFavorite(track);
        Ui.glyph(matrix, gui.iconFont, glyph(iconHeart), region.x + region.width - 14.0F * size,
            region.y + region.height / 2.0F, 9.0F * size,
            Ui.withAlpha(loved ? Theme.accent()
                : pointer ? Theme.mutedColor() : Theme.cardBorder(), opaque(alpha)));
    }
}
