package wtf.vexance.render.hud.media;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class FfmpegDecode {
    private static final String[] fixedPaths = {
        "/usr/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/bin/ffmpeg", "/snap/bin/ffmpeg"
    };

    private static volatile String binary;
    private static volatile boolean searched;

    private FfmpegDecode() {
    }

    public static boolean available() {
        if (!searched) {
            synchronized (FfmpegDecode.class) {
                if (!searched) {
                    binary = searchBinary();
                    searched = true;
                }
            }
        }

        return binary != null;
    }

    public static Session open(int sampleRate, int channels) throws IOException {
        if (!available()) {
            throw new IOException("ffmpeg недоступен");
        }

        return spawn(new String[]{
            "-hide_banner", "-nostats", "-loglevel", "error",
            "-i", "pipe:0", "-map", "0:a:0", "-f", "s16le", "-acodec", "pcm_s16le",
            "-ar", String.valueOf(sampleRate), "-ac", String.valueOf(channels), "pipe:1"
        });
    }

    public static Session openUrl(String url, int sampleRate, int channels) throws IOException {
        if (!available()) {
            throw new IOException("ffmpeg недоступен");
        }

        return spawn(new String[]{
            "-hide_banner", "-nostats", "-loglevel", "error",
            "-i", url, "-map", "0:a:0", "-f", "s16le", "-acodec", "pcm_s16le",
            "-ar", String.valueOf(sampleRate), "-ac", String.valueOf(channels), "pipe:1"
        });
    }

    private static Session spawn(String[] args) throws IOException {
        String[] command = new String[args.length + 1];
        command[0] = binary;
        System.arraycopy(args, 0, command, 1, args.length);
        Process process = new ProcessBuilder(command).start();
        return new Session(process);
    }

    private static String searchBinary() {
        for (String path : fixedPaths) {
            File candidate = new File(path);

            if (candidate.isFile() && candidate.canExecute()) {
                return path;
            }
        }

        File libRoot = new File(System.getProperty("user.home"), ".local/lib");
        File[] versions = libRoot.listFiles();

        if (versions != null) {
            for (File version : versions) {
                File binaries = new File(version, "site-packages/imageio_ffmpeg/binaries");

                if (!binaries.isDirectory()) {
                    continue;
                }

                File[] files = binaries.listFiles();

                if (files == null) {
                    continue;
                }

                for (File file : files) {
                    if (file.getName().startsWith("ffmpeg-linux-x86_64") && file.canExecute()) {
                        return file.getAbsolutePath();
                    }
                }
            }
        }

        return null;
    }

    public static final class Session implements AutoCloseable {
        private final Process process;
        private volatile byte[] errorBytes = new byte[0];

        private Session(Process process) {
            this.process = process;

            Thread drain = new Thread(() -> {
                try (InputStream error = process.getErrorStream()) {
                    errorBytes = error.readAllBytes();
                } catch (Exception ignored) {
                }
            }, "vexance-ffmpeg-drain");
            drain.setDaemon(true);
            drain.start();
        }

        public OutputStream input() {
            return process.getOutputStream();
        }

        public InputStream output() {
            return process.getInputStream();
        }

        public void reportIfBroken(String title) {
            int code;

            try {
                code = process.exitValue();
            } catch (IllegalThreadStateException ignored) {
                return;
            }

            if (code == 0) {
                return;
            }

            String text = new String(errorBytes, java.nio.charset.StandardCharsets.UTF_8).trim();

            System.out.println("[Vexance] ffmpeg умер (код " + code + "): " + title
                + (text.isBlank() ? "" : " | " + text));
        }

        @Override
        public void close() {
            process.destroy();
        }
    }
}
