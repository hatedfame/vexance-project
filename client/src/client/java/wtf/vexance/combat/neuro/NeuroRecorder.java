package wtf.vexance.combat.neuro;

import java.io.BufferedWriter;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

final class NeuroRecorder {
    static final int minTrainingRows = 600;
    static final int maxTargetDistance = 5;
    static final String[] featureNames = NeuroFeatures.names();

    private static final int attackTargetMemoryTicks = 60;
    private static final int flushIntervalRows = 256;
    private static final String csvHeader = buildHeader();
    private static final int csvColumnCount = csvHeader.split(",").length;

    private final ArrayBlockingQueue<String> rowQueue = new ArrayBlockingQueue<>(2048);
    private final NeuroTargetTracker tracker = new NeuroTargetTracker();
    private volatile boolean writerRunning;
    private Thread writerThread;
    private String sessionId = "";
    private int droppedRows;
    private Path datasetPath;
    private String datasetName = "session";
    private boolean recording;
    private int recordedRows;
    private int tickCounter;
    private int attackCount;
    private int rowsSinceFlush;
    private int attackedTargetId = -1;
    private int attackTick = -1;
    private boolean attackedThisTick;
    private boolean hasPreviousRotation;
    private boolean fakeSession;
    private float lastYaw;
    private float lastPitch;

    private static String buildHeader() {
        return "t,dyaw,dpitch,target,session," + String.join(",", NeuroFeatures.names()) + ",fake";
    }

    static Path dataDirectory() {
        return Neuro.neuroDirectory().resolve("data");
    }

    String datasetName() {
        return this.datasetName;
    }

    boolean isRecording() {
        return this.recording;
    }

    int recordedRows() {
        return this.recordedRows;
    }

    int attackCount() {
        return this.attackCount;
    }

    boolean isFakeSession() {
        return this.fakeSession;
    }

    String startRecording(String name) {
        if (this.recording) {
            return "Запись уже идёт: " + this.datasetName;
        }

        if (this.writerThread != null && this.writerThread.isAlive()) {
            return "Предыдущая запись ещё сохраняется.";
        }

        try {
            Path data = dataDirectory();
            Files.createDirectories(data);
            Path file = data.resolve(name + ".csv");
            boolean fresh = !Files.isRegularFile(file) || Files.size(file) == 0L;
            if (!fresh) {
                List<String> lines = Files.readAllLines(file);

                if (!lines.isEmpty() && !csvHeader.equals(lines.get(0))) {
                    return name + ".csv записан старым форматом — возьми другое имя.";
                }

                trimPartialLastLine(file);
            }

            BufferedWriter writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
            if (fresh) {
                writer.write(csvHeader + "\n");
            }

            this.datasetPath = file;
            this.datasetName = name;
            this.sessionId = UUID.randomUUID().toString();
            this.droppedRows = 0;
            this.rowQueue.clear();
            this.tickCounter = this.recordedRows = this.attackCount = 0;
            this.rowsSinceFlush = 0;
            this.attackedTargetId = this.attackTick = -1;
            this.attackedThisTick = this.hasPreviousRotation = false;
            this.fakeSession = false;
            this.recording = true;
            this.writerRunning = true;
            this.tracker.reset();
            this.writerThread = new Thread(() -> writeRows(writer), "neuro-record-writer");
            this.writerThread.setDaemon(true);
            this.writerThread.start();
            return null;
        } catch (Exception exception) {
            this.recording = false;
            return "Не открыть файл " + name + ".csv";
        }
    }

    void stopWriterThread() {
        this.writerRunning = false;

        try {
            if (this.writerThread != null && this.writerThread != Thread.currentThread()) {
                this.writerThread.join(2000L);
            }
        } catch (Exception ignored) {
        }
    }

    String stopRecording() {
        if (!this.recording) {
            return "Запись не идёт.";
        }

        this.recording = false;
        this.stopWriterThread();
        int total = countTotalUsableRows();
        String remaining = total >= minTrainingRows ? null
            : formatSeconds(minTrainingRows - total);

        if (this.fakeSession) {
            return this.datasetName + ".csv: +" + formatSeconds(this.recordedRows)
                + " боя с фейком за сессию, всего " + total + " строк (цель " + minTrainingRows
                + "), ударов " + this.attackCount + ", пропущено " + this.droppedRows
                + (remaining == null ? "" : ". До обучения не хватает ещё " + remaining);
        }

        return this.datasetName + ".csv: +" + formatSeconds(this.recordedRows) + " за сессию, всего "
            + formatSeconds(total) + " (" + rateDatasetSize(total) + "), ударов " + this.attackCount
            + ", пропущено " + this.droppedRows
            + (remaining == null ? "" : ". До обучения не хватает ещё " + remaining);
    }

