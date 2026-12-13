package wtf.vexance.render.hud.media;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.joml.Matrix4f;

public final class TrackArt {
    private static final int maxEntries = 24;

    private static final class Uploaded {
        final MediaArtTexture texture;
        final byte[] data;

        Uploaded(MediaArtTexture texture, byte[] data) {
            this.texture = texture;
            this.data = data;
        }
    }

    private static final Map<String, Uploaded> uploads = new HashMap<>();
    private static final Map<String, Long> dead = new HashMap<>();
    private static final Set<String> busy = new HashSet<>();
    private static final List<String> order = new ArrayList<>();
    private static final long deadMs = 30_000L;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "vexance-track-art");
        thread.setDaemon(true);
        return thread;
    });

    private TrackArt() {
    }

    public static boolean draw(Matrix4f matrix, SoundCloud.Track track, float x, float y,
        float size, float round, float alpha) {
        String url = track.artUrl();

        if (url == null || url.isBlank() || alpha <= 0.01F) {
            return false;
        }

        String key = track.id() + ":" + url;
        Uploaded upload;
        boolean fresh = false;

        synchronized (TrackArt.class) {
            upload = uploads.get(key);
            order.remove(key);
            order.add(key);
        }

        if (upload == null) {
            request(key, url);
            return false;
        }

        if (!upload.texture.matches(url)) {
            int[] argb = ArtworkPreloader.take("sc:" + key);

            if (argb == null) {
                ArtworkPreloader.request("sc:" + key, upload.data);
                return false;
            }

            fresh = upload.texture.uploadArgb(url, argb);
        }

        if (!fresh && !upload.texture.matches(url)) {
            synchronized (TrackArt.class) {
                uploads.remove(key);
                order.remove(key);
                dead.put(key, System.currentTimeMillis());
            }

            System.out.println("[Vexance] обложка не легла на текстуру: " + url);
            upload.texture.close();
            return false;
        }

        return upload.texture.draw(matrix, x, y, size, round, alpha);
    }

    private static void request(String key, String url) {
        if (!busy.add(key)) {
            return;
        }

        long now = System.currentTimeMillis();

        synchronized (TrackArt.class) {
            Long stopped = dead.get(key);

            if (stopped != null && now - stopped < deadMs) {
                busy.remove(key);
                return;
            }
        }

        executor.execute(() -> {
            byte[] data = MediaArtLoader.load(url, "sc:" + key);

            synchronized (TrackArt.class) {
                if (data == null) {
                    busy.remove(key);
                    dead.put(key, System.currentTimeMillis());
                    System.out.println("[Vexance] обложка не гружится: " + url);
                    return;
                }

                dead.remove(key);

                while (uploads.size() >= maxEntries) {
                    String oldest = order.isEmpty() ? uploads.keySet().iterator().next()
                        : order.remove(0);

                    Uploaded deadUpload = uploads.remove(oldest);

                    if (deadUpload != null) {
                        deadUpload.texture.close();
                    }
                }

                uploads.put(key, new Uploaded(new MediaArtTexture(), data));
                busy.remove(key);
            }
        });
    }
}
