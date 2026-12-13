package wtf.vexance.ui.clickgui.layout;

import java.util.List;
import wtf.vexance.render.cosmetica.Cosmetica;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class CosmeticsLayout {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public CosmeticsLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildCosmetics(float alpha) {
        if (!gui.cosmeticLoaded) {
            gui.cosmeticLoaded = true;
            runCosmeticSearch();
        }

        if ("поиск...".equals(gui.cosmeticStatus) || "качается...".equals(gui.cosmeticStatus)) {
            gui.cosmeticSpinner += gui.frameDelta * 4.5F;
        }

        float left = colLeft;
        float gridW = contentRight - colLeft;
        float viewport = gui.panelH - topbarHeight;
        float baseY = topbarHeight - gui.scrolls[4];

        gui.maxScrolls[4] = 0.0F;
        float start = baseY;
        float reveal = clamp01((1.0F - gui.itemAnim) / 0.55F);
        float pageAlpha = alpha * clamp01(reveal * 1.2F);
        left += (1.0F - reveal) * 34.0F * gui.pageDir;
        float y = baseY + (1.0F - reveal) * 10.0F;

        style.add(left, y, gridW, 28.0F, RegionType.cosmsearch, null, null, pageAlpha, true);
        y += 36.0F;

        float chipX = left;

        for (int i = 0; i < Cosmetica.attachments.length; i++) {
            float chipW = cosmChipW(i);

            if (chipX > left && chipX + chipW > left + gridW) {
                chipX = left;
                y += 30.0F;
            }

            style.add(chipX, y, chipW, 24.0F, RegionType.cosmchip, null, i,
                pageAlpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);
            chipX += chipW + 6.0F;
        }

        y += 34.0F;

        List<Cosmetica.Cosmetic> worn = Cosmetica.equipped();

        if (!worn.isEmpty()) {
            style.add(left, y, gridW, 12.0F, RegionType.trklabel, null, "Надето", pageAlpha, true);
            y += 16.0F;

            for (Cosmetica.Cosmetic cosmetic : worn) {
                style.add(left, y, gridW, 36.0F, RegionType.cosmrow, cosmetic, 1,
                    pageAlpha * edgeFade(y, 36.0F, topbarHeight, gui.panelH), true);
                y += 40.0F;
            }

            y += 4.0F;
        }

        if (gui.cosmeticResults.isEmpty() && worn.isEmpty()) {
            style.add(left, y, gridW, 16.0F, RegionType.trkhint, null,
                "Ищите косметику и нажимайте на строку, чтобы надеть", pageAlpha, true);
            y += 24.0F;
        }

        if (!gui.cosmeticResults.isEmpty()) {
            style.add(left, y, gridW, 12.0F, RegionType.trklabel, null, "Найдено", pageAlpha, true);
            y += 16.0F;

            for (Cosmetica.Cosmetic cosmetic : gui.cosmeticResults) {
                style.add(left, y, gridW, 36.0F, RegionType.cosmrow, cosmetic, 0,
                    pageAlpha * edgeFade(y, 36.0F, topbarHeight, gui.panelH), true);
                y += 40.0F;
            }
        }

        gui.maxScrolls[4] = Math.max(0.0F, (y - start) - viewport);
        gui.scrollbarElement.scrollbar(left + gridW - 5.0F, 4, topbarHeight, gui.panelH, viewport, pageAlpha);
    }

    public float cosmChipW(int index) {
        String label = Cosmetica.attachmentNames[index];
        return 9.0F + 5.0F + style.dw(label, 8.0F) + 9.0F;
    }

    public void runCosmeticSearch() {
        gui.cosmeticStatus = "поиск...";
        gui.cosmeticError = false;
        Cosmetica.search(gui.cosmeticQuery, gui.cosmeticType, 1, results -> {
            gui.cosmeticResults = results;
            gui.cosmeticStatus = results.isEmpty() ? "ничего не найдено" : "";
            gui.cosmeticError = results.isEmpty();
            gui.scrollTargets[4] = 0.0F;
            gui.scrolls[4] = 0.0F;
        }, message -> {
            gui.cosmeticResults = List.of();
            gui.cosmeticStatus = message;
            gui.cosmeticError = true;
        });
    }

    public void toggleWear(Cosmetica.Cosmetic cosmetic) {
        if (Cosmetica.worn(cosmetic.id())) {
            Cosmetica.unequip(cosmetic.id());
            return;
        }

        if (Cosmetica.downloaded(cosmetic.id())) {
            Cosmetica.equip(cosmetic);
            return;
        }

        if (!gui.cosmeticBusy.add(cosmetic.id())) {
            return;
        }

        gui.cosmeticStatus = "качается...";
        Cosmetica.download(cosmetic, () -> {
            gui.cosmeticBusy.remove(cosmetic.id());
            gui.cosmeticStatus = "";
            Cosmetica.equip(cosmetic);
        }, message -> {
            gui.cosmeticBusy.remove(cosmetic.id());
            gui.cosmeticStatus = message;
            gui.cosmeticError = true;
        });
    }
}
