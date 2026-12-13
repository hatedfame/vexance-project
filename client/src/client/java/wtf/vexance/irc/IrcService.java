package wtf.vexance.irc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.IrcConfig;
import wtf.vexance.config.ProtectionInfo;

public final class IrcService {
    private static final int presenceTtlSeconds = 9;
    private static final long announceIntervalMillis = 3_000L;
    private static final long pollIntervalMillis = 2_500L;
    private static final SecureRandom random = new SecureRandom();
    private static final String presenceId = randomToken();
    private static final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3))
        .version(HttpClient.Version.HTTP_1_1)
        .build();
    private static final Set<String> remoteNameHashes = ConcurrentHashMap.newKeySet();

    private static String room;
    private static String ownNameHash;
    private static String relayRoot;
    private static String serverKey;
    private static String serverName;
    private static String ownName;
    private static String announcedRoom;
    private static String announcedEndpoint;
    private static boolean announcing;
    private static boolean polling;
    private static boolean leaveRequested;
    private static long lastAnnounceMillis;
    private static long lastPollMillis;

    private IrcService() {
    }

    public static void tick(MinecraftClient client) {
        if (!IrcConfig.enabled) {
            release();
            return;
        }

        String currentServerKey = serverKey(client);

        if (currentServerKey == null || client.player == null || client.world == null) {
            release();
            return;
        }

        serverKey = currentServerKey;
        serverName = currentServerName(client);
        ownName = client.player.getName().getString();
        String currentRoom = sha256("vexance-irc-room:" + serverKey.toLowerCase(Locale.ROOT));
        String currentEndpoint = endpoint();

        if (!currentRoom.equals(room)) {
            remoteNameHashes.clear();
        }

        room = currentRoom;
        ownNameHash = sha256(currentRoom + ":" + ownName.toLowerCase(Locale.ROOT));
        relayRoot = currentEndpoint;

        long now = System.currentTimeMillis();

        if (IrcConfig.anonymize) {
            if (announcing) {
                sendLeave();
            }
        } else if (!relayRoot.isBlank() && now - lastAnnounceMillis >= announceIntervalMillis
            && !announcing) {
            lastAnnounceMillis = now;
            sendAnnounce();
        }

        if (!relayRoot.isBlank() && now - lastPollMillis >= pollIntervalMillis && !polling) {
            lastPollMillis = now;
            poll();
        }
    }

    public static void release() {
        if (announcing || leaveRequested || announcedRoom != null) {
            sendLeave();
        }

        remoteNameHashes.clear();
        room = null;
        ownNameHash = null;
        serverKey = null;
        serverName = null;
        ownName = null;
        relayRoot = null;
    }

    public static boolean isMarked(String playerName) {
        if (!IrcConfig.enabled || !IrcConfig.showMarks || playerName == null) {
            return false;
        }

        if (isFakePlayerName(playerName)) {
            return true;
        }

        if (room == null) {
            return false;
        }

        String nameHash = nameHash(playerName);

        if (remoteNameHashes.contains(nameHash)) {
            return true;
        }

        return !IrcConfig.anonymize && ownName != null
            && ownName.equalsIgnoreCase(playerName);
    }

    private static boolean isFakePlayerName(String playerName) {
        if (!"FakePlayer".equalsIgnoreCase(playerName)) {
            return false;
        }
        return wtf.vexance.ui.Modules.fakePlayer instanceof wtf.vexance.modules.impl.world.FakePlayer fakePlayer
            && fakePlayer.enabled;
    }

    public static boolean markedShimmer(String playerName) {
        return IrcConfig.shimmer && isMarked(playerName);
    }

    public static String nameHash(String playerName) {
        return sha256(room + ":" + playerName.toLowerCase(Locale.ROOT));
    }

    private static void sendAnnounce() {
        if (room == null || relayRoot == null || relayRoot.isBlank() || ownNameHash == null) {
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("room", room);
        body.addProperty("presenceId", presenceId);
        body.addProperty("nameHash", ownNameHash);
        body.addProperty("server", serverName == null ? serverKey : serverName);
        body.addProperty("minecraftName", ownName);
        body.addProperty("clientName", ProtectionInfo.getUsername());
        body.addProperty("ttlSeconds", presenceTtlSeconds);
        announcing = true;
        announcedRoom = room;
        announcedEndpoint = relayRoot;
        leaveRequested = false;
        post("/announce", body, announcedEndpoint).whenComplete((response, error) ->
            announcing = false);
    }

    private static void sendLeave() {
        if (leaveRequested) {
            return;
        }

        String leaveRoom = announcedRoom != null ? announcedRoom : room;
        String leaveEndpoint = announcedEndpoint != null ? announcedEndpoint : relayRoot;

        if (leaveRoom == null || leaveEndpoint == null || leaveEndpoint.isBlank()) {
            announcing = false;
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("room", leaveRoom);
        body.addProperty("presenceId", presenceId);
        leaveRequested = true;
        post("/leave", body, leaveEndpoint).whenComplete((response, error) -> {
            leaveRequested = false;
            announcing = false;
            announcedRoom = null;
            announcedEndpoint = null;
        });
    }

    private static void poll() {
        if (room == null || relayRoot == null || relayRoot.isBlank()) {
            return;
        }

        String requestRoom = room;
        String requestEndpoint = relayRoot;
        polling = true;
        URI uri = URI.create(requestEndpoint + "/room/" + requestRoom);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(4))
            .GET();
        addSecurityHeaders(request);
        httpClient.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString())
            .whenComplete((response, error) -> {
                try {
                    if (error == null && response.statusCode() >= 200
                        && response.statusCode() < 300 && requestRoom.equals(room)) {
                        updateRemoteNames(response.body());
                    }
                } catch (Exception ignored) {
                } finally {
                    polling = false;
                }
            });
    }

    private static void updateRemoteNames(String body) {
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        JsonArray names = json.has("names") ? json.getAsJsonArray("names") : new JsonArray();
        Set<String> updated = ConcurrentHashMap.newKeySet();

        for (JsonElement name : names) {
            updated.add(name.getAsString());
        }

        remoteNameHashes.clear();
        remoteNameHashes.addAll(updated);
    }

    private static CompletableFuture<HttpResponse<String>> post(String path, JsonObject body,
        String endpoint) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(endpoint + path))
            .timeout(Duration.ofSeconds(4))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        addSecurityHeaders(request);
        return httpClient.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void addSecurityHeaders(HttpRequest.Builder request) {
        String key = System.getProperty("vexance.irc.key");

        if (key == null || key.isBlank()) {
            key = System.getenv("VEXANCE_IRC_KEY");
        }

        if (key != null && !key.isBlank()) {
            request.header("X-Irc-Key", key);
        }
    }

    private static String currentServerName(MinecraftClient client) {
        if (client.getCurrentServerEntry() != null
            && client.getCurrentServerEntry().address != null
            && !client.getCurrentServerEntry().address.isBlank()) {
            return client.getCurrentServerEntry().address.trim();
        }

        if (client.getServer() != null) {
            return "singleplayer";
        }

        return "unknown";
    }

    private static String serverKey(MinecraftClient client) {
        if (client.getCurrentServerEntry() != null
            && client.getCurrentServerEntry().address != null
            && !client.getCurrentServerEntry().address.isBlank()) {
            return "server:" + client.getCurrentServerEntry().address.trim().toLowerCase(Locale.ROOT);
        }

        if (client.getServer() != null) {
            return "singleplayer";
        }

        return null;
    }

    private static String endpoint() {
        String endpoint = IrcConfig.relayEndpoint;

        if (endpoint == null || endpoint.isBlank()) {
            return "";
        }

        endpoint = endpoint.trim();

        if (endpoint.endsWith("/")) {
            endpoint = endpoint.substring(0, endpoint.length() - 1);
        }

        return endpoint;
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        StringBuilder token = new StringBuilder(bytes.length * 2);

        for (byte part : bytes) {
            token.append(Character.forDigit(part >> 4 & 0xF, 16));
            token.append(Character.forDigit(part & 0xF, 16));
        }

        return token.toString();
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);

            for (byte part : hash) {
                result.append(Character.forDigit(part >> 4 & 0xF, 16));
                result.append(Character.forDigit(part & 0xF, 16));
            }

            return result.toString();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

}
