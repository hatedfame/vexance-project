package wtf.vexance.render.layout;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class HudLayout {

    public enum Corner {
        topLeft, topCenter, topRight,
        centerLeft, center, centerRight,
        bottomLeft, bottomCenter, bottomRight
    }

    public enum Side {
        screen, below, above, leftOf, rightOf
    }

    public record Slot(Side side, Corner corner, String ref, float offsetX, float offsetY) {
        public static Slot screen(Corner corner, float offsetX, float offsetY) {
            return new Slot(Side.screen, corner, null, offsetX, offsetY);
        }

        public static Slot below(String ref, float margin) {
            return new Slot(Side.below, null, ref, 0.0F, margin);
        }

        public static Slot above(String ref, float margin) {
            return new Slot(Side.above, null, ref, 0.0F, margin);
        }

        public static Slot leftOf(String ref, float margin) {
            return new Slot(Side.leftOf, null, ref, margin, 0.0F);
        }

        public static Slot rightOf(String ref, float margin) {
            return new Slot(Side.rightOf, null, ref, margin, 0.0F);
        }
    }

    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("remake-visuals").resolve("hudLayout.json");
    private static final Gson gson = new Gson();
    private static final float fallbackOffset = 14.0F;

    private static final Map<String, Slot> defaults = new HashMap<>();
    private static final Map<String, float[]> positions = new HashMap<>();
    private static final Map<String, float[]> resolved = new HashMap<>();
    private static final Map<String, float[]> boxes = new HashMap<>();

    private static final java.util.concurrent.ExecutorService writer =
        java.util.concurrent.Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "vexance-hudlayout");
            thread.setDaemon(true);
            return thread;
        });

    private static boolean dirty;
    private static long dirtyNanos;

    static {
        load();
    }

    private HudLayout() {
    }

    public static void installIfAbsent(String id, Slot slot) {
        defaults.putIfAbsent(id, slot);
    }

    public static float[] resolve(String id, float width, float height,
        float screenWidth, float screenHeight) {
        float[] saved = positions.get(id);
        float[] position = saved != null ? saved
            : defaultPosition(id, width, height, screenWidth, screenHeight);
        float x = clamp(position[0], 0.0F, Math.max(0.0F, screenWidth - width));
        float y = clamp(position[1], 0.0F, Math.max(0.0F, screenHeight - height));
        resolved.put(id, new float[]{x, y});
        return new float[]{x, y};
    }

    private static float[] defaultPosition(String id, float width, float height,
        float screenWidth, float screenHeight) {
        Slot slot = defaults.get(id);

        if (slot == null) {
            return new float[]{fallbackOffset, fallbackOffset};
        }

        if (slot.side() != Side.screen) {
            float[] reference = boxes.get(slot.ref());

            if (reference == null) {
                return new float[]{fallbackOffset, fallbackOffset};
            }

            return switch (slot.side()) {
                case below -> new float[]{reference[0] + slot.offsetX(),
                    reference[1] + reference[3] + slot.offsetY()};
                case above -> new float[]{reference[0] + slot.offsetX(),
                    reference[1] - height - slot.offsetY()};
                case leftOf -> new float[]{reference[0] - width - slot.offsetX(),
                    reference[1] + slot.offsetY()};
                default -> new float[]{reference[0] + reference[2] + slot.offsetX(),
                    reference[1] + slot.offsetY()};
            };
        }

        float x = switch (slot.corner()) {
            case topLeft, centerLeft, bottomLeft -> slot.offsetX();
            case topCenter, center, bottomCenter ->
                (screenWidth - width) / 2.0F + slot.offsetX();
            case topRight, centerRight, bottomRight ->
                screenWidth - width - slot.offsetX();
        };
        float y = switch (slot.corner()) {
            case topLeft, topCenter, topRight -> slot.offsetY();
            case centerLeft, center, centerRight ->
                (screenHeight - height) / 2.0F + slot.offsetY();
            case bottomLeft, bottomCenter, bottomRight ->
                screenHeight - height - slot.offsetY();
        };
        return new float[]{x, y};
    }

    public static float[] resolved(String id) {
        return resolved.get(id);
    }

    public static float[] savedPosition(String id) {
        return positions.get(id);
    }

    public static void moveTo(String id, float x, float y) {
        positions.put(id, new float[]{x, y});
        markDirty();
    }

    public static void reset() {
        positions.clear();
        markDirty();
    }

    public static void report(String id, float x, float y, float width, float height) {
        boxes.put(id, new float[]{x, y, width, height});
    }

    public static float[] box(String id) {
        return boxes.get(id);
    }

    private static void markDirty() {
        dirty = true;
        dirtyNanos = System.nanoTime();
    }

    public static void flush() {
        if (!dirty || System.nanoTime() - dirtyNanos < 600_000_000L) {
            return;
        }

        dirty = false;
        Map<String, float[]> snapshot = new HashMap<>(positions);
        writer.execute(() -> write(snapshot));
    }

    private static void write(Map<String, float[]> snapshot) {
        try {
            Files.createDirectories(file.getParent());
            JsonObject root = new JsonObject();

            for (Map.Entry<String, float[]> entry : snapshot.entrySet()) {
                JsonObject spec = new JsonObject();
                spec.addProperty("x", rounded(entry.getValue()[0]));
                spec.addProperty("y", rounded(entry.getValue()[1]));
                root.add(entry.getKey(), spec);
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

            if (root == null) {
                return;
            }

            for (Map.Entry<String, com.google.gson.JsonElement> entry : root.entrySet()) {
                JsonObject spec = entry.getValue().getAsJsonObject();

                if (!spec.has("x") || !spec.has("y")) {
                    continue;
                }

                positions.put(entry.getKey(),
                    new float[]{spec.get("x").getAsFloat(), spec.get("y").getAsFloat()});
            }
        } catch (Exception exception) {
        }
    }

    private static float rounded(float value) {
        return Math.round(value * 10.0F) / 10.0F;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
