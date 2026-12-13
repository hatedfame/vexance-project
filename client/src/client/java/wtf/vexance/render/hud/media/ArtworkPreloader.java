package wtf.vexance.render.hud.media;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;

public final class ArtworkPreloader {
    private static final int size = 256;
    private static final int maxPrepared = 48;
    private static final long maxBytes = 6L * 1024L * 1024L;
    private static final int sheetRows = 8;

    private static final Map<String, int[]> prepared = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, int[]> eldest) {
            return size() > maxPrepared;
        }
    };
    private static final Set<String> pending = ConcurrentHashMap.newKeySet();
    private static final ExecutorService worker = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "vexance-artwork");
        thread.setDaemon(true);
        return thread;
    });

    private ArtworkPreloader() {
    }

    public static void request(String key, byte[] data) {
        if (data == null || data.length == 0) {
            return;
        }

        submit(key, () -> decode(data, false));
    }

    public static void requestFile(String key, Path path) {
        submit(key, () -> {
            byte[] data = read(path);

            return data == null ? null : decode(data, false);
        });
    }

    public static void requestSheetFile(String key, Path path) {
        submit(key, () -> {
            byte[] data = read(path);

            return data == null ? null : decode(data, true);
        });
    }

    public static int[] take(String key) {
        synchronized (prepared) {
            return prepared.remove(key);
        }
    }

    private static void submit(String key, Decoder decoder) {
        if (key == null || key.isBlank()) {
            return;
        }

        synchronized (prepared) {
            if (prepared.containsKey(key)) {
                return;
            }
        }

        if (!pending.add(key)) {
            return;
        }

        worker.execute(() -> {
            try {
                int[] argb = decoder.decode();

                if (argb != null) {
                    synchronized (prepared) {
                        prepared.put(key, argb);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                pending.remove(key);
            }
        });
    }

    private static byte[] read(Path path) {
        try {
            if (!Files.isRegularFile(path) || Files.size(path) > maxBytes) {
                return null;
            }

            return Files.readAllBytes(path);
        } catch (Exception exception) {
            return null;
        }
    }

    private static int[] decode(byte[] data, boolean sheet) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
            return image == null ? null : crop(image, sheet);
        } catch (Exception exception) {
            return null;
        }
    }

    private static int[] crop(BufferedImage source, boolean sheet) {
        int width = source.getWidth();
        int height = source.getHeight();

        if (width <= 0 || height <= 0) {
            return null;
        }

        boolean stacked = sheet && height > width * 1.2;
        int cellHeight = stacked ? Math.max(1, height / sheetRows) : height;
        int side = Math.min(width, cellHeight);

        if (side <= 0) {
            return null;
        }

        int left = (width - side) / 2;
        int top = stacked ? (cellHeight - side) / 2 : (height - side) / 2;
        int target = Math.min(side, size);
        int[] argb = new int[target * target];

        for (int y = 0; y < target; y++) {
            int sourceY = top + y * side / target;

            for (int x = 0; x < target; x++) {
                int sourceX = left + x * side / target;
                argb[y * target + x] = source.getRGB(sourceX, sourceY);
            }
        }

        return argb;
    }

    private interface Decoder {
        int[] decode();
    }
}
