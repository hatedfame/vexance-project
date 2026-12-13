package wtf.vexance.ui.clickgui.layout;

import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.configs.ConfigCloud;
import wtf.vexance.configs.ConfigCodec;
import wtf.vexance.configs.ConfigStore;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class ConfigsLayout {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public ConfigsLayout(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void buildConfigs(float alpha) {
        float left = colLeft;
        float gridW = contentRight - colLeft;
        float viewport = gui.panelH - topbarHeight;
        float baseY = topbarHeight - gui.scrolls[3];

        gui.maxScrolls[3] = 0.0F;
        float start = baseY;
        float reveal = clamp01((1.0F - gui.itemAnim) / 0.55F);
        alpha *= clamp01(reveal * 1.2F);
        left += (1.0F - reveal) * 34.0F * gui.pageDir;
        float y = baseY + (1.0F - reveal) * 10.0F;
        float chipW = (gridW - 4.0F * 6.0F) / 5.0F;

        for (int i = 0; i < 5; i++) {
            style.add(left + i * (chipW + 6.0F), y, chipW, 24.0F, RegionType.cfgchip, null, i,
                alpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);
        }

        y += 32.0F;
        float importW = gridW - 106.0F;
        style.add(left, y, importW, 24.0F, RegionType.importbox, null, null,
            alpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);
        style.add(left + importW + 6.0F, y, 100.0F, 24.0F, RegionType.activate, null, null,
            alpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);

        y += 32.0F;
        style.add(left, y, gridW, 24.0F, RegionType.namebox, null, null,
            alpha * edgeFade(y, 24.0F, topbarHeight, gui.panelH), true);

        y += 34.0F;
        float listBottom = gui.panelH - 22.0F;
        float listTop = y;

        for (CloudConfigEntry entry : ConfigStore.entries) {
            if (y < listBottom) {
                style.add(left, y, gridW, 22.0F, RegionType.cfgrow, entry, null,
                    alpha * edgeFade(y, 22.0F, topbarHeight, listBottom), true);
            }

            y += 22.0F;
        }

        gui.maxScrolls[3] = Math.max(0.0F, (y - listTop) - (listBottom - listTop));
        style.add(left, gui.panelH - 18.0F, gridW, 14.0F, RegionType.status, null, null, alpha, true);
        gui.scrollbarElement.scrollbar(left + gridW - 5.0F, 3, listTop - 4.0F, listBottom, listBottom - listTop, alpha);
    }

    public void runImport() {
        String code = gui.importBuffer.trim();
        String full = code.startsWith("vexance-") ? code : "vexance-" + code;

        if (gui.importBuffer.isBlank()) {
            gui.configsStatus = "Введи код друга: vexance-…";
            return;
        }

        CloudConfigEntry existing = ConfigStore.byCode(full);

        if (existing != null) {
            gui.configsSelected = existing;
            gui.configsStatus = "Такой код уже в списке";
            return;
        }

        gui.configsBusy = true;
        gui.configsStatus = "Активирую...";
        Thread.ofVirtual().start(() -> {
            String payload = ConfigCloud.fetch(full);
            gui.configResults.add(new String[]{"import", full, payload == null ? "" : payload});
        });
    }

    public void runConfigAction(int chip) {
        switch (chip) {
            case 0 -> {
                if (gui.configsSelected == null) {
                    gui.configsStatus = "Выбери конфиг в списке";
                    return;
                }

                ConfigCodec.apply(gui.configsSelected.payload);
                gui.configsStatus = "Загружен: " + gui.configsSelected.name;
            }
            case 1 -> {
                String wanted = gui.nameBuffer.trim();

                if (gui.configsSelected == null) {
                    gui.configsSelected = ConfigStore.create(wanted.isEmpty()
                        ? "Конфиг" : wanted, ConfigCodec.dump());
                    gui.configsStatus = "Создан: " + gui.configsSelected.name;
                    gui.nameBuffer = "";
                    return;
                }

                if (gui.configsSelected.locked) {
                    gui.configsStatus = "Чужой конфиг не редактируется";
                    return;
                }

                if (!wanted.isEmpty() && !wanted.equals(gui.configsSelected.name)) {
                    String renamed = ConfigStore.unique(wanted);

                    if (ConfigStore.autoload.equals(gui.configsSelected.name)) {
                        ConfigStore.autoload = renamed;
                    }

                    gui.configsSelected.name = renamed;
                }

                gui.configsSelected.payload = ConfigCodec.dump();
                ConfigStore.save();
                gui.configsStatus = "Сохранён: " + gui.configsSelected.name;
                gui.nameBuffer = "";
            }
            case 2 -> {
                if (gui.configsSelected == null) {
                    gui.configsStatus = "Выбери конфиг в списке";
                    return;
                }

                if (ConfigStore.autoload.equals(gui.configsSelected.name)) {
                    ConfigStore.autoload = "";
                    gui.configsSelected.autoload = false;
                } else {
                    ConfigStore.autoload = gui.configsSelected.name;

                    for (CloudConfigEntry entry : ConfigStore.entries) {
                        entry.autoload = entry == gui.configsSelected;
                    }
                }

                ConfigStore.save();
                gui.configsStatus = ConfigStore.autoload.isBlank()
                    ? "Автозагрузка снята" : "Автозагрузка: " + ConfigStore.autoload;
            }
            case 3 -> {
                if (gui.configsSelected == null || gui.configsSelected.locked) {
                    gui.configsStatus = gui.configsSelected == null ? "Выбери конфиг в списке"
                        : "Чужой конфиг не шарится";
                    return;
                }

                gui.shareDialog = !gui.configsBusy;
                gui.configsStatus = "";
            }
            case 4 -> deleteConfigsSelected();
        }
    }

    public void runShare(boolean protect) {
        if (gui.configsSelected == null || gui.configsSelected.locked || gui.configsBusy) {
            gui.shareDialog = false;
            return;
        }

        gui.shareDialog = false;
        gui.configsSelected.sealed = protect;

        if (protect) {
            ConfigStore.save();
        }

        gui.configsBusy = true;
        gui.configsStatus = protect ? "Ложу в облако шифром..." : "Ложу в облако...";
        CloudConfigEntry sharing = gui.configsSelected;
        Thread.ofVirtual().start(() -> {
            String upload = sharing.sealed ? ConfigCloud.seal(sharing.payload) : sharing.payload;
            String code = ConfigCloud.share(upload);
            gui.configResults.add(new String[]{"share", sharing.name, code == null ? "" : code});
        });
    }

    public void deleteConfigsSelected() {
        if (gui.configsSelected == null || gui.configsBusy) {
            return;
        }

        ConfigStore.remove(gui.configsSelected);
        gui.configsStatus = "Удалён: " + gui.configsSelected.name;
        gui.configsSelected = null;
        gui.configsSelected = ConfigStore.entries.isEmpty() ? null : ConfigStore.entries.get(0);
    }

    public void pollConfigs() {
        String[] result;

        while ((result = gui.configResults.poll()) != null) {
            gui.configsBusy = false;

            if (result[0].equals("share")) {
                CloudConfigEntry entry = ConfigStore.byName(result[1]);

                if (entry == null) {
                    gui.configsStatus = "Конфиг пропал";
                    continue;
                }

                if (result[2].isBlank()) {
                    gui.configsStatus = "Облако не отвечает";
                } else {
                    entry.code = result[2];
                    ConfigStore.save();
                    gui.configsStatus = entry.sealed ? "Защищённый код: " + entry.code
                        : "Код: " + entry.code;
                }
            } else {
                String code = result[1];

                if (result[2].isBlank()) {
                    gui.configsStatus = "Код не найден или мёртв";
                } else {
                    gui.configsSelected = ConfigStore.create("Импорт", result[2]);
                    gui.configsSelected.code = code;
                    gui.configsSelected.locked = true;
                    ConfigStore.save();
                    gui.configsStatus = "Принят: " + gui.configsSelected.name;
                }
            }
        }
    }
}
