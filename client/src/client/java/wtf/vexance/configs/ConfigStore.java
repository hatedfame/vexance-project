package wtf.vexance.configs;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigStore {
    private static final Gson gson = new Gson();
    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("remake-visuals-configs.json");

    public static final List<CloudConfigEntry> entries = new ArrayList<>();

    public static String autoload = "";

    private ConfigStore() {
    }

    public static CloudConfigEntry create(String name, String payload) {
        CloudConfigEntry entry = new CloudConfigEntry();
        entry.name = unique(name);
        entry.payload = payload;
        entries.add(entry);
        save();
        return entry;
    }

    public static void remove(CloudConfigEntry entry) {
        entries.remove(entry);

        if (autoload.equals(entry.name)) {
            autoload = "";
        }

        save();
    }

    public static CloudConfigEntry byName(String name) {
        for (CloudConfigEntry entry : entries) {
            if (entry.name.equals(name)) {
                return entry;
            }
        }

        return null;
    }

    public static CloudConfigEntry byCode(String code) {
        for (CloudConfigEntry entry : entries) {
            if (entry.code.equals(code)) {
                return entry;
            }
        }

        return null;
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("autoload", autoload);
            JsonArray list = new JsonArray();

            for (CloudConfigEntry entry : entries) {
                JsonObject node = new JsonObject();
                node.addProperty("name", entry.name);
                node.addProperty("code", entry.code);
                node.addProperty("locked", entry.locked);
                node.addProperty("sealed", entry.sealed);
                node.addProperty("autoload", entry.autoload);
                node.addProperty("payload", entry.payload);
                list.add(node);
            }

            root.add("entries", list);
            Files.writeString(file, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            System.out.println("[Vexance] конфиги не записались: " + exception);
        }
    }

    public static void load() {
        entries.clear();

        try {
            if (!Files.exists(file)) {
                return;
            }

            JsonObject root = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                JsonObject.class);
            autoload = root.has("autoload") ? root.get("autoload").getAsString() : "";

            for (var element : root.getAsJsonArray("entries")) {
                JsonObject node = element.getAsJsonObject();
                CloudConfigEntry entry = new CloudConfigEntry();
                entry.name = node.has("name") ? node.get("name").getAsString() : "Конфиг";
                entry.code = node.has("code") ? node.get("code").getAsString() : "";
                entry.locked = node.has("locked") && node.get("locked").getAsBoolean();
                entry.sealed = node.has("sealed") && node.get("sealed").getAsBoolean();
                entry.autoload = node.has("autoload") && node.get("autoload").getAsBoolean();
                entry.payload = node.has("payload") ? node.get("payload").getAsString() : "{}";
                entries.add(entry);
            }
        } catch (Exception exception) {
            System.out.println("[Vexance] конфиги не прочитались: " + exception);
        }
    }

    public static String unique(String name) {
        String base = name == null || name.isBlank() ? "Конфиг" : name.trim();
        String candidate = base;

        for (int index = 2; byName(candidate) != null; index++) {
            candidate = base + " " + index;
        }

        return candidate;
    }
}
