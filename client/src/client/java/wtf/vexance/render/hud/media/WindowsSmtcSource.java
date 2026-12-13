package wtf.vexance.render.hud.media;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public final class WindowsSmtcSource implements MediaSource {
    private static final String scriptSource = """
        $ErrorActionPreference = 'SilentlyContinue'
        [Console]::OutputEncoding = [System.Text.Encoding]::UTF8

        $manager = $null
        $mediaPropsType = $null
        $streamType = $null
        $artPathFile = Join-Path $env:TEMP 'vexance-media-art.bin'

        try {
            Add-Type -AssemblyName System.Runtime.WindowsRuntime
            $asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
                $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
                $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
            })[0]

            function Await($operation, $resultType) {
                $method = $asTaskGeneric.MakeGenericMethod($resultType)
                $task = $method.Invoke($null, @($operation))
                $task.Wait(-1) | Out-Null
                return $task.Result
            }

            $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
            $mediaPropsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
            $streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
            $manager = Await ($managerType::RequestAsync()) $managerType
        } catch {
            $manager = $null
        }

        function B64([string]$value) {
            if ($null -eq $value) { return '' }
            return [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($value))
        }

        if ($null -eq $manager) {
            while ($true) {
                Write-Output 'NONE'
                Start-Sleep -Milliseconds 1000
            }
        }

        $lastArtKey = ''
        $savedArtPath = ''

        while ($true) {
            try {
                $session = $manager.GetCurrentSession()

                if ($null -eq $session) {
                    Write-Output 'NONE'
                    Start-Sleep -Milliseconds 1000
                    continue
                }

                $props = Await ($session.TryGetMediaPropertiesAsync()) $mediaPropsType
                $timeline = $session.GetTimelineProperties()
                $status = $session.GetPlaybackInfo().PlaybackStatus.ToString()
                $title = [string]$props.Title
                $artist = [string]$props.Artist
                $album = [string]$props.AlbumTitle
                $duration = [int64]$timeline.EndTime.TotalMilliseconds
                $position = [int64]$timeline.Position.TotalMilliseconds

                if ($duration -lt 0) { $duration = 0 }
                if ($position -lt 0) { $position = 0 }

                $artKey = $title + '|' + $artist + '|' + $album

                if ($artKey -ne $lastArtKey) {
                    $lastArtKey = $artKey
                    $savedArtPath = ''

                    try {
                        if ($null -ne $props.Thumbnail) {
                            $stream = Await ($props.Thumbnail.OpenReadAsync()) $streamType
                            $net = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)
                            $file = [System.IO.File]::Create($artPathFile)
                            $net.CopyTo($file)
                            $file.Dispose()
                            $net.Dispose()
                            $stream.Dispose()
                            $savedArtPath = $artPathFile
                        }
                    } catch {
                        $savedArtPath = ''
                    }
                }

                if ($savedArtPath -ne '' -and -not (Test-Path $savedArtPath)) {
                    $savedArtPath = ''
                }

                $line = $status + [char]9 + (B64 $title) + [char]9 + (B64 $artist) + [char]9 + (B64 $album) + [char]9 + $duration + [char]9 + $position + [char]9 + (B64 $savedArtPath)
                Write-Output $line
            } catch {
                Write-Output 'NONE'
            }

            Start-Sleep -Milliseconds 1000
        }
        """;

    private final String executable;
    private final Path script;
    private final BlockingQueue<String> lines = new ArrayBlockingQueue<>(4);

    private volatile boolean running = true;
    private volatile Process process;
    private volatile long lastStartAttempt;
    private volatile long lastLineNanos;
    private MediaSnapshot lastSnapshot = MediaSnapshot.idle(System.nanoTime());

    public WindowsSmtcSource() {
        executable = findPowerShell();
        script = createScript();
    }

    @Override
    public String name() {
        return executable == null ? "SMTC недоступен" : "SMTC · PowerShell";
    }

    @Override
    public MediaSnapshot poll(long nowNanos) throws Exception {
        if (executable == null || script == null) {
            return MediaSnapshot.idle(nowNanos);
        }

        if (!ensureProcess(nowNanos)) {
            return lastSnapshot.active() && nowNanos - lastLineNanos < 3_500_000_000L
                ? lastSnapshot
                : MediaSnapshot.idle(nowNanos);
        }

        String line = null;
        String next;

        while ((next = lines.poll()) != null) {
            line = next;
        }

        if (line == null) {
            return lastSnapshot.active() && nowNanos - lastLineNanos < 3_500_000_000L
                ? lastSnapshot
                : MediaSnapshot.idle(nowNanos);
        }

        lastLineNanos = nowNanos;

        if (line.equalsIgnoreCase("NONE")) {
            lastSnapshot = MediaSnapshot.idle(nowNanos);
            return lastSnapshot;
        }

        MediaSnapshot snapshot = parse(line, nowNanos);

        if (snapshot != null) {
            lastSnapshot = snapshot;
            return snapshot;
        }

        return lastSnapshot;
    }

    private synchronized boolean ensureProcess(long nowNanos) {
        Process current = process;

        if (current != null && current.isAlive()) {
            return true;
        }

        if (nowNanos - lastStartAttempt < 5_000_000_000L) {
            return false;
        }

        lastStartAttempt = nowNanos;

        try {
            Process started = new ProcessBuilder(
                executable,
                "-NoLogo",
                "-NoProfile",
                "-NonInteractive",
                "-ExecutionPolicy", "Bypass",
                "-WindowStyle", "Hidden",
                "-File", script.toString()
            )
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();

            process = started;
            lastLineNanos = nowNanos;
            Thread reader = new Thread(() -> read(started), "vexance-smtc-reader");
            reader.setDaemon(true);
            reader.start();
            return true;
        } catch (Exception exception) {
            process = null;
            return false;
        }
    }

    private void read(Process sourceProcess) {
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(sourceProcess.getInputStream(), StandardCharsets.US_ASCII))) {
            String line;

            while (running && (line = reader.readLine()) != null) {
                String value = line.strip();

                if (value.equals("NONE") || value.indexOf('\t') >= 0) {
                    if (!lines.offer(value)) {
                        lines.poll();
                        lines.offer(value);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static MediaSnapshot parse(String line, long nowNanos) {
        String[] parts = line.split("\t", -1);

        if (parts.length < 7) {
            return null;
        }

        String title = decode(parts[1]);
        String artist = decode(parts[2]);
        String album = decode(parts[3]);

        if (title.isEmpty()) {
            return null;
        }

        long duration = parseLong(parts[4]);
        long position = parseLong(parts[5]);
        String artPath = decode(parts[6]);
        String artUrl = "";

        if (!artPath.isEmpty()) {
            try {
                Path path = Path.of(artPath);

                if (Files.isRegularFile(path)) {
                    artUrl = path.toUri().toString();
                }
            } catch (Exception ignored) {
            }
        }

        String state = MediaSnapshot.clean(parts[0]);

        return new MediaSnapshot(
            MediaSnapshot.key("smtc", "", title, artist, album),
            title,
            artist,
            album,
            Math.max(0L, duration),
            Math.max(0L, position),
            state.equalsIgnoreCase("Playing"),
            artUrl,
            nowNanos
        );
    }

    private static String decode(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        try {
            return MediaSnapshot.clean(new String(
                Base64.getDecoder().decode(value), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException exception) {
            return "";
        }
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value.strip());
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }

    private static String findPowerShell() {
        String found = CommandRunner.find("powershell.exe");

        if (found != null) {
            return found;
        }

        String systemRoot = System.getenv("SystemRoot");

        if (systemRoot != null) {
            Path fallback = Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0",
                "powershell.exe");

            if (Files.isRegularFile(fallback)) {
                return fallback.toString();
            }
        }

        return CommandRunner.find("pwsh");
    }

    private static Path createScript() {
        try {
            Path path = Files.createTempFile("vexance-smtc-", ".ps1");
            Files.writeString(path, scriptSource, StandardCharsets.UTF_8);
            path.toFile().deleteOnExit();
            return path;
        } catch (Exception exception) {
            return null;
        }
    }

    @Override
    public void close() {
        running = false;
        Process current = process;
        process = null;

        if (current != null) {
            current.destroyForcibly();

            try {
                current.waitFor(500L, TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        if (script != null) {
            try {
                Files.deleteIfExists(script);
            } catch (Exception ignored) {
            }
        }
    }
}
