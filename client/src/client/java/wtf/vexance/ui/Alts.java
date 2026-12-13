package wtf.vexance.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import wtf.vexance.config.ProtectionInfo;
import wtf.vexance.mixin.SessionAccessor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

public final class Alts {
    private static final Random random = new Random();
    private static final Gson gson = new GsonBuilder().create();
    private static final String[] words = {"nova", "kitsune", "pixel", "vex", "zephyr",
        "ember", "lumen", "echo", "onyx", "drift", "allay", "destruct", "fame"};

    private static final List<String> list = new ArrayList<>();
    private static String current = "";

    private record Data(String current, List<String> alts) {
    }

    private Alts() {
    }

    public static String displayName() {
        return current.isEmpty() ? ProtectionInfo.getNick() : current;
    }

    public static String current() {
        return current;
    }

    public static List<String> list() {
        return Collections.unmodifiableList(list);
    }

    public static boolean add(String nick) {
        String clean = nick.trim();

        if (clean.isEmpty() || clean.length() > 16 || list.contains(clean)) {
            return false;
        }

        list.add(clean);
        save();
        return true;
    }

    public static void remove(int index) {
        if (index < 0 || index >= list.size()) {
            return;
        }

        String nick = list.remove(index);

        if (current.equals(nick)) {
            current = "";
        }

        save();
    }

    public static void clear() {
        list.clear();
        current = "";
        save();
    }

    public static void select(int index) {
        if (index < 0 || index >= list.size()) {
            return;
        }

        current = list.get(index);
        apply(current);
        save();
    }

    public static String randomNick() {
        return words[random.nextInt(words.length)] + "_"
            + (100000 + random.nextInt(900000));
    }

    public static void load() {
        list.clear();
        current = "";

        try {
            Path file = file();

            if (!Files.exists(file)) {
                return;
            }

            Data data = gson.fromJson(Files.readString(file), Data.class);

            if (data != null && data.alts != null) {
                list.addAll(data.alts);

                if (data.current != null && list.contains(data.current)) {
                    current = data.current;
                    apply(current);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        try {
            Path file = file();

            Files.createDirectories(file.getParent());
            Files.writeString(file, gson.toJson(new Data(current, list)));
        } catch (Exception ignored) {
        }
    }

    private static Path file() {
        return MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config/remake-alts.json");
    }

    private static void apply(String nick) {
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + nick)
            .getBytes(StandardCharsets.UTF_8));

        ((SessionAccessor) MinecraftClient.getInstance())
            .setSession(new Session(nick, uuid, "", Optional.empty(), Optional.empty()));
    }
}