    static String formatSeconds(int rows) {
        return String.format(Locale.ROOT, "%.0f сек", rows / 20.0D);
    }

    private void writeRows(BufferedWriter writer) {
        try {
            while (this.writerRunning || !this.rowQueue.isEmpty()) {
                String row = this.rowQueue.poll(200L, TimeUnit.MILLISECONDS);
                if (row != null) {
                    writer.write(row);
                    writer.write('\n');
                    if (++this.rowsSinceFlush >= flushIntervalRows) {
                        this.rowsSinceFlush = 0;
                        writer.flush();
                    }
                }
            }
        } catch (Exception exception) {
            this.writerRunning = false;
        } finally {
            try {
                writer.close();
            } catch (Exception ignored) {
            }
        }
    }

    void onAttack(LivingEntity target) {
        if (this.recording && target != null) {
            this.attackedTargetId = target.getId();
            this.attackTick = this.tickCounter;
            this.attackedThisTick = true;
        }
    }

    void recordTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || !this.recording) {
            return;
        }

        this.tickCounter++;
        RotationManager manager = RotationManager.get();
        boolean clean = !manager.isControlling();
        float yaw = client.player.getYaw();
        float pitch = client.player.getPitch();
        float yawDelta = this.hasPreviousRotation ? MathHelper.wrapDegrees(yaw - this.lastYaw) : 0.0F;
        float pitchDelta = this.hasPreviousRotation ? pitch - this.lastPitch : 0.0F;
        this.lastYaw = yaw;
        this.lastPitch = pitch;
        this.hasPreviousRotation = true;

        LivingEntity target = findTarget(client);
        if (target == null) {
            this.tracker.reset();
            this.attackedThisTick = false;
            return;
        }

        float ticksSinceAttack = this.attackTick < 0 ? 20.0F
            : Math.min(20.0F, this.tickCounter - this.attackTick);
        NeuroSnapshot snapshot = this.tracker.sample(client.player, target, yaw, pitch, ticksSinceAttack);
        boolean attacked = this.attackedThisTick;
        this.attackedThisTick = false;

        if (!clean) {
            return;
        }

        if (attacked) {
            this.attackCount++;
        }

        boolean fakeTarget = target instanceof FakePlayerEntity;
        if (fakeTarget) {
            this.fakeSession = true;
        }

        this.queueRow(yawDelta, pitchDelta, target.getId(), NeuroFeatures.build(snapshot), fakeTarget);
    }

    private LivingEntity findTarget(MinecraftClient client) {
        Vec3d eye = client.player.getEyePos();
        if (this.attackedTargetId >= 0 && this.tickCounter - this.attackTick <= attackTargetMemoryTicks
            && client.world.getEntityById(this.attackedTargetId) instanceof LivingEntity recent
            && recent.isAlive()
            && NeuroTargetTracker.distanceToBox(eye, recent.getBoundingBox()) <= maxTargetDistance) {
            return recent;
        }

        LivingEntity target = null;
        double best = maxTargetDistance;

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof LivingEntity living && living != client.player && living.isAlive()) {
                double distance = NeuroTargetTracker.distanceToBox(eye, living.getBoundingBox());
                if (distance <= best) {
                    best = distance;
                    target = living;
                }
            }
        }

        return target;
    }

    private void queueRow(float yawDelta, float pitchDelta, int targetId, float[] features,
        boolean fakeTarget) {
        StringBuilder builder = new StringBuilder(256);
        builder.append(this.tickCounter).append(',');
        appendFloat(builder, yawDelta, 4).append(',');
        appendFloat(builder, pitchDelta, 4).append(',');
        builder.append(targetId).append(',').append(this.sessionId);

        for (float feature : features) {
            builder.append(',');
            appendFloat(builder, feature, 5);
        }

        builder.append(',').append(fakeTarget ? '1' : '0');

        if (this.rowQueue.offer(builder.toString())) {
            this.recordedRows++;
        } else {
            this.droppedRows++;
        }
    }

    private static StringBuilder appendFloat(StringBuilder builder, float value, int decimals) {
        if (!Float.isFinite(value)) {
            return builder.append('0');
        }

        return builder.append(String.format(Locale.ROOT, "%." + decimals + "f", value));
    }

    private static void trimPartialLastLine(Path file) {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ,
            StandardOpenOption.WRITE)) {
            long size = channel.size();
            ByteBuffer buffer = ByteBuffer.allocate((int) Math.min(size, 8192L));
            channel.read(buffer, size - buffer.capacity());
            byte[] tail = buffer.array();

            for (int index = tail.length - 1; index >= 0; index--) {
                if (tail[index] == 10) {
                    long position = size - tail.length + index + 1L;
                    if (position < size) {
                        channel.truncate(position);
                    }

                    return;
                }
            }
        } catch (Exception ignored) {
        }
    }

    static int countFakeRows() {
        int rows = 0;

        try (Stream<Path> files = Files.list(dataDirectory())) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".csv")).toList()) {
                rows += countFakeRowsInFile(file);
            }
        } catch (Exception ignored) {
        }

        return rows;
    }

    private static int countFakeRowsInFile(Path file) {
        int fake = 0;
        int fakeIndex = -1;

        try (Stream<String> lines = Files.lines(file)) {
            Iterator<String> iterator = lines.iterator();

            while (iterator.hasNext()) {
                String line = iterator.next();

                if (line.startsWith("t,")) {
                    String[] names = line.split(",", -1);
                    fakeIndex = -1;

                    for (int index = 0; index < names.length; index++) {
                        if ("fake".equals(names[index])) {
                            fakeIndex = index;
                        }
                    }
                    continue;
                }

                if (fakeIndex < 0 || line.isBlank()) {
                    continue;
                }

                String[] fields = line.split(",", -1);
                if (fields.length > fakeIndex && "1".equals(fields[fakeIndex])) {
                    fake++;
                }
            }
        } catch (Exception ignored) {
        }

        return fake;
    }

    static String rateDatasetSize(int rows) {
        if (rows < 300) {
            return "мало";
        } else if (rows < minTrainingRows) {
            return "маловато";
        }

        return rows < 1200 ? "нормально" : "хорошо";
    }

    static int countUsableRows(String name) {
        Path file = dataDirectory().resolve(name + ".csv");
        return Files.isRegularFile(file) ? countUsableRowsInFile(file) : 0;
    }

    static int countTotalUsableRows() {
        int rows = 0;

        try (Stream<Path> files = Files.list(dataDirectory())) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".csv")).toList()) {
                rows += countUsableRowsInFile(file);
            }
        } catch (Exception ignored) {
        }

        return rows;
    }

    private static int countUsableRowsInFile(Path file) {
        return analyzeDataset(file)[0];
    }

    static int[] analyzeDataset(Path file) {
        int usable = 0;
        int broken = 0;
        int columns = csvColumnCount;
        Map<String, Integer> header = new HashMap<>();

        try (Stream<String> lines = Files.lines(file)) {
            Iterator<String> iterator = lines.iterator();

            while (iterator.hasNext()) {
                String line = iterator.next();
                if (line.isBlank()) {
                    continue;
                }

                if (line.startsWith("t,")) {
                    columns = countFields(line, ',');
                    String[] names = line.split(",", -1);
                    header.clear();

                    for (int index = 0; index < names.length; index++) {
                        header.put(names[index], index);
                    }
                    continue;
                }

                try {
                    String[] fields = line.split(",", -1);
                    if (fields.length != columns || !header.containsKey("dyaw")) {
                        throw new IllegalArgumentException();
                    }

                    boolean valid = Double.isFinite(Double.parseDouble(fields[header.get("dyaw")]))
                        && Double.isFinite(Double.parseDouble(fields[header.get("dpitch")]))
                        && Long.parseLong(fields[header.get("t")]) >= 0;

                    for (String feature : featureNames) {
                        if (!header.containsKey(feature)
                            || !Double.isFinite(Double.parseDouble(fields[header.get(feature)]))) {
                            valid = false;
                            break;
                        }
                    }

                    if (!valid) {
                        throw new IllegalArgumentException();
                    }

                    usable++;
                } catch (Exception exception) {
                    broken++;
                }
            }
        } catch (Exception ignored) {
        }

        return new int[]{usable, broken};
    }

    private static int countFields(String line, char separator) {
        int count = 1;

        for (int index = 0; index < line.length(); index++) {
            if (line.charAt(index) == separator) {
                count++;
            }
        }

        return count;
    }

    static List<String> listDatasets() {
        ArrayList<String> result = new ArrayList<>();

        try (Stream<Path> files = Files.list(dataDirectory())) {
            files.filter(path -> path.getFileName().toString().endsWith(".csv"))
                .sorted()
                .forEach(file -> {
                    int[] stats = analyzeDataset(file);
                    result.add(file.getFileName().toString().replaceFirst("\\.csv$", "")
                        + " · " + formatSeconds(stats[0]) + " · " + rateDatasetSize(stats[0])
                        + (stats[1] > 0 ? " · битых строк " + stats[1] : ""));
                });
        } catch (Exception ignored) {
        }

        return result;
    }
}
