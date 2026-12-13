package wtf.vexance.configs;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;

public final class ConfigCloud {
    private static final String base = "https://paste.rs";

    private static final String sealSalt = "rv1/remake-visuals/7f3a91";

    private static final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private ConfigCloud() {
    }

    public static String seal(String payload) {
        try {
            byte[] data = payload.getBytes(StandardCharsets.UTF_8);
            byte[] stream = keystream(sealSalt, data.length);

            for (int i = 0; i < data.length; i++) {
                data[i] ^= stream[i];
            }

            return "rv1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(data);
        } catch (Exception exception) {
            System.out.println("[Vexance] seal не вышел: " + exception);
            return "";
        }
    }

    public static String unseal(String sealed) {
        try {
            byte[] data = Base64.getUrlDecoder().decode(sealed.trim());
            byte[] stream = keystream(sealSalt, data.length);

            for (int i = 0; i < data.length; i++) {
                data[i] ^= stream[i];
            }

            return new String(data, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return "";
        }
    }

    private static byte[] keystream(String key, int length) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] stream = new byte[length];
        byte[] seed = key.getBytes(StandardCharsets.UTF_8);
        int filled = 0;

        for (int block = 0; filled < length; block++) {
            digest.update(seed);
            digest.update((byte) block);
            digest.update((byte) (block >>> 8));
            byte[] chunk = digest.digest();
            int take = Math.min(32, length - filled);
            System.arraycopy(chunk, 0, stream, filled, take);
            filled += take;
        }

        return stream;
    }

    public static String share(String payload) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "text/plain; charset=utf-8")
                .POST(HttpRequest.BodyPublishers
                    .ofString(payload, StandardCharsets.UTF_8))
                .build();

            HttpResponse<String> response = http.send(request,
                HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() / 100 != 2) {
                System.out.println("[Vexance] шаринг не лёг: " + response.statusCode());
                return null;
            }

            String url = response.body().trim();

            if (!url.startsWith(base + "/")) {
                return null;
            }

            return "vexance-" + url.substring(base.length() + 1).trim();
        } catch (Exception exception) {
            System.out.println("[Vexance] шаринг сорвался: " + exception);
            return null;
        }
    }

    public static String fetch(String code) {
        if (code == null || code.isBlank() || !code.startsWith("vexance-")) {
            return null;
        }

        String id = code.substring("vexance-".length()).trim();

        if (id.isEmpty() || id.length() > 64 || !id.matches("[A-Za-z0-9_-]+")) {
            return null;
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/" + id))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

            HttpResponse<String> response = http.send(request,
                HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() / 100 != 2) {
                return null;
            }

            String body = response.body();

            if (body.startsWith("rv1:")) {
                body = unseal(body);

                if (!body.startsWith("{")) {

                    return null;
                }
            }

            return body;
        } catch (Exception exception) {
            System.out.println("[Vexance] активация сорвалась: " + exception);
            return null;
        }
    }
}
