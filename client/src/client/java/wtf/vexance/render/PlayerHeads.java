package wtf.vexance.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import net.minecraft.client.texture.NativeImage;
import wtf.vexance.render.hud.media.MediaArtLoader;
import wtf.vexance.render.image.ImagePipeline;

public final class PlayerHeads {
    private static final int maxCache = 24;
    private static final int skinLimit = 4 * 1024 * 1024;
    private static final Pattern profileId = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-f]{32})\"");
    private static final Pattern texturesValue =
        Pattern.compile("\"name\"\\s*:\\s*\"textures\"\\s*,\\s*\"value\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern skinUrl =
        Pattern.compile("\"SKIN\"\\s*:\\s*\\{\\s*\"url\"\\s*:\\s*\"([^\"]+)\"");

    private static final Map<String, GpuTextureView> heads = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, GpuTextureView> eldest) {
            return size() > maxCache;
        }
    };

    private static final Map<String, NativeImage> fetched = new HashMap<>();
    private static final Set<String> pending = ConcurrentHashMap.newKeySet();
    private static final Set<String> failed = ConcurrentHashMap.newKeySet();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "vexance-heads");
        thread.setDaemon(true);
        return thread;
    });

    private PlayerHeads() {
    }

    public static GpuTextureView head(String nick) {
        if (nick == null || nick.isBlank()) {
            return null;
        }

        String key = nick.strip().toLowerCase(Locale.ROOT);
        GpuTextureView view;

        synchronized (heads) {
            view = heads.get(key);
        }

        if (view != null) {
            return view;
        }

        NativeImage image = fetched.remove(key);

        if (image != null) {
            GpuTextureView ready = ImagePipeline.upload(image, "vexance:head/" + key, 4);

            if (ready != null) {
                synchronized (heads) {
                    heads.put(key, ready);
                }

                return ready;
            }

            failed.add(key);
            return null;
        }

        if (!pending.contains(key) && !failed.contains(key)) {
            pending.add(key);
            worker.submit(() -> fetch(key));
        }

        return null;
    }

    private static void fetch(String key) {
        try {
            byte[] lookup = MediaArtLoader.httpGet(
                "https://api.mojang.com/users/profiles/minecraft/" + key, 4096);

            if (lookup == null) {
                failed.add(key);
                return;
            }

            String id = first(profileId, new String(lookup, StandardCharsets.UTF_8));

            if (id == null) {
                failed.add(key);
                return;
            }

            byte[] profile = MediaArtLoader.httpGet(
                "https://sessionserver.mojang.com/session/minecraft/profile/" + id, 16384);

            if (profile == null) {
                failed.add(key);
                return;
            }

            String encoded = first(texturesValue,
                new String(profile, StandardCharsets.UTF_8));

            if (encoded == null) {
                failed.add(key);
                return;
            }

            String skin = first(skinUrl, new String(
                Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8));

            if (skin == null) {
                failed.add(key);
                return;
            }

            byte[] png = MediaArtLoader.httpGet(skin, skinLimit);

            if (png == null) {
                failed.add(key);
                return;
            }

            NativeImage head = crop(NativeImage.read(new ByteArrayInputStream(png)));

            if (head == null) {
                failed.add(key);
                return;
            }

            fetched.put(key, head);
        } catch (Exception exception) {
            failed.add(key);
        } finally {
            pending.remove(key);
        }
    }

    private static String first(Pattern pattern, String input) {
        java.util.regex.Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static NativeImage crop(NativeImage skin) {
        int width = skin.getWidth();
        int height = skin.getHeight();

        if (width < 64 || height < 16) {
            skin.close();
            return null;
        }

        NativeImage face = new NativeImage(8, 8, false);
        NativeImage hat = new NativeImage(8, 8, false);

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                face.setColorArgb(x, y, skin.getColorArgb(8 + x, 8 + y));
                hat.setColorArgb(x, y, skin.getColorArgb(40 + x, 8 + y));
            }
        }

        NativeImage out = new NativeImage(32, 32, false);

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int sx = x / 4;
                int sy = y / 4;
                int top = hat.getColorArgb(sx, sy);

                out.setColorArgb(x, y, (top >>> 24) != 0 ? top : face.getColorArgb(sx, sy));
            }
        }

        face.close();
        hat.close();
        skin.close();
        return out;
    }
}
