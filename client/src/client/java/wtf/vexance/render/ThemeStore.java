package wtf.vexance.render;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

public final class ThemeStore {
    public record SavedTheme(String name, int[] colors) {
    }

    private static final Gson gson = new Gson();
    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("vexance/themes.json");
    private static final List<SavedTheme> themes = new ArrayList<>();

    private ThemeStore() {
    }

    public static void load() {
        themes.clear();

        try {
            if (!Files.exists(file)) {
                return;
            }

            JsonArray root = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                JsonArray.class);

            if (root == null) {
                return;
            }

            for (JsonElement element : root) {
                JsonObject node = element.getAsJsonObject();
                String name = node.has("name") ? node.get("name").getAsString() : "";

                if (name.isBlank()) {
                    continue;
                }

                JsonArray colors = node.getAsJsonArray("colors");

                if (colors == null || colors.size() != Theme.slotCount) {
                    continue;
                }

                int[] palette = new int[Theme.slotCount];
                boolean valid = true;

                for (int slot = 0; slot < palette.length; slot++) {
                    String hex = colors.get(slot).getAsString();

                    if (hex.startsWith("#")) {
                        hex = hex.substring(1);
                    }

                    if (hex.startsWith("0x") || hex.startsWith("0X")) {
                        hex = hex.substring(2);
                    }

                    try {
                        palette[slot] = Integer.parseUnsignedInt(hex, 16) & 0xFFFFFF;
                    } catch (NumberFormatException ignored) {
                        valid = false;
                        break;
                    }
                }

                if (!valid) {
                    continue;
                }

                themes.add(new SavedTheme(name.trim(), palette));
                Theme.registerTheme(name, palette);
            }
        } catch (Exception ignored) {
        }
    }

    public static void save(String name, int[] palette) {
        String clean = name == null ? "" : name.trim();

        if (clean.isEmpty() || palette == null) {
            return;
        }

        int[] colors = new int[Theme.slotCount];
        System.arraycopy(palette, 0, colors, 0, Math.min(Theme.slotCount, palette.length));

        SavedTheme entry = new SavedTheme(clean, colors);
        int index = indexOf(clean);

        if (index >= 0) {
            themes.set(index, entry);
            Theme.updateTheme(Theme.findTheme(clean), colors);
        } else {
            themes.add(entry);
            Theme.registerTheme(clean, colors);
        }

        persist();
    }

    public static void delete(String name) {
        if (name == null) {
            return;
        }

        int index = indexOf(name);

        if (index < 0) {
            return;
        }

        Theme.remove(Theme.findTheme(name));
        themes.remove(index);
        persist();
    }

    private static void persist() {
        try {
            JsonArray root = new JsonArray();

            for (SavedTheme theme : themes) {
                JsonObject node = new JsonObject();
                node.addProperty("name", theme.name());
                JsonArray list = new JsonArray();

                for (int color : theme.colors()) {
                    list.add(String.format(Locale.ROOT, "%06X", color & 0xFFFFFF));
                }

                node.add("colors", list);
                root.add(node);
            }

            Files.createDirectories(file.getParent());
            Files.writeString(file, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static int indexOf(String name) {
        for (int i = 0; i < themes.size(); i++) {
            if (themes.get(i).name().equalsIgnoreCase(name.trim())) {
                return i;
            }
        }

        return -1;
    }
}
