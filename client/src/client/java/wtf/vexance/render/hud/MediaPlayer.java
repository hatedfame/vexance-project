package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import org.joml.Matrix4f;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.hud.media.ArtworkPreloader;
import wtf.vexance.render.hud.media.MediaArtTexture;
import wtf.vexance.render.hud.media.MediaArtwork;
import wtf.vexance.render.hud.media.MediaLyrics;
import wtf.vexance.render.hud.media.MediaService;
import wtf.vexance.render.hud.media.MediaSnapshot;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudLayout.Corner;
import wtf.vexance.render.layout.HudLayout.Slot;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfPipeline;

public final class MediaPlayer {
    public static final float width = 240.0F;

    private static final float padding = 8.0F;
    private static final float radius = 14.0F;
    private static final float gap = 12.0F;
    private static final float cover = 52.0F;
    private static final float coverRadius = 10.0F;
    private static final float bodyGap = 6.0F;
    private static final float titleSize = 13.0F;
    private static final float artistSize = 11.0F;
    private static final float timeSize = 11.0F;
    private static final float timeMargin = 2.0F;
    private static final float barHeight = 3.0F;
    private static final float barCorner = 2.0F;
    private static final int lyricVisibleLines = 5;
    private static final int lyricWindowRadius = 4;
    private static final float lyricGap = 6.0F;
    private static final float lyricZonePadding = 2.0F;
    private static final float lyricFocusLambda = 16.0F;
    private static final float lyricSize = 12.0F;
    private static final float lyricLineHeight = 1.35F;
    private static final float lyricSingleHeight = lyricSize * lyricLineHeight + 4.0F;
    private static final float layoutMargin = 16.0F;

    private static final char panelGlyph = (char) 0xE471;
    private static final char iconNote = '\uE474';

    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private static final MediaArtTexture artTexture = new MediaArtTexture();
    private static MediaSnapshot snapshot = MediaSnapshot.idle(System.nanoTime());

    private static float appear;
    private static float trackMix = 1.0F;
    private static float artMix;
    private static float barProgress;
    private static long lastNanos;

    private static String failedArtKey = "";

    private static float lyricExpand;
    private static float lyricIn = 1.0F;
    private static float lyricScroll;
    private static float lyricZoneHeight;
    private static float lyricFocus;
    private static String lyricFocusTrack = "";
    private static boolean lyricWindowWasEmpty = true;
    private static String lastActiveLyric = "";
    private static MediaLyrics.Karaoke currentKaraoke;
    private static LyricWindow lyricWindow = new LyricWindow(List.of(), 0, -1);

    private static boolean placed;
    private static float x;
    private static float y;
    private static float targetX;
    private static float targetY;
    private static float baseH;

    private record LyricWindow(List<String> lines, int firstIndex, int activeIndex) {
        String activeText() {
            if (activeIndex < 0 || activeIndex >= lines.size()) {
                return "";
            }

            return lines.get(activeIndex);
        }

        boolean isEmpty() {
            return lines.isEmpty();
        }
    }

    private record BodyLayout(float height, float titleCenter, float artistCenter,
        float timeCenter, float barTop) {
    }

    private MediaPlayer() {
    }

    public static void tick(MinecraftClient client) {
        if (client == null || !MediaPlayerConfig.enabled) {
            return;
        }

        MediaService.start();
        syncSnapshot();
        uploadArtwork();
        MediaLyrics.update(snapshot);
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean chat = client.currentScreen instanceof ChatScreen;

        if (!chat) {
            MediaPlayerSettings.close();
        }

        HudDrag.click("media", MediaPlayerSettings::toggle);

        if (!HudScreens.visible(client.currentScreen)) {
            appear = 0.0F;
            lastNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        if (MediaPlayerConfig.enabled) {
            MediaService.start();
            syncSnapshot();
            uploadArtwork();
        }

        boolean visible = MediaPlayerConfig.enabled
            && client.world != null
            && client.player != null
            && (snapshot.active() || chat || !MediaPlayerConfig.hideWhenIdle);
        appear = Motion.damp(appear, visible ? 1.0F : 0.0F, 10.0F, delta);

        if (!visible && appear < 0.02F) {
            appear = 0.0F;
            lastNanos = 0L;
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
        }

        if (textFont == null) {
            return;
        }

        layout(delta);

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));

