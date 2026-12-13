package wtf.vexance.ui.clickgui.elements;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import wtf.vexance.render.Motion;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class BlockPickerElement {
    public static final float rowHeight = 18.0F;
    public static final float listHeight = 250.0F;

    public record BlockEntry(Identifier id, Block block, ItemStack icon, String name) {
    }

    private final ClickGuiModernScreen gui;
    private final List<BlockEntry> available = new ArrayList<>();
    private final List<BlockEntry> results = new ArrayList<>();
    private Setting setting;
    private String query = "";
    private float scroll;
    private float scrollTarget;
    private boolean loaded;

    public BlockPickerElement(ClickGuiModernScreen gui) {
        this.gui = gui;
    }

    public boolean open() {
        return setting != null;
    }

    public void openPicker(Setting setting) {
        this.setting = setting;
        query = "";
        scroll = 0.0F;
        scrollTarget = 0.0F;
        refresh();
        gui.textField.unfocus();
    }

    public void closePicker() {
        setting = null;
        gui.focusType = focusNone;
    }

    public String query() {
        return query;
    }

    public String openSettingText() {
        return setting == null ? "" : setting.text;
    }

    public List<BlockEntry> results() {
        return results;
    }

    public float scroll() {
        return scroll;
    }

    public float maxScroll() {
        return Math.max(0.0F, results.size() * rowHeight - listHeight);
    }

    public boolean selected(Identifier id) {
        if (setting == null) {
            return false;
        }

        for (String entry : setting.text.split(",")) {
            if (id.toString().equals(entry.trim())) {
                return true;
            }
        }

        return false;
    }

    public void toggle(Identifier id) {
        if (setting == null) {
            return;
        }

        List<String> chosen = new ArrayList<>();

        for (String entry : setting.text.split(",")) {
            String value = entry.trim();

            if (!value.isEmpty() && !value.equals(id.toString())) {
                chosen.add(value);
            }
        }

        if (!selected(id)) {
            chosen.add(id.toString());
        }

        setting.text = String.join(",", chosen);
    }

    public void type(String character) {
        if (query.length() < 48) {
            query += character;
            refresh();
        }
    }

    public void erase() {
        if (!query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            refresh();
        }
    }

    public void clearQuery() {
        query = "";
        refresh();
    }

    public void scrollList(float vertical) {
        scrollTarget = clamp(scrollTarget + vertical * 22.0F, 0.0F, maxScroll());
    }

    public void update(float delta) {
        scroll = Motion.damp(scroll, scrollTarget, 14.0F, delta);
    }

    private void refresh() {
        if (!loaded) {
            loadBlocks();
            loaded = true;
        }

        results.clear();
        String needle = query.trim().toLowerCase(Locale.ROOT);

        for (BlockEntry entry : available) {
            if (needle.isEmpty() || entry.name().toLowerCase(Locale.ROOT).contains(needle)
                || entry.id().toString().toLowerCase(Locale.ROOT).contains(needle)) {
                results.add(entry);
            }
        }

        scrollTarget = clamp(scrollTarget, 0.0F, maxScroll());
    }

    private void loadBlocks() {
        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);

            if (block == net.minecraft.block.Blocks.AIR) {
                continue;
            }

            Item item = block.asItem();
            ItemStack icon = item == null || item == Items.AIR ? null : new ItemStack(item);
            available.add(new BlockEntry(id, block, icon, block.getName().getString()));
        }

        available.sort(Comparator.comparing(entry -> entry.id().toString()));
    }
}
