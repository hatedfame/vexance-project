package wtf.vexance.render.fonts;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class Fonts {
    public record Choice(String id, String title) {
    }

    public static final Choice[] choices = {
        new Choice("standard", "Стандартный"),
        new Choice("gt", "GT"),
        new Choice("unbounded", "Unbounded"),
        new Choice("comfortaa", "Comfortaa"),
        new Choice("inter", "Inter")
    };

    private static final String defaultId = "gt";
    private static final Gson gson = new Gson();
    private static final Path selectionFile = FabricLoader.getInstance().getConfigDir()
        .resolve("vexance/fonts/selected.json");
    private static String selected = defaultId;
    private static boolean selectionRead;

    private Fonts() {
    }

    public static String selected() {
        return selected;
    }

    public static void select(String id) {
        Choice choice = byId(id);
        selected = choice.id();
        HudConfig.uiFont = choice.id();
        saveSelection();
        Msdf.applyActive();
    }

    public static MsdfFont sample(String id) {
        return "standard".equals(id) ? Msdf.original("inter") : Msdf.original(id);
    }

    public static Choice byId(String id) {
        for (Choice choice : choices) {
            if (choice.id().equals(id)) {
                return choice;
            }
        }

        return byId(defaultId);
    }

    public static void tick() {
        if (selectionRead) {
            return;
        }

        selectionRead = true;
        readSelection();
        Msdf.applyActive();
    }

    private static void readSelection() {
        try {
            if (!Files.exists(selectionFile)) {
                return;
            }

            JsonObject root = gson.fromJson(Files.readString(selectionFile,
                StandardCharsets.UTF_8), JsonObject.class);
            String id = root != null && root.has("selected")
                ? root.get("selected").getAsString() : selected;
            selected = byId(id).id();
            HudConfig.uiFont = selected;
        } catch (Exception ignored) {
        }
    }

    private static void saveSelection() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("selected", selected);
            Files.createDirectories(selectionFile.getParent());
            Files.writeString(selectionFile, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
