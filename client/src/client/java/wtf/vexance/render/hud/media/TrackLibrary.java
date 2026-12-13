package wtf.vexance.render.hud.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import net.fabricmc.loader.api.FabricLoader;
import wtf.vexance.render.hud.MediaPlayerConfig;

public final class TrackLibrary {
    public enum Status {
        idle, loading, playing, paused, failed
    }

    private static final Path file = FabricLoader.getInstance().getConfigDir()
        .resolve("vexance").resolve("library.json");
    private static final String unmuteScript = """
        i=0
        while [ $i -lt 12 ]; do
            idx=$(pactl list sink-inputs | awk '/Sink Input #/{s=$3; sub(/#/,"",s)} /node.name = "alsa_playback.java"/{j=s} /Mute: /{m[s]=($2=="yes")} END{if(m[j])print j}')
            if [ -n "$idx" ]; then
                pactl set-sink-input-mute "$idx" 0
                echo "снял mute со входа $idx"
                exit 0
            fi
            i=$((i + 1))
            sleep 0.25
        done
        """;
    private static final Random random = new Random();
    private static final boolean windows = System.getProperty("os.name", "").toLowerCase()
        .contains("win");

    private static final List<SoundCloud.Track> favorites = new ArrayList<>();
    private static final List<SoundCloud.Track> queue = new ArrayList<>();

    private static volatile boolean loaded;
    private static volatile boolean repeat;
    private static volatile boolean shuffle;
    private static volatile SoundCloud.Track current;
    private static volatile SoundCloud.Track lastTrack;
    private static int failStreak;
    private static volatile Status status = Status.idle;
    private static volatile String error = "";
    private static volatile Playback playback;
    private static volatile int queueIndex;

