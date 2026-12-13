package wtf.vexance.render.hud.media;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MediaArtLoader {
    private static final int maxBytes = 6 * 1024 * 1024;
    private static final int maxCache = 24;
    private static final Map<String, byte[]> cache = new LinkedHashMap<>(8, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> eldest) {
            return size() > maxCache;
        }
    };

    private static volatile HttpClient client;

    private MediaArtLoader() {
    }

    public static byte[] load(String location, String cacheKey) {
        if (location == null || location.isBlank()) {
            return null;
        }

        String key = cacheKey == null || cacheKey.isBlank() ? location : cacheKey;

        synchronized (cache) {
            byte[] cached = cache.get(key);

            if (cached != null) {
                return cached;
            }
        }

        byte[] data = read(location.strip());

        if (data != null && data.length > 0 && data.length <= maxBytes) {
            synchronized (cache) {
                cache.put(key, data);
            }

            return data;
        }

        return null;
    }

    public static byte[] httpGet(String url, int limitBytes) {
        if (url == null || url.isBlank()) {
            return null;
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(6L))
                .header("User-Agent", "Vexance/1.0 (media hud)")
                .GET()
                .build();
            HttpResponse<InputStream> response = client().send(request,
                HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                return null;
            }

            try (InputStream input = response.body()) {
                return readLimited(input, limitBytes);
            }
        } catch (Exception exception) {
            return null;
        }
    }

    private static byte[] read(String location) {
        try {
            if (location.startsWith("data:")) {
                return readDataUri(location);
            }

            URI uri;

            try {
                uri = URI.create(location);
            } catch (IllegalArgumentException exception) {
                return readFile(Path.of(location));
            }

            String scheme = uri.getScheme();

            if (scheme == null) {
                return readFile(Path.of(location));
            }

            if (scheme.equalsIgnoreCase("file")) {
                return readFile(Path.of(uri));
            }

            if (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) {
                return readHttp(uri);
            }

            if (scheme.length() == 1) {
                return readFile(Path.of(location));
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private static byte[] readFile(Path path) {
        try {
            if (!Files.isRegularFile(path) || Files.size(path) > maxBytes) {
                return null;
            }

            return Files.readAllBytes(path);
        } catch (Exception exception) {
            return null;
        }
    }

    private static byte[] readHttp(URI uri) {
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(6L))
                .header("User-Agent", "Vexance/1.0 (media hud)")
                .GET()
                .build();
            HttpResponse<InputStream> response = client().send(request,
                HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                return null;
            }

            try (InputStream input = response.body()) {
                return readLimited(input, maxBytes);
            }
        } catch (Exception exception) {
            return null;
        }
    }

    private static byte[] readDataUri(String value) {
        int comma = value.indexOf(',');

        if (comma < 0 || !value.substring(0, comma).toLowerCase().contains(";base64")) {
            return null;
        }

        try {
            byte[] data = Base64.getDecoder().decode(value.substring(comma + 1).replaceAll("\\s", ""));
            return data.length <= maxBytes ? data : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static byte[] readLimited(InputStream input, int limit) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;

        while ((read = input.read(buffer)) >= 0) {
            if (output.size() + read > limit) {
                return null;
            }

            output.write(buffer, 0, read);
        }

        return output.toByteArray();
    }

    private static HttpClient client() {
        HttpClient current = client;

        if (current == null) {
            synchronized (MediaArtLoader.class) {
                current = client;

                if (current == null) {
                    current = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(3L))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
                    client = current;
                }
            }
        }

        return current;
    }
}
