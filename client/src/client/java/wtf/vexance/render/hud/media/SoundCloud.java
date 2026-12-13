package wtf.vexance.render.hud.media;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SoundCloud {
    public record Stream(String url, boolean hls) {
        public boolean playable() {
            return url != null && !url.isEmpty();
        }
    }

    public record Track(long id, String title, String artist, String artUrl, String permalink,
        long durationMs) {
        public boolean valid() {
            return id > 0L && !title.isBlank() && durationMs > 0L;
        }
    }

    private static final String api = "https://api-v2.soundcloud.com";
    private static final String homeUrl = "https://soundcloud.com/";
    private static final Pattern clientIdPattern = Pattern.compile(
        "client_id\\W{0,6}([A-Za-z0-9]{28,44})");
    private static final Pattern assetPattern = Pattern.compile(
        "https://a-v2\\.sndcdn\\.com/assets/[A-Za-z0-9_.,-]+\\.js");
    private static final long cacheLifetimeMs = 14L * 24L * 3600L * 1000L;
    private static final String userAgent = "Vexance/1.0";

    private static volatile String clientId;
    private static volatile HttpClient client;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "vexance-soundcloud");
        thread.setDaemon(true);
        return thread;
    });

    private SoundCloud() {
    }

    public static void search(String query, Consumer<List<Track>> done, Consumer<String> fail) {
        executor.execute(() -> {
            try {
                done.accept(searchNow(query));
            } catch (Exception exception) {
                fail.accept(message(exception));
            }
        });
    }

    public static void stream(Track track, Consumer<Stream> done, Consumer<String> fail) {
        executor.execute(() -> {
            try {
                done.accept(streamNow(track));
            } catch (Exception exception) {
                fail.accept(message(exception));
            }
        });
    }

    private static List<Track> searchNow(String query) throws Exception {
        try {
            return parseTracks(apiGet(searchUrl(query, clientId())));
        } catch (ExpiredException exception) {
            resetId();
            return parseTracks(apiGet(searchUrl(query, clientId())));
        }
    }

    private static Stream streamNow(Track track) throws Exception {
        try {
            return streamFor(track, clientId());
        } catch (ExpiredException exception) {
            resetId();
            return streamFor(track, clientId());
        }
    }

    private static Stream streamFor(Track track, String id) throws Exception {
        JsonObject info = apiGet(api + "/tracks/" + track.id() + "?client_id=" + id);

        if (text(info, "policy").equals("SNIP")) {
            throw new IOException("у трека только снип");
        }

        JsonObject trans = progressiveMp3(info);

        if (trans != null) {
            return new Stream(resolvedUrl(trans, id), false);
        }

        trans = hlsMp4(info);

        if (trans != null) {
            String playlist = resolvedUrl(trans, id);
            String body = playlistBody(playlist);

            if (Hls.hasDrm(body)) {
                throw new IOException("трек защищён drm");
            }

            if (body.contains("/preview/")) {
                throw new IOException("у трека только снип");
            }

            return new Stream(playlist, true);
        }

        throw new IOException("у трека нет потока");
    }

    private static String resolvedUrl(JsonObject trans, String id) throws Exception {
        String transUrl = text(trans, "url");
        String link = transUrl + (transUrl.indexOf('?') >= 0 ? "&" : "?") + "client_id=" + id;
        JsonObject resolved = apiGet(link);

        if (!resolved.has("url")) {
            throw new IOException("поток не найден");
        }

        return resolved.get("url").getAsString();
    }

    private static String playlistBody(String url) throws Exception {
        HttpResponse<InputStream> response = send(url);

        try (InputStream body = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("плейлист недоступен: " + response.statusCode());
            }

            return new String(body.readAllBytes(), StandardCharsets.UTF_8);
        }
    }


    private static String searchUrl(String query, String id) {
        return api + "/search/tracks?q=" + encode(query) + "&client_id=" + id + "&limit=20";
    }

    private static String resolveStream(Track track, String id) throws Exception {
        JsonObject info = apiGet(api + "/tracks/" + track.id() + "?client_id=" + id);
        JsonObject trans = progressiveMp3(info);

        if (trans == null) {
            throw new IOException("у трека нет mp3-потока");
        }

        String transUrl = text(trans, "url");
        String link = transUrl + (transUrl.indexOf('?') >= 0 ? "&" : "?") + "client_id=" + id;
        JsonObject resolved = apiGet(link);

        if (!resolved.has("url")) {
            throw new IOException("поток не найден");
        }

        return resolved.get("url").getAsString();
    }

    private static JsonObject progressiveMp3(JsonObject track) {
        JsonElement media = track.get("media");

        if (media == null || !media.isJsonObject()) {
            return null;
        }

        JsonElement transcodings = media.getAsJsonObject().get("transcodings");

        if (transcodings == null || !transcodings.isJsonArray()) {
            return null;
        }

        for (JsonElement item : transcodings.getAsJsonArray()) {
            if (!item.isJsonObject()) {
                continue;
            }

            JsonObject trans = item.getAsJsonObject();
            JsonElement format = trans.get("format");
            String mime = format != null && format.isJsonObject()
                ? text(format.getAsJsonObject(), "mime_type") : "";
            String protocol = format != null && format.isJsonObject()
                ? text(format.getAsJsonObject(), "protocol") : "";

            if (mime.contains("mpeg") && protocol.equals("progressive")
                && !text(trans, "url").isEmpty()) {
                return trans;
            }
        }

        return null;
    }

    private static JsonObject hlsMp4(JsonObject track) {
        JsonElement media = track.get("media");

        if (media == null || !media.isJsonObject()) {
            return null;
        }

        JsonElement transcodings = media.getAsJsonObject().get("transcodings");

        if (transcodings == null || !transcodings.isJsonArray()) {
            return null;
        }

        JsonObject best = null;
        boolean bestSquare = false;

        for (JsonElement item : transcodings.getAsJsonArray()) {
            if (!item.isJsonObject()) {
                continue;
            }

            JsonObject trans = item.getAsJsonObject();
            JsonElement format = trans.get("format");
            String mime = format != null && format.isJsonObject()
                ? text(format.getAsJsonObject(), "mime_type") : "";
            String protocol = format != null && format.isJsonObject()
                ? text(format.getAsJsonObject(), "protocol") : "";
            String preset = text(trans, "preset");

            if (protocol.equals("hls") && mime.contains("mp4") && !text(trans, "url").isEmpty()) {
                boolean square = preset.contains("160k");

                if (best == null || square && !bestSquare) {
                    best = trans;
                    bestSquare = square;
                }
            }
        }

        return best;
    }

    private static List<Track> parseTracks(JsonObject root) {
        List<Track> tracks = new ArrayList<>();
        JsonElement collection = root.get("collection");

        if (collection == null || !collection.isJsonArray()) {
            return tracks;
        }

        for (JsonElement item : collection.getAsJsonArray()) {
            if (!item.isJsonObject()) {
                continue;
            }

            JsonObject object = item.getAsJsonObject();
            long id = number(object, "id");
            String title = text(object, "title");

            if (id <= 0L || title.isEmpty()) {
                continue;
            }

            String policy = text(object, "policy");

            if (policy.equals("SNIP") || policy.equals("BLOCK")) {
                continue;
            }

            String artist = publisherArtist(object, text(object, "username"));
            tracks.add(new Track(id, title, artist, artFor(object),
                text(object, "permalink_url"), number(object, "duration")));
        }

        return tracks;
    }

    private static String artFor(JsonObject track) {
        String art = text(track, "artwork_url");

        if (art.isBlank()) {
            JsonElement user = track.get("user");

            if (user != null && user.isJsonObject()) {
                art = text(user.getAsJsonObject(), "avatar_url");
            }
        }

        if (art.endsWith("-large.jpg")) {
            art = art.substring(0, art.length() - "-large.jpg".length()) + "-t500x500.jpg";
        }

        return art;
    }

    private static String publisherArtist(JsonObject track, String fallback) {
        JsonElement metadata = track.get("publisher_metadata");

        if (metadata != null && metadata.isJsonObject()) {
            String artist = text(metadata.getAsJsonObject(), "artist");

            if (!artist.isEmpty()) {
                return artist;
            }
        }

        return fallback;
    }

    private static JsonObject apiGet(String url) throws Exception {
        HttpResponse<InputStream> response = send(url);

        if (response.statusCode() == 400 || response.statusCode() == 401
            || response.statusCode() == 403) {
            response.body().close();
            throw new ExpiredException();
        }

        try (InputStream body = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("soundcloud ответил " + response.statusCode());
            }

            return JsonParser.parseString(new String(body.readAllBytes(),
                StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static synchronized String clientId() throws Exception {
        if (clientId != null) {
            return clientId;
        }

        String cached = readCache();

        if (cached != null) {
            clientId = cached;
            return clientId;
        }

        clientId = discover();
        writeCache(clientId);
        return clientId;
    }

    private static synchronized void resetId() {
        clientId = null;
        deleteCache();
    }

    private static String discover() throws Exception {
        HttpResponse<InputStream> home = send(homeUrl);

        try (InputStream body = home.body()) {
            if (home.statusCode() < 200 || home.statusCode() >= 300) {
                throw new IOException("soundcloud недоступен");
            }

            return fromAssets(new String(body.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static String fromAssets(String html) throws Exception {
        Matcher matcher = assetPattern.matcher(html);
        int tries = 0;

        while (matcher.find() && tries < 10) {
            tries++;

            try (InputStream asset = send(matcher.group()).body()) {
                Matcher ids = clientIdPattern.matcher(
                    new String(asset.readAllBytes(), StandardCharsets.UTF_8));

                if (ids.find()) {
                    return ids.group(1);
                }
            } catch (Exception ignored) {
            }
        }

        throw new IOException("client_id не найден");
    }

    private static HttpResponse<InputStream> send(String url) throws IOException,
        InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(10L))
            .header("User-Agent", userAgent)
            .GET()
            .build();
        return httpClient().send(request, HttpResponse.BodyHandlers.ofInputStream());
    }

    private static HttpClient httpClient() {
        HttpClient existing = client;

        if (existing != null) {
            return existing;
        }

        synchronized (SoundCloud.class) {
            if (client == null) {
                client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.ALWAYS)
                    .build();
            }

            return client;
        }
    }

    private static Path cachePath() {
        return FabricLoader.getInstance().getConfigDir().resolve("vexance")
            .resolve("soundcloud.json");
    }

    private static String readCache() {
        try {
            Path path = cachePath();

            if (!Files.isRegularFile(path)) {
                return null;
            }

            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();

            if (root.get("ts").getAsLong() + cacheLifetimeMs < System.currentTimeMillis()) {
                return null;
            }

            String id = root.get("client_id").getAsString();
            return id.isEmpty() ? null : id;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void writeCache(String id) {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("client_id", id);
            root.addProperty("ts", System.currentTimeMillis());
            Path path = cachePath();
            Files.createDirectories(path.getParent());
            Files.writeString(path, root.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static void deleteCache() {
        try {
            Files.deleteIfExists(cachePath());
        } catch (Exception ignored) {
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String text(JsonObject object, String key) {
        JsonElement element = object.get(key);

        if (element != null && element.isJsonPrimitive()) {
            return element.getAsString();
        }

        return "";
    }

    private static long number(JsonObject object, String key) {
        JsonElement element = object.get(key);

        if (element != null && element.isJsonPrimitive()) {
            try {
                return element.getAsLong();
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }

        return 0L;
    }

    private static String message(Exception exception) {
        String text = exception.getMessage();
        return text == null || text.isEmpty()
            ? exception.getClass().getSimpleName() : text;
    }

    private static final class ExpiredException extends Exception {
        private ExpiredException() {
        }
    }
}