    private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "vexance-library");
        thread.setDaemon(true);
        return thread;
    });

    private TrackLibrary() {
    }

    public static Status status() {
        return status;
    }

    public static String error() {
        return error;
    }

    public static SoundCloud.Track current() {
        return status == Status.idle ? null : current;
    }

    public static long positionMs() {
        Playback active = playback;
        return active == null ? 0L : active.positionMs();
    }

    public static List<SoundCloud.Track> favorites() {
        ensureLoaded();
        return List.copyOf(favorites);
    }

    public static boolean repeat() {
        return repeat;
    }

    public static boolean shuffle() {
        return shuffle;
    }

    public static void setRepeat(boolean value) {
        repeat = value;
        save();
    }

    public static void setShuffle(boolean value) {
        shuffle = value;
        save();
    }

    public static boolean isFavorite(SoundCloud.Track track) {
        ensureLoaded();
        return indexOfId(track.id()) >= 0;
    }

    public static boolean toggleFavorite(SoundCloud.Track track) {
        ensureLoaded();
        int index = indexOfId(track.id());

        if (index >= 0) {
            favorites.remove(index);
            save();
            return false;
        }

        favorites.add(track);
        save();
        return true;
    }

    public static void play(SoundCloud.Track track, List<SoundCloud.Track> context) {
        if (context != null) {
            synchronized (queue) {
                queue.clear();
                queue.addAll(context);
            }
        }

        playTrack(track);
    }

    public static void togglePause() {
        if (status == Status.idle) {
            playLast();
            return;
        }

        if (status == Status.playing) {
            Playback active = playback;

            if (active != null) {
                active.pause();
            }

            status = Status.paused;
        } else if (status == Status.paused) {
            Playback active = playback;

            if (active != null) {
                active.resume();
            }

            status = Status.playing;
        }
    }

    public static void next() {
        if (status != Status.playing && status != Status.paused) {
            return;
        }

        SoundCloud.Track track = pickNext();

        if (track == null) {
            stop();
        } else {
            playTrack(track);
        }
    }

    public static void previous() {
        if (status != Status.playing && status != Status.paused) {
            return;
        }

        SoundCloud.Track track = pickPrevious();
        playTrack(track);
    }

    public static void playLast() {
        SoundCloud.Track track = lastTrack;

        if (track != null) {
            playTrack(track);
        }
    }

    public static void stop() {
        stopCurrent();
        current = null;
        status = Status.idle;
        error = "";
    }

    public static int queueSize() {
        synchronized (queue) {
            return queue.size();
        }
    }

    private static SoundCloud.Track pickNext() {
        synchronized (queue) {
            if (queue.isEmpty()) {
                return null;
            }

            if (shuffle && queue.size() > 1) {
                int index;

                do {
                    index = random.nextInt(queue.size());
                } while (index == queueIndex);

                queueIndex = index;
            } else if (queueIndex + 1 < queue.size()) {
                queueIndex++;
            } else if (repeat) {
                queueIndex = 0;
            } else {
                return null;
            }

            return queue.get(queueIndex);
        }
    }

    private static SoundCloud.Track pickPrevious() {
        synchronized (queue) {
            if (queue.isEmpty()) {
                return null;
            }

            if (shuffle || queueIndex <= 0) {
                queueIndex = queue.size() - 1;
            } else {
                queueIndex--;
            }

            return queue.get(queueIndex);
        }
    }

    private static void playTrack(SoundCloud.Track track) {
        stopCurrent();
        current = track;
        lastTrack = track;
        status = Status.loading;
        error = "";
        save();

        synchronized (queue) {
            for (int i = 0; i < queue.size(); i++) {
                if (queue.get(i).id() == track.id()) {
                    queueIndex = i;
                    break;
                }
            }
        }

        executor.execute(() -> {
            if (current != track) {
                return;
            }

            SoundCloud.stream(track, stream -> {
                if (current == track) {
                    startPlayback(track, stream);
                }
            }, message -> {
                if (current == track) {
                    failed(track, message);
                }
            });
        });
    }

    private static synchronized void startPlayback(SoundCloud.Track track, SoundCloud.Stream stream) {
        failStreak = 0;
        boolean quiet = status == Status.paused;
        Playback launched = new Playback(track, stream.url(), stream.hls());
        playback = launched;
        status = quiet ? Status.paused : Status.playing;
        launched.start(quiet);
    }

    private static void stopCurrent() {
        Playback existing = playback;
        playback = null;

        if (existing != null) {
            existing.end();
        }
    }

    private static void finished(SoundCloud.Track track, boolean stopped) {
        if (stopped) {
            return;
        }

        executor.execute(() -> {
            if (current != track) {
                return;
            }

            SoundCloud.Track next = pickNext();

            if (next == null) {
                stop();
            } else {
                playTrack(next);
            }
        });
    }

    private static void failed(SoundCloud.Track track, String message) {
        if (current != track) {
            return;
        }

        System.out.println("[Vexance] трек не играет: " + track.title() + " — " + message);

        Playback existing = playback;
        playback = null;

        if (existing != null) {
            existing.end();
        }

        if (skippable(message) && failStreak < 8) {
            failStreak++;

            executor.execute(() -> {
                if (current != track) {
                    return;
                }

                SoundCloud.Track next = pickNext();

                if (next == null) {
                    stop();
                } else {
                    playTrack(next);
                }
            });

            return;
        }

        error = message;
        status = Status.failed;
    }

    private static boolean skippable(String message) {
        return message.contains("нет потока") || message.contains("drm")
            || message.contains("плейлист") || message.contains("сегмент")
            || message.contains("декодиров") || message.contains("кадра")
            || message.contains("снип");
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }

        synchronized (TrackLibrary.class) {
            if (loaded) {
                return;
            }

            loaded = true;

            try {
                if (!Files.isRegularFile(file)) {
                    return;
                }

                JsonObject root = JsonParser.parseString(Files.readString(file,
                    StandardCharsets.UTF_8)).getAsJsonObject();
                repeat = root.get("repeat").getAsBoolean();
                shuffle = root.get("shuffle").getAsBoolean();
                long lastId = root.get("lastId").getAsLong();
                JsonElement list = root.get("favorites");

                if (list != null && list.isJsonArray()) {
                    for (JsonElement item : list.getAsJsonArray()) {
                        if (!item.isJsonObject()) {
                            continue;
                        }

                        JsonObject object = item.getAsJsonObject();
                        long id = object.has("id") ? object.get("id").getAsLong() : 0L;
                        long duration = object.has("durationMs")
                            ? object.get("durationMs").getAsLong() : 0L;
                        SoundCloud.Track track = new SoundCloud.Track(id,
                            stringOf(object, "title"),
                            stringOf(object, "artist"),
                            stringOf(object, "artUrl"),
                            stringOf(object, "permalink"),
                            duration);

                        if (track.valid() && indexOfId(id) < 0) {
                            favorites.add(track);
                        }

                        if (track.valid() && id == lastId) {
                            lastTrack = track;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static String stringOf(JsonObject object, String key) {
        JsonElement item = object.get(key);
        return item != null && item.isJsonPrimitive() ? item.getAsString() : "";
    }

    private static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("repeat", repeat);
            root.addProperty("shuffle", shuffle);
            JsonArray list = new JsonArray();

            synchronized (TrackLibrary.class) {
                for (SoundCloud.Track track : favorites) {
                    JsonObject item = new JsonObject();
                    item.addProperty("id", track.id());
                    item.addProperty("title", track.title());
                    item.addProperty("artist", track.artist());
                    item.addProperty("artUrl", track.artUrl());
                    item.addProperty("permalink", track.permalink());
                    item.addProperty("durationMs", track.durationMs());
                    list.add(item);
                }
            }

            root.add("favorites", list);
            Files.createDirectories(file.getParent());
            Files.writeString(file, root.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static int indexOfId(long id) {
        for (int i = 0; i < favorites.size(); i++) {
            if (favorites.get(i).id() == id) {
                return i;
            }
        }

        return -1;
    }

    private static final class Playback implements Runnable {
        private final String url;
        private final boolean hls;
        private final SoundCloud.Track track;
        private volatile long positionMs;
        private volatile boolean paused;
        private volatile boolean stopped;
        private Thread thread;
        private SourceDataLine line;

        private Playback(SoundCloud.Track track, String url, boolean hls) {
            this.track = track;
            this.url = url;
            this.hls = hls;
        }

        private synchronized void start(boolean quiet) {
            paused = quiet;
            thread = new Thread(this, "vexance-playback");
            thread.setDaemon(true);
            thread.start();
        }

        private void pause() {
            paused = true;
            SourceDataLine active = line;

            if (active != null && active.isOpen()) {
                active.flush();
                active.stop();
            }
        }

        private void resume() {
            paused = false;
            SourceDataLine active = line;

            if (active != null && active.isOpen()) {
                active.start();
            }
        }

        private void end() {
            stopped = true;
            paused = false;
            closeLine();
        }

        private long positionMs() {
            return positionMs;
        }

        @Override
        public void run() {
            if (hls) {
                performHls();
            } else {
                performMp3();
            }

            if (!stopped) {
                stopped = true;

                if (positionMs <= 0) {
                    TrackLibrary.failed(track, "ни кадра аудио, скип");
                } else {
                    TrackLibrary.finished(track, false);
                }
            }
        }

        private void performHls() {
            if (FfmpegDecode.available()) {
                try {
                    performUrlPlayback();
                    return;
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception exception) {
                    System.out.println("[Vexance] ffmpeg весь трек не взял: "
                        + messageFrom(exception));
                }
            }

            try {
                Hls.Playlist playlist = Hls.load(url);
                byte[] asc = Hls.audioSpecificConfig(playlist.init());
                java.util.function.Supplier<net.sourceforge.jaad.aac.Decoder> factory =
                    () -> {
                        try {
                            return net.sourceforge.jaad.aac.Decoder.create(asc);
                        } catch (net.sourceforge.jaad.mp4.MP4Exception exception) {
                            throw new IllegalStateException(exception.getMessage(), exception);
                        }
                    };
                net.sourceforge.jaad.aac.Decoder decoder = factory.get();
                AudioFormat format = decoder.getAudioFormat();
                int rate = Math.round(format.getSampleRate());
                int channels = format.getChannels();
                long frameMs = rate <= 0 ? 23L : 1024000L / rate;
                net.sourceforge.jaad.SampleBuffer output = new net.sourceforge.jaad.SampleBuffer();
                output.setBigEndian(false);
                int badStreak = 0;
                int plans = 0;
                List<String> segments = playlist.segments();
                int index = 0;

                for (String segment : segments) {
                    if (stopped) {
                        break;
                    }

                    Hls.Plan plan = Hls.plan(Hls.segmentOf(segment));

                    if (plan == null || skipSegment(plan)) {
                        index++;
                        continue;
                    }

                    plans++;
                    int decoded = decodeSegment(factory, decoder, output, plan);

                    if (decoded < 0) {
                        badStreak++;

                        if (badStreak >= 2) {
                            ffmpegRemainder(playlist, index, rate, channels);
                            return;
                        }

                        continue;
                    }

                    if (badStreak > 0) {
                        decoder = factory.get();
                        badStreak = 0;
                    }

                    positionMs += (long) decoded * frameMs;
                    index++;
                }

                if (!stopped && positionMs <= 0 && plans == 0) {
                    throw new IOException("в плейлисте нет декодируемых сегментов");
                }
            } catch (Exception exception) {
                TrackLibrary.failed(track, messageFrom(exception));
            } finally {
                closeLine();
            }
        }

        private static String messageFrom(Exception exception) {
            String text = exception.getMessage();
            return text == null || text.isEmpty() ? exception.getClass().getSimpleName() : text;
        }

        private boolean skipSegment(Hls.Plan plan) {
            int total = 0;

            for (int size : plan.samples()) {
                total += size;
            }

            return total != plan.mdat().length;
        }

        private int decodeSegment(java.util.function.Supplier<net.sourceforge.jaad.aac.Decoder> factory,
            net.sourceforge.jaad.aac.Decoder decoder, net.sourceforge.jaad.SampleBuffer output,
            Hls.Plan plan) {
            int decoded = 0;
            int errors = 0;
            int noisy = 0;
            int off = 0;

            for (int size : plan.samples()) {
                if (stopped) {
                    break;
                }

                if (paused) {
                    try {
                        Thread.sleep(60L);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        break;
                    }

                    continue;
                }

                byte[] frame = new byte[size];
                System.arraycopy(plan.mdat(), off, frame, 0, size);
                off += size;

                byte[] pcm;

                try {
                    decoder.decodeFrame(frame, output);
                    pcm = output.getData();
                } catch (Exception exception) {
                    decoder = factory.get();
                    errors++;

                    if (errors >= 16) {
                        return -1;
                    }

                    continue;
                }

                decoded++;

                if (decoded <= 24 && noiseLike(pcm)) {
                    noisy++;

                    if (noisy >= 8) {
                        return -1;
                    }
                }

                write(output);
            }

            return decoded;
        }

        private void performUrlPlayback() throws Exception {
            System.out.println("[Vexance] ffmpeg играет целиком: " + track.title());
            double pace = 1000.0 / (44100.0 * 2.0);

            try (FfmpegDecode.Session session = FfmpegDecode.openUrl(url, 44100, 2)) {
                readPcmStream(session.output(), 2, 44100, pace);
                session.reportIfBroken(track.title());
            }
        }

        private void ffmpegRemainder(Hls.Playlist playlist, int fromIndex, int rate, int channels)
            throws InterruptedException, IOException {
            if (!FfmpegDecode.available() || rate <= 0 || channels <= 0) {
                System.out.println("[Vexance] ffmpeg подхватить нечем");
                throw new IOException("не удалось декодировать аудио");
            }

            System.out.println("[Vexance] ffmpeg дорисовывает остаток: " + track.title());
            double pace = 1000.0 / (rate * channels);

            try (FfmpegDecode.Session session = FfmpegDecode.open(rate, channels)) {
                feedSegments(session.input(), playlist, fromIndex);
                readPcmStream(session.output(), channels, rate, pace);
            } catch (InterruptedException | IOException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IOException("не удалось декодировать аудио");
            }
        }

        private Thread feedSegments(OutputStream input, Hls.Playlist playlist, int fromIndex) {
            List<String> segments = playlist.segments();

            Thread feed = new Thread(() -> {
                try {
                    input.write(playlist.init());

                    for (int i = fromIndex; i < segments.size() && !stopped; i++) {
                        byte[] segment = Hls.segmentOf(segments.get(i));
                        input.write(segment);
                        input.flush();
                    }

                    input.close();
                } catch (Exception ignored) {
                }
            }, "vexance-ffmpeg-feed");
            feed.setDaemon(true);
            feed.start();
            return feed;
        }

        private void readPcmStream(InputStream output, int channels, int rate, double pace)
            throws IOException, InterruptedException {
            byte[] chunk = new byte[16384];
            long totalBytes = 0;
            long streamStarted = System.currentTimeMillis();

            try (output) {
                int read;

                while ((read = output.read(chunk)) > 0) {
                    while (paused && !stopped) {
                        Thread.sleep(60L);
                    }

                    if (stopped) {
                        return;
                    }

                    byte[] pcm = read == chunk.length ? chunk
                        : java.util.Arrays.copyOfRange(chunk, 0, read);

                    if (openLine(channels, rate)) {
                        line.write(pcm, 0, pcm.length);
                    } else {
                        stopped = true;
                        return;
                    }

                    totalBytes += read;
                    positionMs += Math.round(read / 2.0 * pace);
                }
            }

            if (totalBytes <= 0) {
                throw new IOException("не удалось декодировать аудио");
            }

            System.out.println("[Vexance] ffmpeg отдал "
                + Math.round(positionMs / 1000.0) + " с за "
                + (System.currentTimeMillis() - streamStarted) + " мс: " + track.title());
        }

        private static boolean noiseLike(byte[] pcm) {
            if (pcm.length < 512) {
                return false;
            }

            long total = 0;
            int count = 0;

            for (int i = 0; i + 1 < pcm.length && count < 2048; i += 2) {
                int sample = (short) ((pcm[i] & 0xFF) | pcm[i + 1] << 8);
                total += Math.abs(sample);
                count++;
            }

            return count > 0 && total / (double) count > 0.45 * Short.MAX_VALUE;
        }

        private void write(net.sourceforge.jaad.SampleBuffer output) {
            byte[] pcm = output.getData();

            if (pcm.length == 0) {
                return;
            }

            if (!openLine(output.getChannels(), output.getSampleRate())) {
                stopped = true;
                return;
            }

            line.write(pcm, 0, pcm.length);
        }

        private void performMp3() {
            if (FfmpegDecode.available()) {
                try {
                    performUrlPlayback();
                    return;
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception exception) {
                    System.out.println("[Vexance] ffmpeg mp3 не взял: "
                        + messageFrom(exception));
                }
            }

            javazoom.jl.decoder.Bitstream bitstream = null;

            try {
                try (BufferedInputStream stream = new BufferedInputStream(
                    URI.create(url).toURL().openStream(), 8192)) {
                    bitstream = new javazoom.jl.decoder.Bitstream(stream);
                    javazoom.jl.decoder.Decoder decoder = new javazoom.jl.decoder.Decoder();
                    int failures = 0;

                    while (!stopped) {
                        if (paused) {
                            Thread.sleep(60L);
                            continue;
                        }

                        javazoom.jl.decoder.Header header = bitstream.readFrame();

                        if (header == null) {
                            break;
                        }

                        if (!writeFrame(decoder, header, bitstream)) {
                            failures++;
                            bitstream.closeFrame();

                            if (failures >= 16 || stopped) {
                                break;
                            }

                            continue;
                        }

                        positionMs += header.ms_per_frame();
                        bitstream.closeFrame();
                    }
                }
            } catch (Exception ignored) {
            } finally {
                closeLine();

                if (bitstream != null) {
                    try {
                        bitstream.close();
                    } catch (Exception ignored) {
                    }
                }
            }

            if (!stopped) {
                stopped = true;
                TrackLibrary.finished(track, false);
            }
        }

        private boolean writeFrame(javazoom.jl.decoder.Decoder decoder,
            javazoom.jl.decoder.Header header, javazoom.jl.decoder.Bitstream bitstream) {
            javazoom.jl.decoder.SampleBuffer output;

            try {
                output = (javazoom.jl.decoder.SampleBuffer) decoder.decodeFrame(header, bitstream);
            } catch (Exception exception) {
                return false;
            }

            short[] samples = output.getBuffer();

            if (samples.length == 0) {
                return true;
            }

            if (!openLine(output.getChannelCount(), output.getSampleFrequency())) {
                stopped = true;
                return false;
            }

            byte[] pcm = new byte[samples.length * 2];

            for (int i = 0; i < samples.length; i++) {
                pcm[2 * i] = (byte) samples[i];
                pcm[2 * i + 1] = (byte) (samples[i] >> 8);
            }

            line.write(pcm, 0, pcm.length);
            return true;
        }

        private boolean openLine(int channels, int sampleRate) {
            if (line != null) {
                AudioFormat format = line.getFormat();
                return format.getChannels() == channels
                    && Math.round(format.getSampleRate()) == sampleRate;
            }

            try {
                AudioFormat format = new AudioFormat(sampleRate, 16, channels, true, false);
                javax.sound.sampled.DataLine.Info info
                    = new javax.sound.sampled.DataLine.Info(SourceDataLine.class, format);
                String route = "default";
                String wanted = MediaPlayerConfig.mediaOutput;

                if (!wanted.isEmpty()) {
                    for (javax.sound.sampled.Mixer.Info source : AudioSystem.getMixerInfo()) {
                        if (!source.getName().equals(wanted)) {
                            continue;
                        }

                        try {
                            javax.sound.sampled.Mixer mixer = AudioSystem.getMixer(source);

                            if (mixer.isLineSupported(info)) {
                                line = (SourceDataLine) mixer.getLine(info);
                                route = source.getName();
                            }
                        } catch (Exception ignored) {
                            line = null;
                        }

                        break;
                    }

                    if (line == null) {
                        System.out.println("[Vexance] выход недоступен: " + wanted);
                    }
                }

                if (line == null) {
                    for (javax.sound.sampled.Mixer.Info source : AudioSystem.getMixerInfo()) {
                        javax.sound.sampled.Mixer mixer = AudioSystem.getMixer(source);

                        if (mixer.isLineSupported(info)) {
                            line = (SourceDataLine) mixer.getLine(info);
                            route = source.getName();
                            break;
                        }
                    }
                }

                if (line == null) {
                    route = "default";
                    line = AudioSystem.getSourceDataLine(format);
                }

                if (line == null) {
                    return false;
                }

                line.open(format, 16384);
                line.start();
                startUnmuteWatch();
                System.out.println("[Vexance] линия звука открыта: " + route + " | " + format);
                return true;
            } catch (Exception exception) {
                line = null;
                TrackLibrary.failed(track, "звук недоступен");
                return false;
            }
        }

        private void startUnmuteWatch() {
            if (windows) {
                return;
            }

            Thread thread = new Thread(() -> {
                try {
                    Process process = new ProcessBuilder("/bin/sh", "-c", unmuteScript)
                        .redirectErrorStream(true).start();
                    String output = new String(process.getInputStream().readAllBytes(),
                        StandardCharsets.UTF_8).strip();
                    process.waitFor(6, TimeUnit.SECONDS);

                    if (!output.isEmpty()) {
                        System.out.println("[Vexance] " + output);
                    }
                } catch (Exception ignored) {
                }
            }, "vexance-unmute");
            thread.setDaemon(true);
            thread.start();
        }

        private void closeLine() {
            SourceDataLine existing = line;
            line = null;

            if (existing != null) {
                try {
                    existing.stop();
                    existing.flush();
                    existing.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
