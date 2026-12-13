package wtf.vexance.render.hud.media;

import java.util.Locale;

public record MediaSnapshot(
    String key,
    String title,
    String artist,
    String album,
    long durationMs,
    long positionMs,
    boolean playing,
    String artUrl,
    long capturedAtNanos
) {
    public static MediaSnapshot idle(long nowNanos) {
        return new MediaSnapshot("", "", "", "", 0L, 0L, false, "", nowNanos);
    }

    public boolean active() {
        return !key.isBlank();
    }

    public long positionAt(long nowNanos) {
        long position = Math.max(0L, positionMs);

        if (playing) {
            long elapsed = Math.max(0L, (nowNanos - capturedAtNanos) / 1_000_000L);
            position += elapsed;
        }

        if (durationMs > 0L) {
            position = Math.min(position, durationMs);
        }

        return position;
    }

    public float progressAt(long nowNanos) {
        if (durationMs <= 0L) {
            return 0.0F;
        }

        return clamp((float) positionAt(nowNanos) / (float) durationMs, 0.0F, 1.0F);
    }

    public static String clean(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder(value.length());

        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);

            if (character == '\n' || character == '\r' || character == '\t') {
                builder.append(' ');
            } else if (character >= 0x20 && character != 0x7F) {
                builder.append(character);
            }
        }

        return builder.toString().strip();
    }

    public static String key(String source, String player, String title, String artist, String album) {
        if (title.isBlank()) {
            return "";
        }

        return (source + ':' + player + ':' + title + '|' + artist + '|' + album)
            .toLowerCase(Locale.ROOT);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
