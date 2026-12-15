package wtf.vexance.render.layout;

import java.util.HashMap;
import java.util.Map;
import wtf.vexance.render.RenderUtil;

public final class HudDrag {
    private static final String[] stack = {
        "watermark", "notifications", "target", "scoreboard", "cooldowns", "stafflist",
        "effects", "media", "keybinds"};
    private static final float clickSlop = 3.0F;

    private static final Map<String, Runnable> clicks = new HashMap<>();

    private static String active;
    private static float pressMouseX;
    private static float pressMouseY;
    private static float baseX;
    private static float baseY;
    private static float boxOffsetX;
    private static float boxOffsetY;
    private static float boxWidth;
    private static float boxHeight;
    private static boolean moved;

    private HudDrag() {
    }

    public static void click(String id, Runnable action) {
        clicks.put(id, action);
    }

    public static boolean press(double mouseX, double mouseY) {
        if (active != null) {
            return true;
        }

        for (String id : stack) {
            float[] box = HudLayout.box(id);
            float[] origin = HudLayout.resolved(id);

            if (box == null || origin == null || !contains(box, mouseX, mouseY)) {
                continue;
            }

            active = id;
            pressMouseX = (float) mouseX;
            pressMouseY = (float) mouseY;
            baseX = origin[0];
            baseY = origin[1];
            boxOffsetX = box[0] - origin[0];
            boxOffsetY = box[1] - origin[1];
            boxWidth = box[2];
            boxHeight = box[3];
            moved = false;
            return true;
        }

        return false;
    }

    public static void move(double mouseX, double mouseY) {
        if (active == null) {
            return;
        }

        float deltaX = (float) mouseX - pressMouseX;
        float deltaY = (float) mouseY - pressMouseY;

        if (!moved && Math.abs(deltaX) + Math.abs(deltaY) > clickSlop) {
            moved = true;
        }

        if (!moved) {
            return;
        }

        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();
        float desiredBoxX = baseX + boxOffsetX + deltaX;
        float desiredBoxY = baseY + boxOffsetY + deltaY;
        float boxX = clamp(desiredBoxX, 0.0F, Math.max(0.0F, screenWidth - boxWidth));
        float boxY = clamp(desiredBoxY, 0.0F, Math.max(0.0F, screenHeight - boxHeight));

        HudLayout.moveTo(active, boxX - boxOffsetX, boxY - boxOffsetY);
    }

    public static void release() {
        if (active == null) {
            return;
        }

        String id = active;
        active = null;

        if (moved) {
            return;
        }

        Runnable action = clicks.get(id);

        if (action != null) {
            action.run();
        }
    }

    public static void cancel() {
        active = null;
        moved = false;
    }

    public static boolean active(String id) {
        return id.equals(active);
    }

    public static boolean dragging() {
        return active != null && moved;
    }

    private static boolean contains(float[] box, double x, double y) {
        return x >= box[0] && y >= box[1]
            && x <= box[0] + box[2] && y <= box[1] + box[3];
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
