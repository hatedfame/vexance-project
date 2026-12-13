package wtf.vexance.ui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

public final class GuiLayout {
    public enum Block {
        BRAND, NAV, SEARCH, ICONS, TOPBAR
    }

    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("remake-visuals").resolve("guiLayout.json");
    private static final Gson gson = new Gson();
    private static final Map<Block, float[]> offsets = new EnumMap<>(Block.class);

    static {
        load();
    }

    private GuiLayout() {
    }

    public static float[] offsets(Block block) {
        float[] pair = offsets.get(block);
        return pair == null ? new float[]{0.0F, 0.0F} : pair;
    }

    public static void set(Block block, float dx, float dy) {
        float clampedDx = Math.max(-480.0F, Math.min(480.0F, dx));
        float clampedDy = block == Block.TOPBAR
            ? Math.max(0.0F, Math.min(512.0F, dy))
            : Math.max(-40.0F, Math.min(260.0F, dy));
        offsets.put(block, new float[]{Math.round(clampedDx * 10.0F) / 10.0F,
            Math.round(clampedDy * 10.0F) / 10.0F});
    }

    public static void reset(Block block) {
        offsets.remove(block);
    }

    public static void resetAll() {
        offsets.clear();
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(file.getParent());
            JsonObject root = new JsonObject();

            for (Block block : Block.values()) {
                float[] pair = offsets(block);
                JsonArray array = new JsonArray();
                array.add(pair[0]);
                array.add(pair[1]);
                root.add(block.name().toLowerCase(), array);
            }

            Files.writeString(file, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception exception) {
        }
    }

    private static void load() {
        try {
            if (!Files.exists(file)) {
                return;
            }

            JsonObject root = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                JsonObject.class);

            for (Block block : Block.values()) {
                JsonElement element = root.get(block.name().toLowerCase());

                if (element != null && element.isJsonArray()
                    && element.getAsJsonArray().size() == 2) {
                    JsonArray array = element.getAsJsonArray();
                    offsets.put(block, new float[]{array.get(0).getAsFloat(),
                        array.get(1).getAsFloat()});
                }
            }
        } catch (Exception exception) {
        }
    }
}
