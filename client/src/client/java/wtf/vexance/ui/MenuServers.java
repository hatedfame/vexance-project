package wtf.vexance.ui;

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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.util.Identifier;
import wtf.vexance.render.image.ResourceTexture;

public final class MenuServers {
    private static final Gson gson = new Gson();
    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("remake-visuals-servers.json");
    private static final int maxEntries = 2;

    public static final class Entry {
        public String name = "";
        public String address = "";
    }

    private static final List<Entry> entries = new ArrayList<>();
    private static boolean loaded;

    private MenuServers() {
    }

    public static List<Entry> list(MinecraftClient client) {
        load();
        List<Entry> copy = new ArrayList<>();

        for (Entry entry : entries) {
            copy.add(copy(entry));
        }

        if (copy.isEmpty()) {
            fillFromVanilla(client, copy);
        }

        if (copy.isEmpty()) {
            copy.add(copy("DEXLAND", "dexland.org"));
            copy.add(copy("FUNTIME", "mc.funtime.su"));
        }

        return copy;
    }

    private static void fillFromVanilla(MinecraftClient client, List<Entry> copy) {
        try {
            ServerList serverList = new ServerList(client);
            serverList.loadFile();

            for (int i = 0; i < serverList.size() && copy.size() < maxEntries; i++) {
                ServerInfo info = serverList.get(i);

                if (info == null || info.address == null || info.address.isBlank()) {
                    continue;
                }

                copy.add(copy(info.name, info.address));
            }
        } catch (Exception ignored) {
        }
    }

    public static void record(String name, String address) {
        if (address == null || address.isBlank()) {
            return;
        }

        load();

        Entry found = null;

        for (Entry entry : entries) {
            if (entry.address.equalsIgnoreCase(address)) {
                found = entry;
            }
        }

        if (found != null) {
            entries.remove(found);
        }

        entries.add(0, copy(name, address));

        while (entries.size() > maxEntries) {
            entries.remove(entries.size() - 1);
        }

        save();
    }

    public static ResourceTexture icon(Entry entry) {
        String address = entry.address.toLowerCase(Locale.ROOT);

        if (address.contains("dexland")) {
            return icon("server_dexland");
        }

        if (address.contains("funtime")) {
            return icon("server_funtime");
        }

        return null;
    }

    private static ResourceTexture icon(String name) {
        return new ResourceTexture(Identifier.of("vexance", "textures/gui/menu/" + name + ".png"));
    }

    private static Entry copy(Entry source) {
        return copy(source.name, source.address);
    }

    private static Entry copy(String name, String address) {
        Entry entry = new Entry();
        entry.name = name == null || name.isBlank() ? address : name;
        entry.address = address;
        return entry;
    }

    private static void load() {
        if (loaded) {
            return;
        }

        loaded = true;

        try {
            if (Files.exists(file)) {
                JsonArray array = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonArray.class);

                if (array != null) {
                    for (JsonElement element : array) {
                        JsonObject object = element.getAsJsonObject();

                        if (object.has("address")) {
                            entries.add(copy(object.get("name").getAsString(),
                                object.get("address").getAsString()));
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (entries.isEmpty()) {
            entries.add(copy("DEXLAND", "dexland.org"));
            entries.add(copy("FUNTIME", "mc.funtime.su"));
        }
    }

    private static void save() {
        try {
            JsonArray array = new JsonArray();

            for (Entry entry : entries) {
                JsonObject object = new JsonObject();
                object.addProperty("name", entry.name);
                object.addProperty("address", entry.address);
                array.add(object);
            }

            Files.writeString(file, gson.toJson(array), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