        if (MediaPlayerSettings.active()) {
            RenderUtil.submit(() -> MediaPlayerSettings.draw(matrix));
        }
    }

    public static float width() {
        return panelWidth(HudSkin.scale());
    }

    public static float height() {
        return baseHeight(HudSkin.scale());
    }

    public static float positionX() {
        return x;
    }

    public static float positionY() {
        return y + panelHeightNow() + HudSkin.head(HudSkin.scale())
            + 6.0F * HudSkin.scale();
    }

    public static float positionTop() {
        return y;
    }

    private static void syncSnapshot() {
        MediaSnapshot next = MediaService.snapshot();
        String currentKey = snapshot.active() ? snapshot.key() : "";
        String nextKey = next.active() ? next.key() : "";

        if (!nextKey.equals(currentKey)) {
            trackMix = 0.0F;
            artMix = 0.0F;
            failedArtKey = "";
        }

        snapshot = next;
    }

    private static void uploadArtwork() {
        if (!MediaPlayerConfig.showAlbumArt || !snapshot.active()) {
            if (!artTexture.key().isEmpty()) {
                artTexture.close();
            }

            return;
        }

        if (artTexture.matches(snapshot.key()) || snapshot.key().equals(failedArtKey)) {
            return;
        }

        MediaArtwork artwork = MediaService.artwork();

        if (!artwork.hasData() || !snapshot.key().equals(artwork.key())) {
            return;
        }

        String key = snapshot.key();
        int[] argb = ArtworkPreloader.take(key);

        if (argb == null) {
            ArtworkPreloader.request(key, artwork.data());
            return;
        }

        if (!artTexture.uploadArgb(key, argb)) {
            failedArtKey = key;
        }
    }

    private static float panelWidth(float scale) {
        return HudSkin.widen(width * scale, "Медиа", panelGlyph, scale);
    }

    private static float baseHeight(float scale) {
        float inner = Math.max(cover * scale, bodyLayout(scale).height());
        return padding * 2.0F * scale + inner;
    }

    private static float lyricExtra(float scale) {
        return lyricZoneHeight + lyricGap * scale * smooth(lyricExpand);
    }

    private static float lyricTargetHeight(float scale) {
        if (MediaPlayerConfig.lyricsSingle) {
            return lyricSingleHeight * scale;
        }

        int lineCount = Math.max(1, Math.min(lyricVisibleLines, lyricWindow.lines().size()));
        float lineStep = lyricSize * lyricLineHeight * scale;
        return (lineCount - 1) * lineStep + (lyricSize + lyricZonePadding) * scale;
    }

    private static float panelHeightNow() {
        return baseH + lyricExtra(HudSkin.scale());
    }

    private static BodyLayout bodyLayout(float scale) {
        float gap = bodyGap * scale;
        float titleH = MediaPlayerConfig.showTitle ? titleSize * scale : 0.0F;
        float artistH = MediaPlayerConfig.showArtist ? artistSize * scale : 0.0F;
        float timeH = timeSize * scale + timeMargin * scale;
        float barH = MediaPlayerConfig.showProgress ? barHeight * scale : 0.0F;

        float titleCenter = 0.0F;
        float artistCenter = 0.0F;
        float timeCenter = 0.0F;
        float barTop = 0.0F;
        float cursor = 0.0F;
        boolean first = true;

        if (titleH > 0.0F) {
            if (!first) {
                cursor += gap;
            }

            titleCenter = cursor + titleH / 2.0F;
            cursor += titleH;
            first = false;
        }

        if (artistH > 0.0F) {
            if (!first) {
                cursor += gap;
            }

            artistCenter = cursor + artistH / 2.0F;
            cursor += artistH;
            first = false;
        }

        if (!first) {
            cursor += gap;
        }

        timeCenter = cursor + timeMargin * scale + timeSize * scale / 2.0F;
        cursor += timeH;

        if (barH > 0.0F) {
            cursor += gap;
            barTop = cursor;
            cursor += barH;
        }

        return new BodyLayout(cursor, titleCenter, artistCenter, timeCenter, barTop);
    }

    private static void layout(float delta) {
        float scale = HudSkin.scale();
        float panelW = panelWidth(scale);
        float margin = layoutMargin * scale;

        float baseTarget = baseHeight(scale);

        if (baseH <= 0.0F) {
            baseH = baseTarget;
        }

        baseH = Motion.damp(baseH, baseTarget, 12.0F, delta);

        lyricWindow = buildLyrics();
        String activeText = lyricWindow.activeText();
        boolean lyricOn = MediaPlayerConfig.showLyrics && !lyricWindow.isEmpty();
        lyricExpand = Motion.damp(lyricExpand, lyricOn ? 1.0F : 0.0F, 12.0F, delta);
        updateLyricFocus(delta);
        lyricZoneHeight = Motion.damp(lyricZoneHeight,
            lyricOn ? lyricTargetHeight(scale) : 0.0F, 12.0F, delta);

        if (lyricExpand < 0.004F && !lyricOn) {
            lyricExpand = 0.0F;
        }

        if (lyricExpand > 0.996F && lyricOn) {
            lyricExpand = 1.0F;
        }

        if (!activeText.equals(lastActiveLyric)) {
            lastActiveLyric = activeText;
            lyricIn = lyricOn ? 0.0F : 1.0F;
            lyricScroll = 0.0F;
        }

        lyricIn = Motion.damp(lyricIn, 1.0F, 18.0F, delta);
        lyricScroll += delta;

        float targetProgress = snapshot.active() && snapshot.durationMs() > 0L
            ? snapshot.progressAt(System.nanoTime()) : 0.0F;
        barProgress = Motion.damp(barProgress, targetProgress, 10.0F, delta);

        HudLayout.installIfAbsent("media", Slot.screen(Corner.bottomRight, margin, margin));

        float totalH = panelHeightNow() + HudSkin.head(scale);
        float[] slotPos = HudLayout.resolve("media", panelW, totalH,
            RenderUtil.scaledWidth(), RenderUtil.scaledHeight());

        if (!placed) {
            targetX = slotPos[0];
            targetY = slotPos[1];
            x = targetX;
            y = targetY;
            placed = true;
        }

        targetX = slotPos[0];
        targetY = slotPos[1];

        float maxX = Math.max(0.0F, RenderUtil.scaledWidth() - panelW);
        float maxY = Math.max(0.0F, RenderUtil.scaledHeight() - totalH);
        targetX = clamp(targetX, 0.0F, maxX);

        float restY = clamp(targetY, 0.0F, maxY);
        float slideY = clamp(restY - (1.0F - smooth(appear)) * 10.0F * scale, 0.0F, maxY);

        if (HudDrag.active("media")) {
            x = targetX;
            y = slideY;
        } else {
            x = Motion.damp(x, targetX, 16.0F, delta);
            y = Motion.damp(y, slideY, 16.0F, delta);
        }

        x = clamp(x, 0.0F, maxX);
        y = clamp(y, 0.0F, maxY);

        trackMix = Motion.damp(trackMix, 1.0F, 10.0F, delta);
        float artTarget = snapshot.active() && artTexture.matches(snapshot.key()) ? 1.0F : 0.0F;
        artMix = Motion.damp(artMix, artTarget, 10.0F, delta);

        if (trackMix > 0.999F) {
            trackMix = 1.0F;
        }

        float head = HudSkin.head(scale);
        HudLayout.report("media", x, y - head, panelW, totalH);
    }

    private static void updateLyricFocus(float delta) {
        float focusTarget = lyricWindow.firstIndex() + Math.max(0, lyricWindow.activeIndex());
        String trackKey = snapshot.active() ? snapshot.key() : "";

        if (!trackKey.equals(lyricFocusTrack) || lyricWindowWasEmpty) {
            lyricFocusTrack = trackKey;
            lyricFocus = focusTarget;
        } else {
            lyricFocus = Motion.damp(lyricFocus, focusTarget, lyricFocusLambda, delta);
        }

        lyricWindowWasEmpty = lyricWindow.isEmpty();
    }

    private static LyricWindow buildLyrics() {
        currentKaraoke = null;

        if (!snapshot.active()) {
            return new LyricWindow(List.of(), 0, -1);
        }

        if (isTestTrack()) {
            return new LyricWindow(List.of("Текст песни"), 0, 0);
        }

        long position = snapshot.positionAt(System.nanoTime());
        MediaLyrics.Karaoke karaoke = MediaLyrics.karaoke(snapshot.key(), position);
        currentKaraoke = karaoke;

        List<MediaLyrics.Line> synced = MediaLyrics.lines();

        if (!synced.isEmpty()) {
            int active = -1;

            for (int i = 0; i < synced.size(); i++) {
                if (synced.get(i).startMs() <= position) {
                    active = i;
                } else {
                    break;
                }
            }

            int center = Math.max(0, active);
            int from = Math.max(0, center - lyricWindowRadius);
            int to = Math.min(synced.size(), center + lyricWindowRadius + 1);
            List<String> lines = new ArrayList<>(to - from);

            for (int i = from; i < to; i++) {
                lines.add(synced.get(i).text());
            }

            return new LyricWindow(lines, from, active < 0 ? -1 : active - from);
        }

        if (karaoke != null && !karaoke.text().isEmpty()) {
            return new LyricWindow(List.of(karaoke.text()), 0, 0);
        }

        String line = MediaLyrics.lineAt(snapshot.key(), position);

        if (!line.isEmpty()) {
            return new LyricWindow(List.of(line), 0, 0);
        }

        return new LyricWindow(List.of(), 0, -1);
    }

    private static void draw(Matrix4f matrix) {
        float scale = HudSkin.scale();
        float panelH = panelHeightNow();
        float round = radius * scale;
        float panelW = panelWidth(scale);
        float ease = smooth(appear);
        float head = HudSkin.head(scale);

        if (head > 0.0F) {
            HudSkin.drawHeader(matrix, x, panelW, y - head, scale, ease, "Медиа", panelGlyph);
        }

        HudSkin.drawPanel(matrix, x, y, panelW, panelH, round, ease);

        drawBody(matrix, panelW, scale, ease);
        drawLyrics(matrix, panelW, panelH, scale, ease);
    }

    private static void drawBody(Matrix4f matrix, float panelW, float scale, float ease) {
        float pad = padding * scale;
        float coverSize = cover * scale;
        BodyLayout body = bodyLayout(scale);
        float innerHeight = baseH - pad * 2.0F;
        float coverY = y + pad + Math.max(0.0F, (innerHeight - coverSize) / 2.0F);
        float bodyX = x + pad + coverSize + gap * scale;
        float bodyW = Math.max(0.0F, panelW - pad * 2.0F - coverSize - gap * scale);
        float bodyTop = y + pad + Math.max(0.0F, (innerHeight - body.height()) / 2.0F);

        drawArt(matrix, x + pad, coverY, coverSize, scale, ease);

        if (bodyW <= 0.0F) {
            return;
        }

        float mix = smooth(trackMix);
        float textShift = (1.0F - mix) * 2.0F * scale;

        if (MediaPlayerConfig.showTitle) {
            drawText(matrix, titleFor(snapshot), bodyX, bodyTop + body.titleCenter() + textShift,
                bodyW, titleSize * scale, ease * mix);
        }

        if (MediaPlayerConfig.showArtist) {
            drawText(matrix, artistFor(snapshot), bodyX, bodyTop + body.artistCenter() + textShift,
                bodyW, artistSize * scale, ease * mix * 0.6F);
        }

        drawTimes(matrix, bodyX, bodyTop + body.timeCenter(), bodyW, timeSize * scale, ease);

        if (MediaPlayerConfig.showProgress) {
            drawProgress(matrix, bodyX, bodyTop + body.barTop(), bodyW, scale, ease);
        }
    }

    private static void drawText(Matrix4f matrix, String value, float tx, float centerY,
        float maxWidth, float size, float alpha) {
        String fitted = fit(value, size, maxWidth);

        if (fitted.isEmpty() || alpha <= 0.001F) {
            return;
        }

        int color = snapshot.active() ? Theme.hudText() : Theme.hudTextDim();
        Ui.text(matrix, textFont, fitted, tx, Ui.textTop(textFont, centerY, size), size,
            faded(color, alpha));
    }

    private static void drawTimes(Matrix4f matrix, float tx, float centerY, float maxWidth,
        float size, float alpha) {
        long duration = snapshot.durationMs();
        long position = snapshot.active() ? snapshot.positionAt(System.nanoTime()) : 0L;
        String current = formatTime(position);
        String total = duration > 0L ? formatTime(duration) : "0:00";
        int color = withOpacity(Theme.hudText(), 0.8F * alpha);

        Ui.text(matrix, textFont, current, tx, Ui.textTop(textFont, centerY, size), size, color);

        float totalWidth = Ui.width(textFont, total, size);
        Ui.text(matrix, textFont, total, tx + maxWidth - totalWidth,
            Ui.textTop(textFont, centerY, size), size, color);
    }

    private static void drawProgress(Matrix4f matrix, float tx, float top, float width,
        float scale, float ease) {
        float height = barHeight * scale;
        float barRadius = barCorner * scale;

        RenderUtil.drawRoundedRect(matrix, tx, top, width, height, barRadius,
            withOpacity(Theme.hudText(), 0.15F * ease));

        float progress = clamp(smooth(barProgress), 0.0F, 1.0F);
        float fill = width * progress;

        if (fill > 0.5F) {
            RenderUtil.drawRoundedRect(matrix, tx, top, fill, height,
                Math.min(barRadius, fill / 2.0F), faded(Theme.hudText(), ease));
        }
    }

    private static void drawArt(Matrix4f matrix, float ax, float ay, float size, float scale,
        float fade) {
        float round = coverRadius * scale;
        boolean artworkReady = snapshot.active() && artTexture.matches(snapshot.key())
            && artMix > 0.01F;

        if (!artworkReady) {
            RenderUtil.drawRoundedRect(matrix, ax, ay, size, size, round,
                faded(Theme.hudKeyBg(), fade));

            if (iconFont != null) {
                Ui.glyph(matrix, iconFont, String.valueOf(iconNote),
                    ax + size / 2.0F, ay + size / 2.0F, 18.0F * scale,
                    faded(Theme.hudTextDim(), fade * 0.55F));
            }

            return;
        }

        if (artMix < 0.999F) {
            RenderUtil.drawRoundedRect(matrix, ax, ay, size, size, round,
                faded(Theme.hudKeyBg(), fade * (1.0F - artMix)));
        }

        artTexture.draw(matrix, ax, ay, size, round, fade * smooth(artMix));
    }

    private static void drawLyrics(Matrix4f matrix, float panelW, float panelH, float scale,
        float ease) {
        if (lyricWindow.isEmpty() || !MediaPlayerConfig.showLyrics) {
            return;
        }

        float expand = smooth(lyricExpand);

        if (expand <= 0.004F) {
            return;
        }

        float pad = padding * scale;
        float zoneX = x + pad;
        float zoneW = Math.max(0.0F, panelW - pad * 2.0F);
        float gap = lyricGap * scale * expand;
        float zoneY = y + baseH + gap;
        float zoneH = Math.max(0.0F, panelH - baseH - gap);

        if (zoneW <= 0.0F || zoneH <= 0.0F) {
            return;
        }

        RenderUtil.pushScissor(zoneX, zoneY, zoneW, zoneH);

        try {
            float lineStep = lyricSize * lyricLineHeight * scale;
            float centerY = zoneY + zoneH / 2.0F;
            float alpha = ease * expand;
            float activeAlpha = alpha * smooth(lyricIn);
            int focus = Math.max(0, lyricWindow.activeIndex());

            if (MediaPlayerConfig.lyricsSingle) {
                drawLyricLine(matrix, lyricWindow.lines().get(focus), zoneX + 2.0F * scale,
                    zoneW - 4.0F * scale, centerY, activeAlpha, scale, true);
            } else {
                for (int i = 0; i < lyricWindow.lines().size(); i++) {
                    int lineIndex = lyricWindow.firstIndex() + i;
                    boolean active = lineIndex == lyricWindow.activeIndex();
                    float lineCenter = centerY + (lineIndex - lyricFocus) * lineStep;
                    drawLyricLine(matrix, lyricWindow.lines().get(i), zoneX + 2.0F * scale,
                        zoneW - 4.0F * scale, lineCenter, active ? activeAlpha : alpha * 0.4F,
                        scale, active);
                }
            }
        } finally {
            RenderUtil.popScissor();
        }
    }

    private static void drawLyricLine(Matrix4f matrix, String text, float lineX, float lineW,
        float centerY, float alpha, float scale, boolean active) {
        if (alpha <= 0.001F || lineW <= 0.0F || text.isEmpty()) {
            return;
        }

        float size = lyricSize * scale;
        float top = Ui.textTop(textFont, centerY, size);
        float overflow = Ui.width(textFont, text, size) - lineW;
        float offset = active && overflow > 0.0F ? marqueeOffset(overflow, scale) : 0.0F;
        MediaLyrics.Karaoke karaoke = active ? currentKaraoke : null;

        if (karaoke != null && karaoke.text().equals(text)) {
            drawKaraoke(matrix, karaoke, lineX - offset, size, top, alpha);
            return;
        }

        Ui.text(matrix, textFont, text, lineX - offset, top, size,
            faded(Theme.hudText(), alpha));
    }

    private static float marqueeOffset(float overflow, float scale) {
        float speed = 30.0F * scale;
        float pause = 0.9F;
        float moveTime = overflow / Math.max(speed, 0.01F);
        float cycle = (pause + moveTime) * 2.0F;
        float time = lyricScroll % cycle;
        float phase;

        if (time < pause) {
            phase = 0.0F;
        } else if (time < pause + moveTime) {
            phase = (time - pause) / moveTime;
        } else if (time < pause * 2.0F + moveTime) {
            phase = 1.0F;
        } else {
            phase = 1.0F - (time - pause * 2.0F - moveTime) / moveTime;
        }

        return overflow * smooth(phase);
    }

    private static void drawKaraoke(Matrix4f matrix, MediaLyrics.Karaoke karaoke,
        float lineX, float size, float top, float alpha) {
        float cursor = lineX;

        if (!karaoke.prefix().isEmpty()) {
            Ui.text(matrix, textFont, karaoke.prefix(), cursor, top, size,
                faded(Theme.hudText(), alpha));
            cursor += Ui.width(textFont, karaoke.prefix(), size);
        }

        if (!karaoke.active().isEmpty()) {
            MsdfPipeline.drawStringOutline(matrix, textFont, karaoke.active(), cursor, top,
                size, faded(Theme.hudText(), alpha), alpha * 0.5F, 1.6F);
            cursor += Ui.width(textFont, karaoke.active(), size);
        }

        if (!karaoke.suffix().isEmpty()) {
            Ui.text(matrix, textFont, karaoke.suffix(), cursor, top, size,
                faded(Theme.hudText(), alpha));
        }
    }

    private static boolean isTestTrack() {
        return "Test".equals(snapshot.title()) && "Test".equals(snapshot.artist());
    }

    private static String titleFor(MediaSnapshot value) {
        if (!value.active()) {
            return "Текст песни";
        }

        return value.title().isBlank() ? "Без названия" : value.title();
    }

    private static String artistFor(MediaSnapshot value) {
        if (!value.active()) {
            return "Vexance";
        }

        if (!value.artist().isBlank()) {
            return value.artist();
        }

        return value.album().isBlank() ? "Неизвестный исполнитель" : value.album();
    }

    private static String formatTime(long milliseconds) {
        long totalSeconds = Math.max(0L, milliseconds) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return minutes + ":" + (seconds < 10L ? "0" : "") + seconds;
    }

    private static String fit(String value, float size, float maxWidth) {
        if (value == null || value.isEmpty() || maxWidth <= 0.0F || textFont == null) {
            return "";
        }

        if (Ui.width(textFont, value, size) <= maxWidth) {
            return value;
        }

        String ellipsis = "...";
        float ellipsisWidth = Ui.width(textFont, ellipsis, size);

        if (maxWidth <= ellipsisWidth) {
            return "";
        }

        int low = 0;
        int high = value.length();

        while (low < high) {
            int middle = (low + high + 1) >>> 1;

            if (Ui.width(textFont, value.substring(0, middle), size) + ellipsisWidth <= maxWidth) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }

        if (low > 0 && Character.isHighSurrogate(value.charAt(low - 1))) {
            low--;
        }

        return value.substring(0, low).stripTrailing() + ellipsis;
    }

    private static int withOpacity(int color, float opacity) {
        return Ui.withAlpha(color, Math.round((color >>> 24) * opacity));
    }

    private static int faded(int color, float fade) {
        return Ui.withAlpha(color, Math.round((color >>> 24) * fade));
    }

    private static float smooth(float value) {
        float clamped = clamp(value, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}