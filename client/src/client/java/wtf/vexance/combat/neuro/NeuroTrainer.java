package wtf.vexance.combat.neuro;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class NeuroTrainer {
    interface Listener {
        void onProgress(float fraction, int epoch, float loss);

        void onStatus(String message);

        void onModel(String json);

        void onFinish(String error);
    }

    private static final Pattern progressPattern = Pattern.compile(
        "прогресс (\\d+)% эпоха (\\d+) val (-?[0-9.]+) лучший \\S+");
    private static final String torchCpuIndexUrl = "https://download.pytorch.org/whl/cpu";
    private static final String[] scriptFiles = {"common.py", "train_aura.py"};

    private final int epochs;
    private final int seeds;
    private final Path initModel;
    private final Listener listener;
    private final Thread shutdownHook;
    private volatile Process process;

    NeuroTrainer(int epochs, int seeds, Path initModel, Listener listener) {
        this.epochs = epochs;
        this.seeds = seeds;
        this.initModel = initModel;
        this.listener = listener;
        this.shutdownHook = new Thread(this::killProcessTree, "neuro-trainer-shutdown");
        Runtime.getRuntime().addShutdownHook(this.shutdownHook);
    }

    void stop() {
        killProcessTree();
    }

    private void killProcessTree() {
        Process process = this.process;

        if (process == null || !process.isAlive()) {
            return;
        }

        try {
            process.toHandle().descendants().forEach(ProcessHandle::destroyForcibly);
        } catch (Exception ignored) {
        }

        process.destroyForcibly();
    }

    void run() {
        try {
            String error = execute();
            this.listener.onFinish(error);
        } catch (Exception exception) {
            this.listener.onFinish("Обучение сорвалось: " + exception);
        } finally {
            try {
                Runtime.getRuntime().removeShutdownHook(this.shutdownHook);
            } catch (Exception ignored) {
            }
        }
    }

    private String execute() throws Exception {
        Path trainer = Neuro.trainerDirectory();
        Files.createDirectories(trainer);
        Files.createDirectories(Neuro.dataDirectory());
        extractScripts(trainer);

        String python = findPython();
        if (python == null) {
            return "Питон не найден: поставь python3 с numpy и pytorch.";
        }

        this.listener.onStatus("проверяю pytorch...");
        String missing = ensureDependencies(python);
        if (missing != null) {
            return missing;
        }

        List<String> command = new ArrayList<>(List.of(python, "-u", trainer.resolve("train_aura.py").toString(),
            "--data", Neuro.dataDirectory().toString(), "--out", "-",
            "--epochs", String.valueOf(this.epochs), "--seeds", String.valueOf(this.seeds)));
        if (this.initModel != null && Files.isRegularFile(this.initModel)) {
            command.add("--init");
            command.add(this.initModel.toString());
        }

        this.listener.onStatus("обучаю...");
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        this.process = process;

        String lastStatus = "";
        String error = null;
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("@@model ")) {
                    this.listener.onModel(line.substring("@@model ".length()));
                    continue;
                }
                Matcher progress = progressPattern.matcher(line);
                if (progress.matches()) {
                    this.listener.onProgress(Integer.parseInt(progress.group(1)) / 100.0F,
                        Integer.parseInt(progress.group(2)), Float.parseFloat(progress.group(3)));
                    continue;
                }
                if (line.startsWith("!!")) {
                    error = (error == null ? "" : error + " ") + line.substring(2).trim();
                    continue;
                }
                if (!line.isBlank() && !line.startsWith(" ")) {
                    lastStatus = line.trim();
                    this.listener.onStatus(lastStatus);
                }
            }
        }

        if (!process.waitFor(40, TimeUnit.MINUTES)) {
            killProcessTree();
            return "Обучение зависло и было остановлено.";
        }

        int code = process.exitValue();
        if (code == 0) {
            return null;
        }
        if (code == 2 && error != null) {
            return error;
        }
        return error != null ? error : "Обучение упало (код " + code + ").";
    }

    private static void extractScripts(Path trainer) throws Exception {
        for (String name : scriptFiles) {
            try (InputStream stream = NeuroTrainer.class.getClassLoader()
                .getResourceAsStream("assets/vexance/neuro/trainer/" + name)) {
                if (stream == null) {
                    throw new IllegalStateException("нет скрипта " + name);
                }
                Files.write(trainer.resolve(name), stream.readAllBytes());
            }
        }
    }

    private static String findPython() {
        for (String candidate : new String[]{"python3", "python"}) {
            try {
                Process process = new ProcessBuilder(candidate, "--version")
                    .redirectErrorStream(true).start();
                if (process.waitFor(15, TimeUnit.SECONDS) && process.exitValue() == 0) {
                    return candidate;
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private static String ensureDependencies(String python) throws Exception {
        boolean numpy = imports(python, "numpy");
        if (!numpy) {
            installModule(python, "numpy");
            numpy = imports(python, "numpy");
        }

        if (!numpy) {
            return "Не поставить numpy: поставь сам через pip.";
        }

        if (!imports(python, "torch")) {
            installModule(python, "torch");
            if (!imports(python, "torch")) {
                return "Не поставить pytorch: поставь сам через pip.";
            }
        }

        return null;
    }

    private static void installModule(String python, String module) throws Exception {
        List<String> command = new ArrayList<>(List.of(python, "-m", "pip", "install", "--user",
            "--break-system-packages", module));
        if ("torch".equals(module)) {
            command.add("--index-url");
            command.add(torchCpuIndexUrl);
        }

        new ProcessBuilder(command).redirectErrorStream(true).start().waitFor(30, TimeUnit.MINUTES);
    }

    private static boolean imports(String python, String module) throws Exception {
        Process process = new ProcessBuilder(python, "-c", "import " + module)
            .redirectErrorStream(true).start();
        return process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() == 0;
    }
}
