package wtf.vexance.ui.clickgui.layout;

import java.util.List;
import wtf.vexance.render.hud.media.SoundCloud;
import wtf.vexance.render.hud.media.TrackLibrary;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class TracksLayout {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public TracksLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildTracks(float alpha) {
        if (TrackLibrary.status() == TrackLibrary.Status.loading || "поиск...".equals(gui.trackStatus)) {
            gui.trackSpinner += gui.frameDelta * 4.5F;
        }

        float left = colLeft;
        float gridW = contentRight - colLeft;
        float viewport = gui.panelH - topbarHeight;
        float baseY = topbarHeight - gui.scrolls[1];

        gui.maxScrolls[1] = 0.0F;
        float start = baseY;
        float reveal = clamp01((1.0F - gui.itemAnim) / 0.55F);
        float pageAlpha = alpha * clamp01(reveal * 1.2F);
        left += (1.0F - reveal) * 34.0F * gui.pageDir;
        float y = baseY + (1.0F - reveal) * 10.0F;

        style.add(left, y, gridW, 28.0F, RegionType.trksearch, null, null, pageAlpha, true);
        y += 36.0F;

        float chipW0 = trackChipW(0);
        float chipW1 = trackChipW(1);
        style.add(left, y, chipW0, 24.0F, RegionType.trkchip, null, 0, pageAlpha, true);
        style.add(left + chipW0 + 6.0F, y, chipW1, 24.0F, RegionType.trkchip, null, 1, pageAlpha, true);
        style.add(left + gridW - 84.0F, y, 24.0F, 24.0F, RegionType.trkctrl, null, 2, pageAlpha, true);
        style.add(left + gridW - 54.0F, y, 24.0F, 24.0F, RegionType.trkctrl, null, 1, pageAlpha, true);
        style.add(left + gridW - 24.0F, y, 24.0F, 24.0F, RegionType.trkctrl, null, 0, pageAlpha, true);
        y += 34.0F;

        if (gui.trackResults.isEmpty() && TrackLibrary.favorites().isEmpty()) {
            style.add(left, y, gridW, 16.0F, RegionType.trkhint, null,
                "Найдите трек и нажмите на строку, чтобы включить", pageAlpha, true);
            y += 24.0F;
        }

        if (!gui.trackResults.isEmpty()) {
            style.add(left, y, gridW, 12.0F, RegionType.trklabel, null, "Найдено", pageAlpha, true);
            y += 16.0F;

            for (SoundCloud.Track track : gui.trackResults) {
                style.add(left, y, gridW, 36.0F, RegionType.trkrow, track, null,
                    pageAlpha * edgeFade(y, 36.0F, topbarHeight, gui.panelH), true);
                y += 40.0F;
            }

            y += 4.0F;
        }

        List<SoundCloud.Track> favorites = TrackLibrary.favorites();

        if (!favorites.isEmpty()) {
            style.add(left, y, gridW, 12.0F, RegionType.trklabel, null, "Избранное", pageAlpha, true);
            y += 16.0F;

            for (SoundCloud.Track track : favorites) {
                style.add(left, y, gridW, 36.0F, RegionType.trkrow, track, null,
                    pageAlpha * edgeFade(y, 36.0F, topbarHeight, gui.panelH), true);
                y += 40.0F;
            }
        }

        gui.maxScrolls[1] = Math.max(0.0F, (y - start) - viewport);
        gui.scrollbarElement.scrollbar(left + gridW - 5.0F, 1, topbarHeight, gui.panelH, viewport, pageAlpha);
    }

    public float trackChipW(int index) {
        String label = index == 0 ? "Повтор" : "Рандом";
        return 9.0F + 10.0F + 5.0F + style.dw(label, 8.0F) + 9.0F;
    }

    public void runTrackSearch() {
        String query = gui.trackQuery.strip();

        if (query.isEmpty()) {
            return;
        }

        gui.trackStatus = "поиск...";
        gui.trackError = false;
        SoundCloud.search(query, results -> {
            gui.trackResults = results;
            gui.trackStatus = results.isEmpty() ? "ничего не найдено" : "";
            gui.trackError = results.isEmpty();
            gui.scrollTargets[1] = 0.0F;
            gui.scrolls[1] = 0.0F;
        }, message -> {
            gui.trackResults = List.of();
            gui.trackStatus = message;
            gui.trackError = true;
        });
    }
}
