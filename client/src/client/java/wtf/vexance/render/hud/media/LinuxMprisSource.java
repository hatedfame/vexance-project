package wtf.vexance.render.hud.media;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LinuxMprisSource implements MediaSource {
    private static final String metadata = "org.mpris.MediaPlayer2.Player";
    private static final String object = "/org/mpris/MediaPlayer2";
    private static final String separator = "\u001F";
    private static final Pattern playerName = Pattern.compile(
        "org\\.mpris\\.MediaPlayer2\\.[A-Za-z0-9_.-]+");
    private static final Pattern intValue = Pattern.compile(
        "(?:u?int(?:16|32|64))\\s+(-?\\d+)");
    private static final long discoveryIntervalNs = 30_000_000_000L;

    private final String playerctl;
    private final String gdbus;
    private final String dbusSend;

    private String player;
    private long lastDiscoveryNanos;

    public LinuxMprisSource() {
        playerctl = CommandRunner.find("playerctl");
        gdbus = playerctl == null ? CommandRunner.find("gdbus") : null;
        dbusSend = playerctl == null && gdbus == null ? CommandRunner.find("dbus-send") : null;
    }

    @Override
    public String name() {
        if (playerctl != null) {
            return "MPRIS · playerctl";
        }

        if (gdbus != null) {
            return "MPRIS · gdbus";
        }

        if (dbusSend != null) {
            return "MPRIS · dbus-send";
        }

        return "MPRIS недоступен";
    }

    @Override
    public MediaSnapshot poll(long nowNanos) throws Exception {
        if (playerctl != null) {
            return pollPlayerctl(nowNanos);
        }

        if (gdbus == null && dbusSend == null) {
            return MediaSnapshot.idle(nowNanos);
        }

        return pollDbus(nowNanos);
    }

    private MediaSnapshot pollPlayerctl(long nowNanos) throws Exception {
        String format = "{{status}}" + separator
            + "{{title}}" + separator
            + "{{artist}}" + separator
            + "{{album}}" + separator
            + "{{mpris:length}}" + separator
            + "{{position}}" + separator
            + "{{mpris:artUrl}}" + separator
            + "{{playerName}}";
        CommandRunner.Result result = CommandRunner.run(2500L,
            playerctl, "metadata", "--format", format);

        if (!result.ok() || result.output().isBlank()) {
            return MediaSnapshot.idle(nowNanos);
        }

        String line = result.output().strip();
        int newline = line.indexOf('\n');

        if (newline >= 0) {
            line = line.substring(0, newline).strip();
        }

        String[] parts = line.split(Pattern.quote(separator), -1);

        if (parts.length < 7) {
            return MediaSnapshot.idle(nowNanos);
        }

        String title = MediaSnapshot.clean(parts[1]);
        String artist = MediaSnapshot.clean(parts[2]);
        String album = MediaSnapshot.clean(parts[3]);

        if (title.isEmpty()) {
            return MediaSnapshot.idle(nowNanos);
        }

        String state = MediaSnapshot.clean(parts[0]);
        String playerName = parts.length > 7 ? MediaSnapshot.clean(parts[7]) : "";
        long durationMs = parseMicros(parts[4]);
        long positionMs = parseMicros(parts[5]);
        String artUrl = MediaSnapshot.clean(parts[6]);

        return new MediaSnapshot(
            MediaSnapshot.key("mpris", playerName, title, artist, album),
            title,
            artist,
            album,
            durationMs,
            positionMs,
            state.equalsIgnoreCase("Playing"),
            artUrl,
            nowNanos
        );
    }

    private MediaSnapshot pollDbus(long nowNanos) throws Exception {
        if (player == null || nowNanos - lastDiscoveryNanos > discoveryIntervalNs) {
            discover(nowNanos);
        }

        if (player == null) {
            return MediaSnapshot.idle(nowNanos);
        }

        CommandRunner.Result result = getAll(player);

        if (!result.ok() || result.output().isBlank()) {
            player = null;
            return MediaSnapshot.idle(nowNanos);
        }

        return parseGetAll(result.output(), player, nowNanos);
    }

    private void discover(long nowNanos) throws Exception {
        lastDiscoveryNanos = nowNanos;
        CommandRunner.Result names = listNames();

        if (!names.ok() || names.output().isBlank()) {
            player = null;
            return;
        }

        Set<String> candidates = new LinkedHashSet<>();
        Matcher matcher = playerName.matcher(names.output());

        while (matcher.find()) {
            candidates.add(matcher.group());
        }

        String first = null;
        String paused = null;

        for (String candidate : candidates) {
            if (first == null) {
                first = candidate;
            }

            CommandRunner.Result result = getAll(candidate);

            if (!result.ok() || result.output().isBlank()) {
                continue;
            }

            MediaSnapshot snapshot = parseGetAll(result.output(), candidate, nowNanos);

            if (!snapshot.active()) {
                continue;
            }

            if (snapshot.playing()) {
                player = candidate;
                return;
            }

            if (paused == null) {
                paused = candidate;
            }
        }

        player = paused != null ? paused : first;
    }

    private CommandRunner.Result listNames() throws Exception {
        if (gdbus != null) {
            return CommandRunner.run(2500L,
                gdbus, "call", "--session",
                "--dest", "org.freedesktop.DBus",
                "--object-path", "/org/freedesktop/DBus",
                "--method", "org.freedesktop.DBus.ListNames");
        }

        return CommandRunner.run(2500L,
            dbusSend, "--session", "--print-reply=literal",
            "--dest=org.freedesktop.DBus",
            "/org/freedesktop/DBus",
            "org.freedesktop.DBus.ListNames");
    }

    private CommandRunner.Result getAll(String destination) throws Exception {
        if (gdbus != null) {
            return CommandRunner.run(2500L,
                gdbus, "call", "--session",
                "--dest", destination,
                "--object-path", object,
                "--method", "org.freedesktop.DBus.Properties.GetAll",
                metadata);
        }

        return CommandRunner.run(2500L,
            dbusSend, "--session", "--print-reply=literal",
            "--dest=" + destination,
            object,
            "org.freedesktop.DBus.Properties.GetAll",
            "string:" + metadata);
    }

    private static MediaSnapshot parseGetAll(String output, String playerName, long nowNanos) {
        String title = propertyString(output, "xesam:title");
        String artist = propertyString(output, "xesam:artist");
        String album = propertyString(output, "xesam:album");

        if (title.isEmpty()) {
            return MediaSnapshot.idle(nowNanos);
        }

        String state = propertyString(output, "PlaybackStatus");
        long durationMs = microsToMs(propertyLong(output, "mpris:length"));
        long positionMs = microsToMs(propertyLong(output, "Position"));
        String artUrl = propertyString(output, "mpris:artUrl");

        return new MediaSnapshot(
            MediaSnapshot.key("mpris", playerName, title, artist, album),
            title,
            artist,
            album,
            durationMs,
            positionMs,
            state.equalsIgnoreCase("Playing"),
            artUrl,
            nowNanos
        );
    }

    private static String propertyString(String output, String key) {
        int from = afterProperty(output, key);

        if (from < 0) {
            return "";
        }

        return MediaSnapshot.clean(nextQuoted(output, from));
    }

    private static long propertyLong(String output, String key) {
        int from = afterProperty(output, key);

        if (from < 0) {
            return 0L;
        }

        Matcher matcher = intValue.matcher(output);
        matcher.region(from, output.length());

        if (!matcher.find()) {
            return 0L;
        }

        try {
            return Long.parseLong(matcher.group(1));
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    private static int afterProperty(String output, String key) {
        String dbus = "string \"" + key + "\"";
        String variant = "'" + key + "'";

        int first = output.indexOf(dbus);
        int second = output.indexOf(variant);

        if (first >= 0) {
            first += dbus.length();
        }

        if (second >= 0) {
            second += variant.length();
        }

        if (first < 0) {
            return second;
        }

        if (second < 0) {
            return first;
        }

        return Math.min(first, second);
    }

    private static String nextQuoted(String text, int from) {
        int single = text.indexOf('\'', from);
        int doubleQuote = text.indexOf('"', from);
        int start;
        char quote;

        if (single < 0) {
            start = doubleQuote;
            quote = '"';
        } else if (doubleQuote < 0) {
            start = single;
            quote = '\'';
        } else if (single < doubleQuote) {
            start = single;
            quote = '\'';
        } else {
            start = doubleQuote;
            quote = '"';
        }

        if (start < 0) {
            return "";
        }

        StringBuilder builder = new StringBuilder();

        for (int i = start + 1; i < text.length(); i++) {
            char character = text.charAt(i);

            if (character == '\\' && i + 1 < text.length()) {
                char escaped = text.charAt(++i);

                switch (escaped) {
                    case 'n' -> builder.append('\n');
                    case 'r' -> builder.append('\r');
                    case 't' -> builder.append('\t');
                    case 'u' -> {
                        if (i + 4 < text.length()) {
                            try {
                                builder.append((char) Integer.parseInt(text.substring(i + 1, i + 5), 16));
                                i += 4;
                            } catch (NumberFormatException ignored) {
                                builder.append('u');
                            }
                        } else {
                            builder.append('u');
                        }
                    }
                    default -> builder.append(escaped);
                }
            } else if (character == quote) {
                break;
            } else {
                builder.append(character);
            }
        }

        return builder.toString();
    }

    private static long parseMicros(String value) {
        String text = value == null ? "" : value.strip();

        if (text.isEmpty()) {
            return 0L;
        }

        try {
            if (text.indexOf('.') >= 0) {
                return Math.max(0L, Math.round(Double.parseDouble(text) * 1000.0));
            }

            return microsToMs(Long.parseLong(text));
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    private static long microsToMs(long micros) {
        return Math.max(0L, micros / 1000L);
    }
}
