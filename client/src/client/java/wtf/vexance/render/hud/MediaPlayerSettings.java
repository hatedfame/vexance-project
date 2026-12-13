package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class MediaPlayerSettings {
    private static final String[] labels = {"Без текста песни", "Одна строка",
        "Без автора", "Без названия и автора"};
    private static final int exitRow = labels.length;

    private static String[] outputs = {""};

    private static boolean open;
    private static float appear;
    private static long lastNanos;
    private static float panelX;
    private static float panelY;
    private static float panelW;
    private static float panelH;
    private static float rowH;
    private static final float[] rowsY = new float[exitRow + 1];

    private static MsdfFont textFont;

    private MediaPlayerSettings() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static boolean active() {
        return open || appear > 0.02F;
    }

    public static void toggle() {
        open = !open;

        if (open) {
            rebuildOutputs();
        }
    }

    private static void rebuildOutputs() {
        List<String> found = new ArrayList<>();
        found.add("");
        SourceDataLine.Info info = new SourceDataLine.Info(SourceDataLine.class,
            new AudioFormat(44100.0F, 16, 2, true, false));

        for (javax.sound.sampled.Mixer.Info source : AudioSystem.getMixerInfo()) {
            try {
                if (AudioSystem.getMixer(source).isLineSupported(info)) {
                    found.add(source.getName());
                }
            } catch (Exception ignored) {
            }
        }

        outputs = found.toArray(new String[0]);
    }

    public static void close() {
        open = false;
    }

    public static void draw(Matrix4f matrix) {
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        appear = Motion.damp(appear, open ? 1.0F : 0.0F, 11.0F, delta);

        if (!open && appear < 0.02F) {
            appear = 0.0F;
            lastNanos = 0L;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }

        if (textFont == null) {
            return;
        }

        float scale = Ui.scale;
        float ease = appear * appear * (3.0F - 2.0F * appear);
        float slide = (1.0F - ease) * 8.0F * scale;
        float padding = 9.0F * scale;
        rowH = 20.0F * scale;
        float size = 11.5F * scale;
        float check = 12.0F * scale;
        float radius = 6.0F * scale;
        float widest = 0.0F;

        for (String label : labels) {
            widest = Math.max(widest, Ui.width(textFont, label, size));
        }

        widest += check + 4.0F * scale;
        String state = cut(MediaPlayerConfig.mediaOutput.isEmpty()
            ? "Авто" : MediaPlayerConfig.mediaOutput);
        float exitNeed = Ui.width(textFont, "Выход", size) + 18.0F * scale
            + Ui.width(textFont, state, size);

        for (String option : outputs) {
            exitNeed = Math.max(exitNeed, Ui.width(textFont, cut(option), size)
                + Ui.width(textFont, "Выход", size) + 18.0F * scale);
        }

        panelW = padding * 2.0F + Math.max(widest, exitNeed);
        panelH = padding * 2.0F + rowH * (exitRow + 1);

        float anchorX = MediaPlayer.positionX();
        float below = MediaPlayer.positionY();
        panelX = Math.max(0.0F, Math.min(RenderUtil.scaledWidth() - panelW, anchorX));
        panelY = below + panelH <= RenderUtil.scaledHeight()
            ? below
            : Math.max(0.0F, MediaPlayer.positionTop() - panelH - 6.0F * scale);
        panelY += slide;

        panel(matrix, panelX, panelY, panelW, panelH, radius, HudConfig.blurEnabled, ease);

        for (int i = 0; i < exitRow; i++) {
            float rowY = panelY + padding + rowH * i;
            rowsY[i] = rowY;
            boolean checked = value(i);
            float centerY = rowY + rowH / 2.0F;
            int color = checked ? Theme.hudText() : Theme.hudTextDim();
            Ui.text(matrix, textFont, labels[i], panelX + padding,
                Ui.textTop(textFont, centerY, size), size, Ui.withAlpha(color,
                    Math.round((color >>> 24) * ease)));

            float checkX = panelX + panelW - padding - check;
            RenderUtil.drawRoundedRect(matrix, checkX, centerY - check / 2.0F, check, check,
                check / 3.0F, Ui.withAlpha(Theme.hudText(), Math.round((checked ? 64 : 28) * ease)));

            if (checked) {
                float inner = check / 2.0F;
                RenderUtil.drawRoundedRect(matrix, checkX + (check - inner) / 2.0F,
                    centerY - inner / 2.0F, inner, inner, inner / 2.0F,
                    Ui.withAlpha(Theme.accent(), Math.round(255.0F * ease)));
            }
        }

        float exitY = panelY + padding + rowH * exitRow;
        rowsY[exitRow] = exitY;
        float exitCenterY = exitY + rowH / 2.0F;
        boolean custom = !MediaPlayerConfig.mediaOutput.isEmpty();
        int labelColor = custom ? Theme.hudText() : Theme.hudTextDim();
        Ui.text(matrix, textFont, "Выход", panelX + padding,
            Ui.textTop(textFont, exitCenterY, size), size,
            Ui.withAlpha(labelColor, Math.round((labelColor >>> 24) * ease)));
        int stateColor = custom ? Theme.accent() : Theme.hudTextDim();
        Ui.text(matrix, textFont, state, panelX + panelW - padding
            - Ui.width(textFont, state, size),
            Ui.textTop(textFont, exitCenterY, size), size,
            Ui.withAlpha(stateColor, Math.round((stateColor >>> 24) * ease)));
    }

    public static int containsRow(double x, double y) {
        if (!open) {
            return -1;
        }

        for (int i = 0; i <= exitRow; i++) {
            if (y >= rowsY[i] && y < rowsY[i] + rowH && x >= panelX && x <= panelX + panelW) {
                return i;
            }
        }

        return -1;
    }

    public static boolean within(double x, double y) {
        return open && x >= panelX && y >= panelY && x <= panelX + panelW && y <= panelY + panelH;
    }

    public static void clickRow(int row) {
        if (row == exitRow) {
            int index = -1;

            for (int i = 0; i < outputs.length; i++) {
                if (outputs[i].equals(MediaPlayerConfig.mediaOutput)) {
                    index = i;
                    break;
                }
            }

            MediaPlayerConfig.mediaOutput = outputs[(index + 1) % outputs.length];
            return;
        }

        switch (row) {
            case 0 -> MediaPlayerConfig.showLyrics = !MediaPlayerConfig.showLyrics;
            case 1 -> MediaPlayerConfig.lyricsSingle = !MediaPlayerConfig.lyricsSingle;
            case 2 -> MediaPlayerConfig.showArtist = !MediaPlayerConfig.showArtist;
            default -> {
                boolean both = MediaPlayerConfig.showTitle && MediaPlayerConfig.showArtist;
                MediaPlayerConfig.showTitle = !both;
                MediaPlayerConfig.showArtist = !both;
            }
        }
    }

    private static String cut(String value) {
        return value.length() <= 24 ? value
            : value.substring(0, 22).replaceAll("\\s+$", "") + "...";
    }

    private static boolean value(int row) {
        return switch (row) {
            case 0 -> !MediaPlayerConfig.showLyrics;
            case 1 -> MediaPlayerConfig.lyricsSingle;
            case 2 -> !MediaPlayerConfig.showArtist;
            default -> !MediaPlayerConfig.showTitle && !MediaPlayerConfig.showArtist;
        };
    }

    private static void panel(Matrix4f matrix, float x, float y, float width, float height,
        float radius, boolean blur, float ease) {
        if (blur) {
            RenderUtil.drawBlur(matrix, x, y, width, height, radius, HudConfig.blurStrength);
        }

        RenderUtil.drawRoundedRect(matrix, x - Ui.scale, y - Ui.scale, width + 2.0F * Ui.scale,
            height + 2.0F * Ui.scale, radius + Ui.scale,
            Ui.withAlpha(Theme.hudBorder(), Math.round(26.0F * ease)));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * ease)));
    }
}
