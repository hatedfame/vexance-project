package wtf.vexance.render.cosmetica;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class Cosmetica {
    public static final String[] attachments = {"", "head", "body", "arm", "leg", "cape",
        "cloak", "elytra"};
    public static final String[] attachmentNames = {"Все", "Голова", "Тело", "Руки", "Ноги",
        "Плащ", "Накидка", "Элитра"};

    private static final String api = "https://api.cloaks.gg";
    private static final int pageSize = 30;
    private static final Gson gson = new Gson();

    private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "vexance-cosmetica");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile HttpClient client;

    public record Cosmetic(String id, String name, String attachment, String modelUrl,
        String textureUrl, String thumbnailUrl, int frames, int ticksPerFrame,
        boolean uvRotations, float[] offset) {
    }

    private static final List<Cosmetic> equipped = new CopyOnWriteArrayList<>();
    private static final Set<String> thumbnailRequests = ConcurrentHashMap.newKeySet();
    private static final Map<String, String> thumbnailUrls = new ConcurrentHashMap<>();
    private static final Path equipFile = FabricLoader.getInstance().getConfigDir()
        .resolve("vexance-cosmetica.json");
    private static boolean loaded;

    private Cosmetica() {
    }

    public static void search(String query, String attachment, int page,
        Consumer<List<Cosmetic>> done, Consumer<String> fail) {
        executor.execute(() -> {
            try {
                done.accept(searchNow(query, attachment, page));
            } catch (Exception exception) {
                fail.accept(message(exception));
            }
        });
    }

    private static List<Cosmetic> searchNow(String query, String attachment, int page)
        throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("query", query == null ? "" : query);

        if (!attachment.isEmpty()) {
            JsonArray attachments = new JsonArray();
            attachments.add(attachment);
            body.add("attachments", attachments);
        }

        body.addProperty("page", Math.max(1, page));
        body.addProperty("pageSize", pageSize);
        body.addProperty("sortBy", "most-popular");

        HttpRequest request = HttpRequest.newBuilder(URI.create(api + "/search/cosmetics"))
            .header("Content-Type", "application/json")
            .header("User-Agent", "Vexance/1.0")
            .timeout(Duration.ofSeconds(15))
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body), StandardCharsets.UTF_8))
            .build();

        JsonObject root = parseJson(send(request));
        List<Cosmetic> found = new ArrayList<>();

        if (root.has("results")) {
            for (JsonElement element : root.getAsJsonArray("results")) {
                Cosmetic cosmetic = parseEnvelope(element.getAsJsonObject());

                if (cosmetic != null && !cosmetic.uvRotations()) {
                    found.add(cosmetic);

                    if (cosmetic.thumbnailUrl() != null) {
                        thumbnailUrls.put(cosmetic.id(), cosmetic.thumbnailUrl());
                    }
                }
            }
        }

        return found;
    }

    private static Cosmetic parseEnvelope(JsonObject envelope) {
        String type = envelope.has("type") ? envelope.get("type").getAsString() : "";
        JsonObject data = null;

        if (envelope.has(type)) {
            data = envelope.getAsJsonObject(type);
        } else if (type.equals("texture_cosmetic") && envelope.has("textureCosmetic")) {
            data = envelope.getAsJsonObject("textureCosmetic");
        } else if (type.equals("animated_texture_cosmetic")
            && envelope.has("animatedTextureCosmetic")) {
            data = envelope.getAsJsonObject("animatedTextureCosmetic");
        }

        if (data == null || !data.has("id") || data.has("state")
            && data.get("state").getAsInt() != 2) {
            return null;
        }

        String attachment = data.has("attachment") && !data.get("attachment").isJsonNull()
            ? data.get("attachment").getAsString() : "";

        if (attachment.isEmpty() && (type.equals("cape") || type.equals("cloak")
            || type.equals("cosmetic"))) {
            attachment = "cape";
        }

        return new Cosmetic(data.get("id").getAsString(),
            data.has("name") ? data.get("name").getAsString() : "?", attachment,
            stringField(data, "model"), stringField(data, "texture"),
            stringField(data, "thumbnail"),
            data.has("frames") ? data.get("frames").getAsInt() : 1,
            data.has("ticksPerFrame") ? data.get("ticksPerFrame").getAsInt() : 5,
            data.has("usesUvRotations") && data.get("usesUvRotations").getAsBoolean(),
            offset(data));
    }

    private static String stringField(JsonObject data, String field) {
        return data.has(field) && !data.get(field).isJsonNull()
            ? data.get(field).getAsString() : null;
    }

    private static float[] offset(JsonObject data) {
        if (!data.has("offset") || !data.get("offset").isJsonArray()) {
            return new float[3];
        }

        JsonArray array = data.getAsJsonArray("offset");
        JsonArray source = array;

        if (array.size() == 2 && array.get(0).isJsonArray() && array.get(1).isJsonArray()) {
            JsonArray min = array.get(0).getAsJsonArray();
            JsonArray max = array.get(1).getAsJsonArray();
            source = new JsonArray();

            for (int i = 0; i < 3 && i < min.size() && i < max.size(); i++) {
                source.add((min.get(i).getAsFloat() + max.get(i).getAsFloat()) / 2.0F);
            }
        }

        float[] values = new float[3];

        for (int i = 0; i < 3 && i < source.size(); i++) {
            if (source.get(i).isJsonPrimitive() && source.get(i).getAsJsonPrimitive().isNumber()) {
                values[i] = source.get(i).getAsFloat();
            }
        }

        return values;
    }

    private static void addOffset(JsonObject data, Cosmetic cosmetic) {
        float[] offset = cosmetic.offset();
        boolean any = false;

        for (float value : offset) {
            any |= value != 0.0F;
        }

        if (any) {
            JsonArray array = new JsonArray();

            for (float value : offset) {
                array.add(value);
            }

            data.add("offset", array);
        }
    }

    private static void addThumbnail(JsonObject data, Cosmetic cosmetic) {
        if (cosmetic.thumbnailUrl() != null) {
            data.addProperty("thumbnail", cosmetic.thumbnailUrl());
        }
    }

    public static void download(Cosmetic cosmetic, Runnable done, Consumer<String> fail) {
        executor.execute(() -> {
            try {
                downloadNow(cosmetic);
                done.run();
            } catch (Exception exception) {
                fail.accept(message(exception));
            }
        });
    }

    private static void downloadNow(Cosmetic cosmetic) throws Exception {
        Path folder = folder(cosmetic.id());
        Files.createDirectories(folder);

        JsonObject data = new JsonObject();
        data.addProperty("id", cosmetic.id());
        data.addProperty("name", cosmetic.name());
        data.addProperty("attachment", cosmetic.attachment());
        data.addProperty("model", cosmetic.modelUrl());
        data.addProperty("texture", cosmetic.textureUrl());
        addThumbnail(data, cosmetic);
        data.addProperty("frames", cosmetic.frames());
        data.addProperty("ticksPerFrame", cosmetic.ticksPerFrame());
        addOffset(data, cosmetic);

        Files.writeString(folder.resolve("cosmetic.json"), gson.toJson(data),
            StandardCharsets.UTF_8);

        if (cosmetic.modelUrl() != null) {
            Files.write(folder.resolve("model.json"), binary(cosmetic.modelUrl()));
        }

        Files.write(folder.resolve("texture.png"), binary(cosmetic.textureUrl()));
        saveThumbnail(cosmetic, folder);
    }

    private static void saveThumbnail(Cosmetic cosmetic, Path folder) {
        if (cosmetic.thumbnailUrl() == null) {
            return;
        }

        try {
            Files.createDirectories(folder);
            byte[] data = binary(cosmetic.thumbnailUrl());
            Files.write(thumbnailTarget(cosmetic.id(), cosmetic.thumbnailUrl()), data);
            thumbnailUrls.put(cosmetic.id(), cosmetic.thumbnailUrl());
        } catch (Exception ignored) {
        }
    }

    public static void requestThumbnail(String id) {
        if (hasThumbnail(id) || !thumbnailRequests.add(id)) {
            return;
        }

        String known = thumbnailUrls.get(id);

        if (known != null) {
            executor.execute(() -> {
                try {
                    Files.createDirectories(folder(id));
                    Files.write(thumbnailTarget(id, known), binary(known));
                } catch (Exception exception) {
                    thumbnailRequests.remove(id);
                }
            });

            return;
        }

        executor.execute(() -> {
            try {
                Cosmetic cosmetic = parseEnvelope(parseJson(
                    binary(api + "/search/cosmetics/" + id)));

                if (cosmetic != null && cosmetic.thumbnailUrl() != null) {
                    saveThumbnail(cosmetic, folder(id));

                    if (!hasThumbnail(id)) {
                        thumbnailRequests.remove(id);
                    }
                } else {
                    thumbnailRequests.remove(id);
                }
            } catch (Exception exception) {
                thumbnailRequests.remove(id);
            }
        });
    }

    private static Path thumbnailTarget(String id, String url) {
        return folder(id).resolve(url.contains(".webp") ? "thumbnail.webp" : "thumbnail.png");
    }

    public static Path thumbnailFile(String id) {
        Path folder = folder(id);
        Path webp = folder.resolve("thumbnail.webp");

        return Files.exists(webp) ? webp : folder.resolve("thumbnail.png");
    }

    public static boolean hasThumbnail(String id) {
        return Files.exists(thumbnailFile(id));
    }

    public static boolean downloaded(String id) {
        return Files.exists(folder(id).resolve("texture.png"));
    }

    public static void delete(String id) {
        executor.execute(() -> {
            try {
                Path folder = folder(id);

                if (Files.exists(folder)) {
                    try (var walk = Files.walk(folder)) {
                        walk.sorted(java.util.Comparator.reverseOrder())
                            .forEach(path -> {
                                try {
                                    Files.deleteIfExists(path);
                                } catch (Exception ignored) {
                                }
                            });
                    }
                }
            } catch (Exception ignored) {
            }
        });
        thumbnailRequests.remove(id);
        thumbnailUrls.remove(id);
        unequip(id);
    }

    public static Path folder(String id) {
        return FabricLoader.getInstance().getConfigDir()
            .resolve("vexance/cosmetica/" + pathSafe(id));
    }

    public static String pathSafe(String id) {
        StringBuilder safe = new StringBuilder();

        for (char character : id.toCharArray()) {
            if (character == '+') {
                safe.append('.');
            } else if (character == '=') {
                safe.append("__");
            } else if (Character.isUpperCase(character)) {
                safe.append('_').append(Character.toLowerCase(character));
            } else {
                safe.append(character);
            }
        }

        return safe.toString();
    }

    public static List<Cosmetic> equipped() {
        load();
        return List.copyOf(equipped);
    }

    public static boolean worn(String id) {
        load();

        for (Cosmetic cosmetic : equipped) {
            if (cosmetic.id().equals(id)) {
                return true;
            }
        }

        return false;
    }

    public static void equip(Cosmetic cosmetic) {
        load();

        for (Cosmetic other : equipped) {
            if (other.id().equals(cosmetic.id())) {
                return;
            }
        }

        equipped.add(cosmetic);
        save();
    }

    public static void unequip(String id) {
        load();
        equipped.removeIf(cosmetic -> cosmetic.id().equals(id));
        save();
        CosmeticArt.forget(id);
        CosmeticModel.forget(id);
        CosmeticTextures.drop(id);
    }

    private static void load() {
        if (loaded) {
            return;
        }

        loaded = true;

        try {
            if (Files.exists(equipFile)) {
                JsonObject root = gson.fromJson(Files.readString(equipFile), JsonObject.class);

                if (root != null && root.has("equipped")) {
                    for (JsonElement element : root.getAsJsonArray("equipped")) {
                        Cosmetic cosmetic = parseEnvelope(element.getAsJsonObject());

                        if (cosmetic != null) {
                            equipped.add(cosmetic);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonArray list = new JsonArray();

            for (Cosmetic cosmetic : equipped) {
                JsonObject data = new JsonObject();
                data.addProperty("type", cosmetic.modelUrl() == null
                    ? "cosmetic" : "accessory");
                JsonObject self = new JsonObject();
                self.addProperty("id", cosmetic.id());
                self.addProperty("name", cosmetic.name());
                self.addProperty("attachment", cosmetic.attachment());
                self.addProperty("texture", cosmetic.textureUrl());
                self.addProperty("model", cosmetic.modelUrl());
                addThumbnail(self, cosmetic);
                self.addProperty("frames", cosmetic.frames());
                self.addProperty("ticksPerFrame", cosmetic.ticksPerFrame());
                addOffset(self, cosmetic);
                data.add(cosmetic.modelUrl() == null ? "cosmetic" : "accessory", self);
                list.add(data);
            }

            root.add("equipped", list);
            Files.createDirectories(equipFile.getParent());
            Files.writeString(equipFile, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static byte[] binary(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .header("User-Agent", "Vexance/1.0")
            .timeout(Duration.ofSeconds(30))
            .GET()
            .build();
        return send(request);
    }

    private static byte[] send(HttpRequest request) throws Exception {
        HttpResponse<byte[]> response = httpClient().send(request,
            HttpResponse.BodyHandlers.ofByteArray());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("Cosmetica: код " + response.statusCode());
        }

        return response.body();
    }

    private static JsonObject parseJson(byte[] data) {
        return gson.fromJson(new String(data, StandardCharsets.UTF_8), JsonObject.class);
    }

    private static HttpClient httpClient() {
        HttpClient existing = client;

        if (existing != null) {
            return existing;
        }

        synchronized (Cosmetica.class) {
            if (client == null) {
                client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            }

            return client;
        }
    }

    private static String message(Exception exception) {
        String text = exception.getMessage();
        return text == null || text.isBlank() ? "не вышло" : text;
    }
}
