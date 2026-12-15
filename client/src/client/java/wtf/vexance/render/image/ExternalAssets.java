package wtf.vexance.render.image;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class ExternalAssets {
    private static final String versionUrl = "https://vexance.vercel.app/assets-version.txt";
    private static final String downloadUrl = "https://vexance.vercel.app/assets.zip";
    private static final Set<String> attempted = ConcurrentHashMap.newKeySet();

    private static volatile boolean downloadStarted;

    private ExternalAssets() {
    }

    public static Path cacheDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("vexance")
            .resolve("assets-cache");
    }

    public static Path fileFor(Identifier textureId) {
        return cacheDir().resolve(textureId.getPath());
    }

    public static boolean has(Identifier textureId) {
        return "vexance".equals(textureId.getNamespace()) && Files.isRegularFile(fileFor(textureId));
    }

    public static InputStream open(Identifier textureId) throws IOException {
        if (!has(textureId)) {
            return null;
        }

        return Files.newInputStream(fileFor(textureId));
    }

    public static void ensureRegistered(Identifier textureId) {
        if (!"vexance".equals(textureId.getNamespace()) || !attempted.add(textureId.toString())
            || !has(textureId)) {
            return;
        }

        try (InputStream inputStream = Files.newInputStream(fileFor(textureId))) {
            NativeImage image = NativeImage.read(inputStream);
            NativeImageBackedTexture texture = new NativeImageBackedTexture(
                () -> textureId.getPath(), image);
            MinecraftClient.getInstance().getTextureManager().registerTexture(textureId, texture);
        } catch (Exception ignored) {
        }
    }

    public static void downloadAsync() {
        if (downloadStarted) {
            return;
        }

        downloadStarted = true;
        Thread thread = new Thread(ExternalAssets::downloadIfNeeded, "vexance-assets-download");
        thread.setDaemon(true);
        thread.start();
    }

    private static void downloadIfNeeded() {
        try {
            Path directory = cacheDir();
            Path versionFile = directory.resolve("version.txt");
            String localVersion = Files.isRegularFile(versionFile)
                ? Files.readString(versionFile).trim() : null;
            String remoteVersion = fetchRemoteVersion();

            if (remoteVersion == null) {
                if (localVersion != null) {
                    return;
                }

                System.out.println("[Vexance] не удалось проверить версию внешних ассетов");
                return;
            }

            if (remoteVersion.equals(localVersion)) {
                return;
            }

            Files.createDirectories(directory);
            Path zipFile = directory.resolve("assets.zip.part");
            HttpURLConnection connection = (HttpURLConnection) new URL(downloadUrl).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(120_000);

            try (InputStream inputStream = connection.getInputStream()) {
                Files.copy(inputStream, zipFile, StandardCopyOption.REPLACE_EXISTING);
            }

            extractZip(zipFile, directory);
            Files.writeString(versionFile, remoteVersion);
            Files.deleteIfExists(zipFile);
            System.out.println("[Vexance] внешние ассеты загружены (" + remoteVersion + ")");
        } catch (Exception exception) {
            System.out.println("[Vexance] не удалось скачать внешние ассеты: "
                + exception.getMessage());
        }
    }

    private static String fetchRemoteVersion() {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(versionUrl).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);

            if (connection.getResponseCode() != 200) {
                return null;
            }

            try (InputStream inputStream = connection.getInputStream()) {
                String text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).trim();
                return text.isEmpty() ? null : text;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void extractZip(Path zipFile, Path directory) throws IOException {
        Path root = directory.toAbsolutePath().normalize();

        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipFile))) {
            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {
                Path target = root.resolve(entry.getName()).normalize();

                if (!target.startsWith(root)) {
                    continue;
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                    continue;
                }

                Files.createDirectories(target.getParent());
                Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
