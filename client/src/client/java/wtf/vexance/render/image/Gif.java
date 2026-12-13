package wtf.vexance.render.image;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.MemoryCacheImageInputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import org.w3c.dom.Node;

public final class Gif {
    private static final int framesPerCall = 16;
    private static final int maxFrames = 720;

    private static final Map<Identifier, Gif> ready = new HashMap<>();
    private static final Map<Identifier, Gif> loading = new HashMap<>();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "vexance-gif");
        thread.setDaemon(true);
        return thread;
    });

    private final List<int[]> pixels = new ArrayList<>();
    private final List<Integer> sizes = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();
    private final List<GpuTextureView> frames = new ArrayList<>();
    private boolean decoded;

    private Gif() {
    }

    public static Gif of(Identifier id) {
        Gif gif = ready.get(id);

        if (gif != null) {
            return gif;
        }

        Gif pending = loading.get(id);

        if (pending == null) {
            pending = new Gif();
            loading.put(id, pending);
            Gif target = pending;
            byte[] data = read(id);

            if (data == null) {
                loading.remove(id);
                return null;
            }

            worker.execute(() -> target.decode(data));
            return null;
        }

        if (!pending.decoded) {
            return null;
        }

        if (pending.uploadFrames(id)) {
            loading.remove(id);
            ready.put(id, pending);
        }

        return pending.frames.isEmpty() ? null : pending;
    }

    private void decode(byte[] data) {
        try {
            ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
            reader.setInput(new MemoryCacheImageInputStream(new ByteArrayInputStream(data)));
            int count = reader.getNumImages(true);

            for (int i = 0; i < count && pixels.size() < maxFrames; i++) {
                BufferedImage image = reader.read(i);

                if (image == null) {
                    continue;
                }

                int width = image.getWidth();
                int height = image.getHeight();
                int[] argb = new int[width * height];

                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        argb[y * width + x] = image.getRGB(x, y);
                    }
                }

                pixels.add(argb);
                sizes.add(width);
                sizes.add(height);
                delays.add(delayOf(reader, i));
            }

            reader.dispose();
        } catch (Exception exception) {
            pixels.clear();
        } finally {
            decoded = true;
        }
    }

    private boolean uploadFrames(Identifier id) {
        int limit = Math.min(pixels.size(), frames.size() + framesPerCall);

        while (frames.size() < limit) {
            int index = frames.size();
            int width = sizes.get(index * 2);
            int height = sizes.get(index * 2 + 1);
            NativeImage image = new NativeImage(width, height, false);
            int[] argb = pixels.get(index);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setColorArgb(x, y, argb[y * width + x]);
                }
            }

            GpuTextureView view = ImagePipeline.upload(image, id.toString(), 1);

            if (view == null) {
                break;
            }

            frames.add(view);
        }

        return frames.size() >= pixels.size();
    }

    private static byte[] read(Identifier id) {
        try (InputStream stream = MinecraftClient.getInstance().getResourceManager()
            .getResource(id).orElseThrow().getInputStream()) {
            return stream.readAllBytes();
        } catch (Exception exception) {
            return null;
        }
    }

    private static int delayOf(ImageReader reader, int index) {
        try {
            IIOMetadata meta = reader.getImageMetadata(index);
            Node tree = meta.getAsTree("javax_imageio_gif_image_1.0");

            for (Node node = tree.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node.getNodeName().equals("GraphicControlExtension")) {
                    Node value = node.getAttributes().getNamedItem("delayTime");

                    if (value != null) {
                        return Math.max(20, 10 * Integer.parseInt(value.getNodeValue()));
                    }
                }
            }
        } catch (Exception ignored) {
        }

        return 83;
    }

    public GpuTextureView frame() {
        if (frames.isEmpty()) {
            return null;
        }

        if (!decoded || frames.size() < pixels.size()) {
            return frames.get(0);
        }

        long now = System.nanoTime() / 1_000_000L;
        long span = 0L;

        for (int delay : delays) {
            span += delay;
        }

        long at = span <= 0L ? 0L : now % span;

        for (int i = 0; i < frames.size(); i++) {
            at -= delays.get(i);

            if (at < 0L) {
                return frames.get(i);
            }
        }

        return frames.get(0);
    }
}
