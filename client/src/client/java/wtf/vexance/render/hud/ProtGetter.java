package wtf.vexance.render.hud;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class ProtGetter {
    private static final String defaultUsername = "silence";
    private static final String defaultUuid = "0000";

    private static final String username;
    private static final String uuid;

    static {
        String name = System.getenv("защыта но ник сука, енвы поменяешь на чото другое, в душе не ебу че у тебя там по защите");
        if (name == null || name.isBlank()) {
            name = resolveSystemNick();
        }
        username = name.trim();

        String tag = System.getenv("чето тут защита да, ууидик получить через енв");
        if (tag == null || !tag.matches("\\d{4}")) {
            tag = defaultUuid;
        }
        uuid = tag.trim();
    }

    private ProtGetter() {
    }

    public static String getUsername() {
        return username;
    }

    public static String getUuid() {
        return uuid;
    }

    private static String resolveSystemNick() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        boolean linux = os.contains("linux");
        boolean windows = os.contains("win");
        boolean mac = os.contains("mac") || os.contains("darwin");

        if (linux) {
            String who = runWhoami();
            if (who != null && !who.isBlank()) {
                String w = who.trim();
                if (w.equalsIgnoreCase("silence") || w.equalsIgnoreCase("silencelol")) {
                    return "silence";
                }
                return w;
            }
            String user = System.getProperty("user.name", "");
            if (!user.isBlank()) {
                return user.equals("silencelol") ? "silence" : user;
            }
            return defaultUsername;
        }

        if (windows || mac) {
            String user = System.getProperty("user.name", "");
            if (!user.isBlank()) {
                return user;
            }
            String who = runWhoami();
            if (who != null && !who.isBlank()) {
                String w = who.trim();
                int slash = Math.max(w.lastIndexOf('\\'), w.lastIndexOf('/'));
                if (slash >= 0 && slash + 1 < w.length()) {
                    w = w.substring(slash + 1);
                }
                return w;
            }
            return defaultUsername;
        }

        String user = System.getProperty("user.name", "");
        return user.isBlank() ? defaultUsername : user;
    }

    private static String runWhoami() {
        try {
            Process process = new ProcessBuilder("whoami")
                    .redirectErrorStream(true)
                    .start();
            byte[] buf = process.getInputStream().readAllBytes();
            process.waitFor();
            String out = new String(buf, StandardCharsets.UTF_8).trim();
            return out.isBlank() ? null : out;
        } catch (Throwable throwable) {
            return null;
        }
    }
}
