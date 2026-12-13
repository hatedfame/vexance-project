package wtf.vexance.render.hud.media;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class CommandRunner {
    private static final int maxOutput = 256 * 1024;

    private CommandRunner() {
    }

    public static String find(String executable) {
        String path = System.getenv("PATH");

        if (path == null || path.isBlank()) {
            return null;
        }

        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        String[] names = windows
            ? new String[]{executable, executable + ".exe", executable + ".cmd", executable + ".bat"}
            : new String[]{executable};

        for (String directory : path.split(File.pathSeparator)) {
            if (directory.isBlank()) {
                continue;
            }

            for (String name : names) {
                try {
                    Path candidate = Path.of(directory, name);

                    if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                        return candidate.toString();
                    }
                } catch (Exception ignored) {
                }
            }
        }

        return null;
    }

    public static Result run(long timeoutMs, String... command) throws IOException {
        Process process = new ProcessBuilder(command)
            .redirectErrorStream(true)
            .start();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thread reader = new Thread(() -> {
            try (InputStream input = process.getInputStream()) {
                byte[] buffer = new byte[4096];
                int read;

                while ((read = input.read(buffer)) >= 0) {
                    synchronized (output) {
                        int remaining = maxOutput - output.size();

                        if (remaining > 0) {
                            output.write(buffer, 0, Math.min(read, remaining));
                        }
                    }
                }
            } catch (IOException ignored) {
            }
        }, "vexance-media-reader");
        reader.setDaemon(true);
        reader.start();

        boolean finished;

        try {
            finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("interrupted", exception);
        }

        if (!finished) {
            process.destroyForcibly();

            try {
                process.waitFor(500L, TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        try {
            reader.join(500L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        if (reader.isAlive()) {
            try {
                process.getInputStream().close();
            } catch (IOException ignored) {
            }
        }

        String text;

        synchronized (output) {
            text = output.toString(StandardCharsets.UTF_8);
        }

        return new Result(finished ? process.exitValue() : -1, text);
    }

    public static Result run(List<String> command, long timeoutMs) throws IOException {
        return run(timeoutMs, command.toArray(String[]::new));
    }

    public record Result(int exitCode, String output) {
        public boolean ok() {
            return exitCode == 0;
        }
    }
}
