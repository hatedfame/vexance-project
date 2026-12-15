package wtf.vexance.render.msdf;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import wtf.vexance.render.fonts.Fonts;

public final class Msdf {
    private static final String[] textNames = {"comfortaa", "inter", "inter-semibold",
        "gt", "unbounded"};
    private static final Map<String, MsdfFont> fonts = new HashMap<>();
    private static final Map<String, MsdfFont> originals = new HashMap<>();
    private static final Map<String, MsdfFont> adopted = new HashMap<>();
    private static final Map<MsdfFont, Transition> transitions = new IdentityHashMap<>();
    private static final float crossfadeSeconds = 0.32F;
    private static boolean initialized;
    private static boolean appliedOnce;

    private record Transition(MsdfFont snapshot, long startNanos) {
    }

    private Msdf() {
    }

    public static MsdfFont font(String name) {
        ensure();
        MsdfFont result = base(name);

        if (result == null) {
            wtf.vexance.render.Warnings.warn("font:" + name, "шрифт не загрузился: " + name);
        }

        return result;
    }

    public static void applyActive() {
        ensure();
        String id = Fonts.selected();

        for (String name : textNames) {
            MsdfFont target = fonts.get(name);
            MsdfFont source = "standard".equals(id) ? originals.get(name) : originals.get(id);

            if (target == null || source == null || adopted.get(name) == source) {
                continue;
            }

            MsdfFont snapshot = new MsdfFont();
            snapshot.adopt(target);
            target.adopt(source);
            adopted.put(name, source);

            if (appliedOnce && snapshot.isLoaded()) {
                transitions.put(target, new Transition(snapshot, System.nanoTime()));
            }
        }

        appliedOnce = true;
    }

    public static MsdfFont original(String name) {
        ensure();
        return originals.get(name);
    }

    public static MsdfFont base(String name) {
        ensure();
        MsdfFont msdffont = fonts.get(name);
        return msdffont != null && msdffont.isLoaded() ? msdffont : null;
    }

    private static void ensure() {
        if (initialized) {
            return;
        }

        initialized = true;
        MsdfPipeline.init();
        register("comfortaa");
        register("inter");
        register("inter-semibold");
        register("gt", "gt_regular");
        register("unbounded");
        register("logo");
        register("icons");
    }

    public static void text(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color) {
        drawText(matrix, font, text, x, y, size, color, false);
    }

    public static void text(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color,
        boolean world) {
        drawText(matrix, font, text, x, y, size, color, world);
    }

    private static void drawText(Matrix4f matrix, MsdfFont font, String text, float x, float y,
        float size, int color, boolean world) {
        if (font == null) {
            return;
        }

        Transition transition = transitions.isEmpty() ? null : transitions.get(font);

        if (transition == null) {
            MsdfPipeline.drawString(matrix, font, text, x, y, size, color, world);
            return;
        }

        float elapsed = (System.nanoTime() - transition.startNanos()) / 1.0E9F;
        float progress = Math.min(1.0F, elapsed / crossfadeSeconds);

        if (progress >= 1.0F) {
            transitions.remove(font);
            MsdfPipeline.drawString(matrix, font, text, x, y, size, color, world);
            return;
        }

        float blend = progress * progress * (3.0F - 2.0F * progress);
        MsdfPipeline.drawString(matrix, transition.snapshot(), text, x, y, size,
            faded(color, 1.0F - blend), world);
        MsdfPipeline.drawString(matrix, font, text, x, y, size, faded(color, blend), world);
    }

    private static int faded(int color, float factor) {
        int alpha = Math.round((color >>> 24) * Math.max(0.0F, Math.min(1.0F, factor)));
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    public static float width(MsdfFont font, String text, float size) {
        return font == null ? 0.0F : font.getStringWidth(text, size);
    }

    private static void register(String name) {
        register(name, name);
    }

    private static void register(String name, String file) {
        MsdfFont loaded = new MsdfFont();
        loaded.load(Identifier.of("vexance", "fonts/" + file + ".png"),
            Identifier.of("vexance", "fonts/" + file + ".json"));

        if (!isTextName(name)) {
            fonts.put(name, loaded);
            return;
        }

        originals.put(name, loaded);
        MsdfFont live = new MsdfFont();
        live.adopt(loaded);
        fonts.put(name, live);
    }

    private static boolean isTextName(String name) {
        for (String text : textNames) {
            if (text.equals(name)) {
                return true;
            }
        }

        return false;
    }
}
