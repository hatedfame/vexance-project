package wtf.vexance.render.hud.media;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class MediaService {
    private static final long pollIntervalMs = 1000L;
    private static final long artRetryNs = 15_000_000_000L;

    private static final Object startLock = new Object();
    private static final AtomicLong artGeneration = new AtomicLong();

    private static volatile boolean started;
    private static volatile boolean running = true;
    private static volatile MediaSnapshot snapshot = MediaSnapshot.idle(System.nanoTime());
    private static volatile MediaArtwork artwork = MediaArtwork.EMPTY;
    private static volatile String status = "запуск";
    private static volatile String artRequestKey = "";
    private static volatile long artAttemptNanos;
    private static volatile ExecutorService artExecutor;
    private static volatile Thread pollThread;
    private static volatile MediaSource source;
    private static boolean shutdownHookRegistered;

    private MediaService() {
    }

    public static void start() {
        synchronized (startLock) {
            if (started) {
                return;
            }

            started = true;
            Thread thread = new Thread(MediaService::pollLoop, "vexance-media");
            thread.setDaemon(true);
            pollThread = thread;
            thread.start();

            if (!shutdownHookRegistered) {
                shutdownHookRegistered = true;

                try {
                    Runtime.getRuntime().addShutdownHook(new Thread(MediaService::shutdown,
                        "vexance-media-shutdown"));
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    public static MediaSnapshot snapshot() {
        return snapshot;
    }

    public static MediaArtwork artwork() {
        return artwork;
    }

    public static String status() {
        return status;
    }

    private static void pollLoop() {
        while (running) {
            long startedAt = System.nanoTime();

            try {
                MediaSource current = source;

                if (current == null) {
                    current = MediaSources.create();
                    source = current;
                    status = current.name();
                }

                MediaSnapshot next = current.poll(startedAt);

                if (next == null) {
                    next = MediaSnapshot.idle(startedAt);
                }

                publish(next);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (Throwable throwable) {
                status = "ошибка: " + throwable.getClass().getSimpleName();
                publish(MediaSnapshot.idle(System.nanoTime()));
                closeSource();
            }

            long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L;

            try {
                Thread.sleep(Math.max(200L, pollIntervalMs - elapsedMs));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static void publish(MediaSnapshot next) {
        snapshot = next;

        if (!next.active()) {
            if (!artRequestKey.isEmpty()) {
                artRequestKey = "";
                artGeneration.incrementAndGet();
                artwork = MediaArtwork.EMPTY;
            }

            return;
        }

        String requestKey = next.key() + '\u001F' + next.artUrl();
        long now = System.nanoTime();

        if (requestKey.equals(artRequestKey)) {
            if (next.artUrl().isBlank() || artwork.hasData()
                || now - artAttemptNanos < artRetryNs) {
                return;
            }
        } else {
            artRequestKey = requestKey;
            artwork = new MediaArtwork(next.key(), null);
        }

        artAttemptNanos = now;
        long generation = artGeneration.incrementAndGet();
        MediaSnapshot target = next;

        if (target.artUrl().isBlank()) {
            return;
        }

        executeArt(() -> {
            byte[] data = MediaArtLoader.load(target.artUrl(),
                target.key() + '\u001F' + target.artUrl());

            if (generation == artGeneration.get()) {
                artwork = new MediaArtwork(target.key(), data);
            }
        });
    }

    private static void executeArt(Runnable task) {
        ExecutorService executor = artExecutor;

        if (executor == null) {
            synchronized (MediaService.class) {
                executor = artExecutor;

                if (executor == null) {
                    executor = Executors.newSingleThreadExecutor(runnable -> {
                        Thread thread = new Thread(runnable, "vexance-media-art");
                        thread.setDaemon(true);
                        return thread;
                    });
                    artExecutor = executor;
                }
            }
        }

        executor.execute(task);
    }

    private static void closeSource() {
        MediaSource current = source;
        source = null;

        if (current != null) {
            try {
                current.close();
            } catch (Exception ignored) {
            }
        }
    }

    public static void shutdown() {
        running = false;

        ExecutorService executor = artExecutor;
        artExecutor = null;

        if (executor != null) {
            executor.shutdownNow();
        }

        Thread thread = pollThread;
        pollThread = null;

        if (thread != null) {
            thread.interrupt();
        }

        closeSource();

        try {
            if (thread != null) {
                thread.join(TimeUnit.SECONDS.toMillis(2L));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
