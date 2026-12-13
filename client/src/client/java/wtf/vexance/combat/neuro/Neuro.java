package wtf.vexance.combat.neuro;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

public final class Neuro {
    public static final int minSamples = 600;
    public static final int minEpochs = 10;
    public static final int maxEpochs = 400;
    public static final int minSeeds = 1;
    public static final int maxSeeds = 8;

    private static final String defaultModel = "default";
    private static final String trainedModel = "trained";
    private static final int defaultEpochs = 25;
    private static final int defaultSeeds = 1;
    private static final long samplesRefreshMs = 2000L;
    private static final long modelsRefreshMs = 4000L;
    private static final int lossHistoryLimit = 512;
    private static final float rowsPerMinute = 1200.0F;

    private static final NeuroRecorder recorder = new NeuroRecorder();
    private static final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "neuro-io");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile NeuroModel activeModel;
    private static volatile String activeModelName = defaultModel;
    private static volatile boolean training;
    private static volatile float trainingProgress;
    private static volatile int trainingEpoch;
    private static volatile int trainingSeed = 1;
    private static volatile float trainingLoss;
    private static volatile String trainingStatus = "";
    private static volatile boolean trainingStopped;
    private static volatile NeuroTrainer trainer;
    private static volatile int datasetSamplesCache = -1;
    private static volatile long datasetSamplesAt;
    private static volatile int fakeDatasetRowsCache;
    private static volatile List<ModelEntry> modelsCache = List.of();
    private static volatile long modelsCacheAt;
    private static int epochs = defaultEpochs;
    private static int seeds = defaultSeeds;
    private static final float[] lossHistory = new float[lossHistoryLimit];
    private static volatile int lossCount;

    private Neuro() {
    }

    static Path neuroDirectory() {
        return FabricLoader.getInstance().getConfigDir().resolve("vexance").resolve("neuro");
    }

    static Path trainerDirectory() {
        return neuroDirectory().resolve("trainer");
    }

    static Path dataDirectory() {
        return neuroDirectory().resolve("data");
    }

    public static void onTick(MinecraftClient client) {
        recorder.recordTick();

        if (!recorder.isRecording()) {
            return;
        }

        if (recorder.recordedRows() >= requiredRows()) {
            recorder.stopRecording();

            if (recorder.isFakeSession()) {
                trainingStatus = "набрал 30 сек боя с фейком, запись остановлена";
                chat("NeuroAura: хватит — 30 сек боя с фейком записано (" + minSamples
                    + " строк). Теперь нажми «Обучить».");
            } else {
                trainingStatus = "набрал 30 сек боя, запись остановлена";
                chat("NeuroAura: хватит — 30 сек боя записано (" + minSamples
                    + " строк). Теперь нажми «Обучить».");
            }
        }
    }

    public static int requiredRows() {
        return minSamples;
    }

    public static boolean fakeSessionActive() {
        return recorder.isFakeSession() || fakeDatasetRows() >= minSamples;
    }

    public static int fakeDatasetRows() {
        return fakeDatasetRowsCache;
    }

    private static boolean nearbyFakePlayer() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return false;
        }

        for (net.minecraft.entity.Entity entity : client.world.getEntities()) {
            if (entity instanceof FakePlayerEntity fake
                && fake.isAlive() && fake.distanceTo(client.player) <= 6.0F) {
                return true;
            }
        }

        return false;
    }

    public static void onAttack(LivingEntity target) {
        recorder.onAttack(target);
    }

    public static void initialize() {
        loadActiveName();
        activeModel = loadModel(activeModelName);
        if (activeModel == null && !defaultModel.equals(activeModelName)) {
            activeModelName = defaultModel;
            activeModel = loadModel(defaultModel);
        }
    }

    public static boolean hasModel() {
        return activeModel != null;
    }

    public static boolean trainedModelActive() {
        return activeModel != null && !defaultModel.equals(activeModelName);
    }

    public static NeuroModel activeModel() {
        return activeModel;
    }

    public static String activeModelName() {
        return activeModelName;
    }

    public static List<String> modelNames() {
        ArrayList<String> names = new ArrayList<>();
        names.add(defaultModel);

        try (var files = Files.list(neuroDirectory())) {
            files.filter(path -> path.getFileName().toString().endsWith(".json"))
                .map(path -> path.getFileName().toString().replaceFirst("\\.json$", ""))
                .filter(name -> !defaultModel.equals(name))
                .sorted()
                .forEach(names::add);
        } catch (Exception ignored) {
        }

        return names;
    }

    public static List<ModelEntry> models() {
        long now = System.currentTimeMillis();
        if (now - modelsCacheAt > modelsRefreshMs) {
            modelsCacheAt = now;
            ArrayList<ModelEntry> entries = new ArrayList<>();

            for (String name : modelNames()) {
                ModelEntry entry = readModelEntry(name, name.equals(activeModelName));
                if (entry != null) {
                    entries.add(entry);
                }
            }

            modelsCache = List.copyOf(entries);
        }

        return modelsCache;
    }

    private static ModelEntry readModelEntry(String name, boolean active) {
        String json = readModelJson(name);
        if (json == null) {
            return null;
        }

        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("format") || root.get("format").getAsInt() != NeuroModel.formatVersion
                || !root.has("features") || root.get("features").getAsInt() != NeuroFeatures.count) {
                return null;
            }

            int hidden = root.has("hidden") ? root.get("hidden").getAsInt() : 0;
            int mixture = root.has("mix") ? root.get("mix").getAsInt() : 0;
            JsonObject training = root.has("training") ? root.getAsJsonObject("training") : new JsonObject();
            float validationLoss = training.has("validationLoss")
                ? training.get("validationLoss").getAsFloat() : 0.0F;
            int samples = training.has("samples") ? training.get("samples").getAsInt() : 0;
            float minutes = training.has("minutes") ? training.get("minutes").getAsFloat() : 0.0F;
            return new ModelEntry(name, active, hidden, mixture, validationLoss, samples, minutes);
        } catch (Exception exception) {
            return null;
        }
    }

    private static String readModelJson(String name) {
        if (defaultModel.equals(name)) {
            try (var stream = Neuro.class.getClassLoader()
                .getResourceAsStream("assets/vexance/neuro/default.json")) {
                return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                return null;
            }
        }

        try {
            Path file = neuroDirectory().resolve(name + ".json");
            return Files.isRegularFile(file) ? Files.readString(file) : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static NeuroModel loadModel(String name) {
        String json = readModelJson(name);
        return json == null ? null : NeuroModel.parse(json);
    }

    public static boolean selectModel(String name) {
        NeuroModel model = loadModel(name);
        if (model == null) {
            return false;
        }

        activeModelName = name;
        activeModel = model;
        modelsCacheAt = 0L;
        saveActiveName(name);
        return true;
    }

    public static void deleteModel() {
        if (defaultModel.equals(activeModelName)) {
            return;
        }

        try {
            Files.deleteIfExists(neuroDirectory().resolve(activeModelName + ".json"));
        } catch (Exception ignored) {
        }

        activeModelName = defaultModel;
        activeModel = loadModel(defaultModel);
        modelsCacheAt = 0L;
        saveActiveName(defaultModel);
        trainingStatus = "модель удалена, взял базовую";
    }

    private static void saveActiveName(String name) {
        io.execute(() -> {
            try {
                Files.createDirectories(neuroDirectory());
                Files.writeString(neuroDirectory().resolve("active.txt"), name, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        });
    }

    private static void loadActiveName() {
        try {
            Path file = neuroDirectory().resolve("active.txt");
            if (Files.isRegularFile(file)) {
                activeModelName = Files.readString(file, StandardCharsets.UTF_8).trim();
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean registerTrainedModel(String json) {
        NeuroModel model = NeuroModel.parse(json);
        if (model == null) {
            return false;
        }

        try {
            Files.createDirectories(neuroDirectory());
            Files.writeString(neuroDirectory().resolve(trainedModel + ".json"), json,
                StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return false;
        }

        activeModelName = trainedModel;
        activeModel = model;
        modelsCacheAt = 0L;
        saveActiveName(trainedModel);
        return true;
    }

    public static boolean training() {
        return training;
    }

    public static boolean recording() {
        return recorder.isRecording();
    }

    public static float trainingProgress() {
        return trainingProgress;
    }

    public static int trainingEpoch() {
        return trainingEpoch;
    }

    public static int trainingSeed() {
        return trainingSeed;
    }

    public static float trainingLoss() {
        return trainingLoss;
    }

    public static String trainingStatus() {
        return trainingStatus;
    }

    public static float[] lossHistory() {
        int count = Math.min(lossCount, lossHistory.length);
        float[] copy = new float[count];
        int start = lossCount - count;

        for (int index = 0; index < count; index++) {
            copy[index] = lossHistory[(start + index) % lossHistory.length];
        }

        return copy;
    }

    public static int recordedAttacks() {
        return recorder.attackCount();
    }

    public static int recordedSamples() {
        return recorder.recordedRows();
    }

    public static float recordedMinutes() {
        return recordedSamples() / rowsPerMinute;
    }

    public static String recordedDatasetName() {
        return recorder.datasetName();
    }

    public static int datasetSamples() {
        long now = System.currentTimeMillis();
        if (datasetSamplesCache < 0 || now - datasetSamplesAt > samplesRefreshMs) {
            datasetSamplesAt = now;
            io.execute(() -> {
                datasetSamplesCache = NeuroRecorder.countTotalUsableRows();
                fakeDatasetRowsCache = NeuroRecorder.countFakeRows();
            });
        }

        int cached = datasetSamplesCache;
        return cached < 0 ? recordedSamples() : cached;
    }

    public static float datasetMinutes() {
        return datasetSamples() / rowsPerMinute;
    }

    public static String datasetRating() {
        return NeuroRecorder.rateDatasetSize(datasetSamples());
    }

    public static List<String> datasets() {
        return NeuroRecorder.listDatasets();
    }

    public static String startRecording() {
        wtf.vexance.modules.impl.combat.Aura.instance.enabled = false;
        String error = recorder.startRecording(datasetName());
        trainingStatus = error == null ? "запись идёт, бей руками" : error;

        if (error == null) {
            if (nearbyFakePlayer()) {
                chat("NeuroAura: запись боя с фейком. Бей фейка ~30 сек (" + minSamples
                    + " строк) — остановлю сама, когда хватит.");
            } else {
                chat("NeuroAura: запись боя идёт. Бейся ~30 сек (" + minSamples
                    + " строк) — остановлю сама, когда хватит.");
            }
        }

        return error;
    }

    public static String stopRecording() {
        String summary = recorder.stopRecording();
        trainingStatus = summary;
        chat("NeuroAura: " + summary);
        return summary;
    }

    private static void chat(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null) {
            client.player.sendMessage(Text.literal(message), false);
        }
    }

    private static String datasetName() {
        return "dataset-" + Long.toString(System.currentTimeMillis() / 1000L, 36);
    }

    public static void train(boolean fromScratch) {
        if (training) {
            return;
        }

        Path initModel = null;
        if (!fromScratch && !defaultModel.equals(activeModelName)) {
            Path file = neuroDirectory().resolve(activeModelName + ".json");
            if (Files.isRegularFile(file)) {
                initModel = file;
            }
        }

        training = true;
        trainingStopped = false;
        trainingProgress = 0.0F;
        trainingEpoch = 0;
        trainingSeed = 1;
        trainingLoss = 0.0F;
        lossCount = 0;
        trainingStatus = "готовлю окружение...";
        int trainerEpochs = epochs;
        int trainerSeeds = seeds;
        Path trainerInit = initModel;
        io.execute(() -> {
            ListenerBridge bridge = new ListenerBridge();
            NeuroTrainer instance = new NeuroTrainer(trainerEpochs, trainerSeeds, trainerInit, bridge);
            trainer = instance;
            instance.run();
        });
    }

    public static void stopTraining() {
        if (!training) {
            return;
        }

        trainingStopped = true;
        NeuroTrainer instance = trainer;
        if (instance != null) {
            instance.stop();
        }

        training = false;
        trainingStatus = "остановил";
    }

    public static int epochs() {
        return epochs;
    }

    public static void setEpochs(int value) {
        epochs = Math.max(minEpochs, Math.min(maxEpochs, value));
    }

    public static int seeds() {
        return seeds;
    }

    public static void setSeeds(int value) {
        seeds = Math.max(minSeeds, Math.min(maxSeeds, value));
    }

    public record ModelEntry(
        String name,
        boolean active,
        int hidden,
        int mixture,
        float validationLoss,
        int samples,
        float minutes
    ) {
        public String summary() {
            if (this.samples <= 0) {
                return "H" + this.hidden + " · K" + this.mixture;
            }

            return String.format(Locale.ROOT, "H%d · K%d · val %.3f", this.hidden, this.mixture,
                this.validationLoss);
        }
    }

    private static final class ListenerBridge implements NeuroTrainer.Listener {
        @Override
        public void onProgress(float fraction, int epoch, float loss) {
            trainingProgress = fraction;
            trainingEpoch = epoch;
            trainingLoss = loss;
            trainingSeed = Math.min(seeds, (int) Math.floor(fraction * seeds) + 1);

            if (Float.isFinite(loss)) {
                lossHistory[lossCount % lossHistory.length] = loss;
                lossCount++;
            }
        }

        @Override
        public void onStatus(String message) {
            trainingStatus = message;
        }

        @Override
        public void onModel(String json) {
            if (registerTrainedModel(json)) {
                trainingStatus = "модель готова";
                chat("NeuroAura: модель обучена и включена. В Aura выбери ротацию «Нейро».");
            }
        }

        @Override
        public void onFinish(String error) {
            training = false;
            if (trainingStopped) {
                trainingStatus = "остановил";
            } else if (error != null) {
                trainingStatus = error;
            } else if (activeModel != null) {
                trainingStatus = "готово: val " + String.format(Locale.ROOT, "%.4f", trainingLoss);
            }
        }
    }
}
