package wtf.vexance.render.hud.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MediaLyrics {
    public record Line(long startMs, String text) {
    }

    public record Word(long startMs, long endMs, int offset, String text) {
    }

    public record WordLine(long startMs, long endMs, String text, List<Word> words) {
    }

    public record Karaoke(String text, String prefix, String active, String suffix) {
    }

    private record Result(String trackKey, List<Line> lines, String plain,
        List<WordLine> wordLines) {
    }

    private static final int maxResults = 8;
    private static final Pattern timestamp = Pattern.compile("\\d+:\\d+(\\.\\d+)?");
    private static final Pattern offset = Pattern.compile(
        "\\[offset:\\s*([+-]?\\d+(?:\\.\\d+)?)\\]", Pattern.CASE_INSENSITIVE);

    private static final Pattern wordTag = Pattern.compile("<[^>]{1,10}>");

    private static final Map<String, Result> cache = Collections.synchronizedMap(
        new LinkedHashMap<>(8, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Result> eldest) {
                return size() > maxResults;
            }
        });

    private static volatile String key = "";
    private static volatile List<Line> lines = List.of();
    private static volatile List<WordLine> wordLines = List.of();
    private static volatile String plain = "";
    private static volatile ExecutorService executor;

    private MediaLyrics() {
    }

    public static void update(MediaSnapshot snapshot) {
        if (!snapshot.active()) {
            if (!key.isEmpty()) {
                key = "";
                lines = List.of();
                wordLines = List.of();
                plain = "";
            }

            return;
        }

        String trackKey = snapshot.key();

        if (trackKey.equals(key)) {
            return;
        }

        key = trackKey;
        lines = List.of();
        wordLines = List.of();
        plain = "";

        Result cached = cache.get(trackKey);

        if (cached != null) {
            lines = cached.lines();
            wordLines = cached.wordLines();
            plain = cached.plain();
            return;
        }

        String title = snapshot.title();

        if (title.isBlank()) {
            cache.put(trackKey, new Result(trackKey, List.of(), "", List.of()));
            return;
        }

        String artist = snapshot.artist().isBlank() ? snapshot.album() : snapshot.artist();
        String album = snapshot.album();
        long durationSec = Math.max(0L, snapshot.durationMs() + 500L) / 1000L;

        executor().execute(() -> runFetch(trackKey, artist, title, album, durationSec));
    }

    public static String key() {
        return key;
    }

    public static List<Line> lines() {
        return lines;
    }

    public static boolean hasSynced() {
        return !lines.isEmpty() || !wordLines.isEmpty();
    }

    public static Karaoke karaoke(String trackKey, long positionMs) {
        if (trackKey == null || !trackKey.equals(key)) {
            return null;
        }

        List<WordLine> current = wordLines;
        WordLine active = null;

        for (WordLine line : current) {
            if (line.startMs() <= positionMs) {
                active = line;
            } else {
                break;
            }
        }

        if (active == null) {
            return null;
        }

        for (Word word : active.words()) {
            if (positionMs >= word.startMs() && positionMs < word.endMs()) {
                return new Karaoke(active.text(),
                    active.text().substring(0, word.offset()),
                    active.text().substring(word.offset(),
                        word.offset() + word.text().length()),
                    active.text().substring(word.offset() + word.text().length()));
            }
        }

        return new Karaoke(active.text(), active.text(), "", "");
    }

    public static String lineAt(String trackKey, long positionMs) {
        if (trackKey == null || !trackKey.equals(key)) {
            return "";
        }

        if (!lines.isEmpty()) {
            String found = "";

            for (Line line : lines) {
                if (line.startMs() <= positionMs) {
                    found = line.text();
                } else {
                    break;
                }
            }

            return found;
        }

        if (!plain.isEmpty()) {
            int cut = plain.indexOf('\n');
            return cut < 0 ? plain : plain.substring(0, cut).strip();
        }

        return "";
    }

    private static void runFetch(String trackKey, String artist, String title, String album,
        long durationSec) {

        List<WordLine> words = loadLrcmux(artist, title);

        if (!words.isEmpty()) {
            Result result = new Result(trackKey, List.of(), "", words);
            cache.put(trackKey, result);

            if (trackKey.equals(key)) {
                wordLines = result.wordLines();
            }

            return;
        }

        JsonObject found = getJson("https://lrclib.net/api/get?artist_name="
            + encode(artist) + "&track_name=" + encode(title)
            + (album.isBlank() ? "" : "&album_name=" + encode(album))
            + "&duration=" + durationSec);

        if (found == null) {
            JsonArray results = getJsonArray("https://lrclib.net/api/search?track_name="
                + encode(title) + (artist.isBlank() ? "" : "&artist_name=" + encode(artist)));

            if (results == null || results.isEmpty()) {
                results = getJsonArray("https://lrclib.net/api/search?q="
                    + encode((title + " " + artist).strip()));
            }

            found = pickSearch(results);

            if (found == null) {
                cache.put(trackKey, new Result(trackKey, List.of(), "", List.of()));
                return;
            }
        }

        List<Line> parsed = parseLrc(asString(found, "syncedLyrics"));
        String plainText = asString(found, "plainLyrics");
        Result result = new Result(trackKey, parsed, plainText == null ? "" : plainText.strip(),
            List.of());
        cache.put(trackKey, result);

        if (trackKey.equals(key)) {
            lines = result.lines();
            plain = result.plain();
        }
    }

    private static List<WordLine> loadLrcmux(String artist, String title) {
        JsonObject root = getJson("https://api.lrcmux.dev/get?artist=" + encode(artist)
            + "&title=" + encode(title) + "&level=word&strict=true&format=json");

        if (root == null || !root.has("lines") || !root.get("lines").isJsonArray()) {
            return List.of();
        }

        List<WordLine> result = new ArrayList<>();

        for (JsonElement element : root.getAsJsonArray("lines")) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject node = element.getAsJsonObject();
            String text = asString(node, "text");
            long start = optMs(node, "start");
            long end = optMs(node, "end");

            if (text == null || text.isBlank() || start < 0L || end < start) {
                continue;
            }

            List<Word> words = mapWords(text.strip(), node.has("words")
                && node.get("words").isJsonArray() ? node.getAsJsonArray("words") : null);

            if (!words.isEmpty()) {
                result.add(new WordLine(start, end, text.strip(), words));
            }
        }

        return result.isEmpty() ? List.of() : result;
    }

    private static List<Word> mapWords(String text, JsonArray words) {
        if (words == null || words.isEmpty()) {
            return List.of();
        }

        List<Word> result = new ArrayList<>();
        String lower = text.toLowerCase();
        int cursor = 0;

        for (JsonElement element : words) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject node = element.getAsJsonObject();
            String wordText = asString(node, "text");

            if (wordText == null || wordText.isBlank()) {
                continue;
            }

            long start = optMs(node, "start");
            long end = optMs(node, "end");

            if (start < 0L || end < start) {
                continue;
            }

            int index = text.indexOf(wordText, cursor);

            if (index < 0) {
                index = lower.indexOf(wordText.toLowerCase(), cursor);
            }

            if (index < 0) {

                return List.of();
            }

            cursor = index + wordText.length();
            result.add(new Word(start, end, index, text.substring(index, cursor)));
        }

        return result;
    }

    private static long optMs(JsonObject node, String name) {
        if (!node.has(name) || node.get(name).isJsonNull()) {
            return -1L;
        }

        try {
            return node.get(name).getAsLong();
        } catch (Exception exception) {
            return -1L;
        }
    }

    private static JsonObject pickSearch(JsonArray results) {
        if (results == null) {
            return null;
        }

        JsonObject withSync = null;
        JsonObject withPlain = null;

        for (JsonElement element : results) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject item = element.getAsJsonObject();
            String synced = asString(item, "syncedLyrics");
            String plainText = asString(item, "plainLyrics");

            if (synced != null && !synced.isBlank() && withSync == null) {
                withSync = item;
            }

            if (plainText != null && !plainText.isBlank() && withPlain == null) {
                withPlain = item;
            }

            if (withSync != null) {
                break;
            }
        }

        return withSync != null ? withSync : withPlain;
    }

    private static JsonObject getJson(String url) {
        byte[] data = MediaArtLoader.httpGet(url, 2 * 1024 * 1024);

        if (data == null || data.length == 0) {
            return null;
        }

        try {
            JsonElement element = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));

            if (element.isJsonObject()) {
                return element.getAsJsonObject();
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static JsonArray getJsonArray(String url) {
        byte[] data = MediaArtLoader.httpGet(url, 2 * 1024 * 1024);

        if (data == null || data.length == 0) {
            return null;
        }

        try {
            JsonElement element = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));

            if (element.isJsonArray()) {
                return element.getAsJsonArray();
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static String asString(JsonObject object, String name) {
        if (object == null || !object.has(name) || object.get(name).isJsonNull()) {
            return null;
        }

        try {
            return object.get(name).getAsString();
        } catch (Exception exception) {
            return null;
        }
    }

    private static List<Line> parseLrc(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }

        List<Line> result = new ArrayList<>();
        long offsetMs = globalOffset(value);

        for (String raw : value.split("\n+")) {
            String rest = raw.strip();
            List<Long> times = new ArrayList<>();
            boolean textLine = false;

            while (rest.startsWith("[")) {
                int end = rest.indexOf(']');

                if (end <= 1) {
                    rest = "";
                    break;
                }

                String tag = rest.substring(1, end).strip();
                rest = rest.substring(end + 1);

                if (timestamp.matcher(tag).matches()) {
                    long ms = parseTimestamp(tag);

                    if (ms < 0) {
                        textLine = false;
                        break;
                    }

                    times.add(ms + offsetMs);
                    textLine = true;
                    continue;
                }

                if (tag.toLowerCase().startsWith("offset:")) {
                    offsetMs += parseOffsetValue(tag.substring(7));
                    continue;
                }

                textLine = false;
                break;
            }

            if (!textLine) {
                continue;
            }

            String text = wordTag.matcher(rest).replaceAll("").strip();

            if (text.isEmpty()) {
                continue;
            }

            for (long at : times) {
                result.add(new Line(at, text));
            }
        }

        result.sort(Comparator.comparingLong(Line::startMs));
        return result;
    }

    private static long globalOffset(String value) {
        Matcher matcher = offset.matcher(value);
        long total = 0L;
        int guard = 0;

        while (matcher.find() && guard < 4) {
            total += parseOffsetValue(matcher.group(1));
            guard++;
        }

        return total;
    }

    private static long parseOffsetValue(String value) {
        try {
            String digits = value.strip().replace("+", "");
            boolean negative = digits.startsWith("-");
            digits = digits.replace("-", "");
            float ms = Float.parseFloat(digits) * 1000.0F;
            return negative ? -(long) ms : (long) ms;
        } catch (Exception exception) {
            return 0L;
        }
    }

    private static long parseTimestamp(String tag) {
        try {
            String[] parts = tag.split(":", 2);
            long minutes = Long.parseLong(parts[0].strip());
            String[] secondsParts = parts[1].strip().split("\\.");
            long seconds = Long.parseLong(secondsParts[0]);
            long fraction = 0L;

            if (secondsParts.length > 1) {
                String fractionText = secondsParts[1];

                if (fractionText.length() == 1) {
                    fractionText += "00";
                } else if (fractionText.length() == 2) {
                    fractionText += "0";
                } else {
                    fractionText = fractionText.substring(0, 3);
                }

                fraction = Long.parseLong(fractionText);
            }

            return minutes * 60_000L + seconds * 1000L + fraction;
        } catch (Exception exception) {
            return -1L;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private static ExecutorService executor() {
        ExecutorService current = executor;

        if (current == null) {
            synchronized (MediaLyrics.class) {
                current = executor;

                if (current == null) {
                    current = Executors.newSingleThreadExecutor(runnable -> {
                        Thread thread = new Thread(runnable, "vexance-lyrics");
                        thread.setDaemon(true);
                        return thread;
                    });
                    executor = current;
                }
            }
        }

        return current;
    }
}
