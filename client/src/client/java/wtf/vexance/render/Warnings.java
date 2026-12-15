package wtf.vexance.render;

import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;

public final class Warnings {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> seen = ConcurrentHashMap.newKeySet();
    private static final float minContrastDistance = 28.0F;
    private static final long themeAuditDelayNanos = 1_000_000_000L;

    private static boolean themeAudited;
    private static boolean themePending;
    private static long themePendingAtNanos;

    private Warnings() {
    }

    public static void warn(String key, String text) {
        if (seen.add(key)) {
            LOGGER.warn("[Vexance warning] " + text);
        }
    }

    public static void checkContrast(String where, int textColor, int backgroundColor) {
        int redDelta = (textColor >> 16 & 0xFF) - (backgroundColor >> 16 & 0xFF);
        int greenDelta = (textColor >> 8 & 0xFF) - (backgroundColor >> 8 & 0xFF);
        int blueDelta = (textColor & 0xFF) - (backgroundColor & 0xFF);
        float distance = (float) Math.sqrt(redDelta * redDelta + greenDelta * greenDelta
            + blueDelta * blueDelta);

        if (distance < minContrastDistance) {
            String key = "contrast:" + where + ":" + quantize(textColor) + ":"
                + quantize(backgroundColor);
            warn(key, where + ": текст " + hex(textColor)
                + " почти не отличается от фона " + hex(backgroundColor));
        }
    }

    public static synchronized void auditTheme() {
        if (themeAudited || themePending) {
            return;
        }

        themePending = true;
        themePendingAtNanos = System.nanoTime();
    }

    public static synchronized void tickThemeAudit() {
        if (!themePending || themeAudited) {
            return;
        }

        if (System.nanoTime() - themePendingAtNanos < themeAuditDelayNanos) {
            return;
        }

        themePending = false;
        themeAudited = true;
        checkContrast("hudText/hudSurface", Theme.hudText(), Theme.hudSurface());
        checkContrast("hudTextDim/hudSurface", Theme.hudTextDim(), Theme.hudSurface());
        checkContrast("text/cardBackground", Theme.textColor(), Theme.cardBackground());
        checkContrast("text/panelBackground", Theme.textColor(), Theme.panelBackground());
        checkContrast("muted/cardBackground", Theme.mutedColor(), Theme.cardBackground());
        checkContrast("muted/panelBackground", Theme.mutedColor(), Theme.panelBackground());
        checkContrast("boxText/boxBackground", Theme.boxText(), Theme.boxBackground());
        checkContrast("searchText/searchBackground", Theme.searchText(), Theme.searchBackground());
        checkContrast("accent/cardBackground", Theme.accent(), Theme.cardBackground());
    }

    private static int quantize(int color) {
        int red = (color >> 16 & 0xFF) >> 4;
        int green = (color >> 8 & 0xFF) >> 4;
        int blue = (color & 0xFF) >> 4;
        return red << 8 | green << 4 | blue;
    }

    private static String hex(int color) {
        return String.format("#%08X", color);
    }
}
