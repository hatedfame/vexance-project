package wtf.vexance.render.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudLayout.Corner;
import wtf.vexance.render.layout.HudLayout.Slot;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class Watermark {
    private static final float margin = 10.0F;
    private static final float padLeft = 8.0F;
    private static final float padRight = 12.0F;
    private static final float padVertical = 5.0F;
    private static final float panelGap = 14.0F;
    private static final float brandGap = 7.0F;
    private static final float markSize = 20.0F;
    private static final float nameSize = 15.0F;
    private static final float nickSize = 13.0F;
    private static final float brandIconSize = 16.0F;
    private static final float statGap = 6.0F;
    private static final float statSize = 14.0F;
    private static final float statIconSize = 15.0F;
    private static final float statsGap = 14.0F;
    private static final float suffixSize = 12.0F;
    private static final float infoGap = 8.0F;
    private static final float separatorWidth = 1.0F;
    private static final float separatorHeight = 14.0F;
    private static final float coordsGap = 12.0F;
    private static final float labelGap = 4.0F;
    private static final float markGlyphScale = 1.07F;
    private static final int watermarkDelta = 1;
    private static final int watermarkMonoton = 2;

    private static final int iconGauge = 0xE2FF;
    private static final int iconWifi = 0xE721;
    private static final int iconBoxes = 0xE0E5;
    private static final int iconUser = 0xE6DD;

    private static MsdfFont textFont;
    private static MsdfFont iconFont;
    private static MsdfFont logoFont;

    private static float x;
    private static float y;
    private static float width;
    private static float height;
    private static float infoX;
    private static float infoY;
    private static float infoW;
    private static float infoH;
    private static float appear;
    private static float frameDelta = 0.016F;

    private Watermark() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            clear();
            return;
        }

        tick(client);
    }

    private static void tick(MinecraftClient client) {
        if (textFont == null || iconFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
            logoFont = Msdf.font("logo");
        }

        if (textFont == null || iconFont == null || !textFont.isLoaded() || !iconFont.isLoaded()) {
            return;
        }

        frameDelta = 0.016F;
        boolean active = HudConfig.watermarkEnabled && HudConfig.hudEnabled && client.player != null;
        appear = Motion.damp(appear, active ? 1.0F : 0.0F, 10.0F, frameDelta);

        if (!active && appear < 0.02F) {
            clear();
            return;
        }

        float scale = HudSkin.scale();
        width = padLeft * scale + brandWidth(scale) + panelGap * scale
            + statsWidth(scale) + padRight * scale;
        height = (markSize + padVertical * 2.0F) * scale;
        infoW = padLeft * scale + bpsWidth(scale) + panelGap * scale
            + separatorWidth * scale + panelGap * scale + coordsWidth(scale) + padRight * scale;
        infoH = (statIconSize + padVertical * 2.0F) * scale;

        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();
        HudLayout.installIfAbsent("watermark", Slot.screen(Corner.topCenter, 0.0F, margin));
        float[] slotPos = HudLayout.resolve("watermark", width, height, screenWidth, screenHeight);
        x = slotPos[0];
        y = slotPos[1];
        infoX = Math.round((screenWidth - infoW) / 2.0F);
        infoY = y + height + infoGap * scale;
        HudLayout.report("watermark", x, y, width, height);
        HudDrag.click("watermark", WatermarkSettings::toggle);

        float ease = Motion.smoothstep(Math.min(1.0F, appear));
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, ease));
    }

    private static void draw(Matrix4f matrix, float ease) {
        float scale = HudSkin.scale();
        float padL = padLeft * scale;
        float gap = panelGap * scale;
        float icon = statIconSize * scale;
        float mark = markSize * scale;
        float round = height / 2.0F;
        float infoRound = infoH / 2.0F;

        if (HudConfig.watermarkStyle == watermarkDelta) {
            drawDelta(matrix, scale, ease);
            return;
        }

        HudSkin.drawPanel(matrix, x, y, width, height, round, ease);

        if (HudConfig.watermarkStyle != watermarkMonoton) {
            HudSkin.drawPanel(matrix, infoX, infoY, infoW, infoH, infoRound, ease);
        }

        float centerY = y + height / 2.0F;
        float cursor = x + padL;

        drawMark(matrix, cursor, centerY - mark / 2.0F, mark, ease);
        cursor += mark + brandGap * scale;

        Ui.text(matrix, textFont, "vexance", cursor, Ui.textTop(textFont, centerY, nameSize * scale),
            nameSize * scale, faded(Theme.hudText(), 255.0F, ease));
        cursor += Ui.width(textFont, "vexance", nameSize * scale) + brandGap * scale;

        glyphIcon(matrix, iconUser, cursor + brandIconSize * scale / 2.0F, centerY,
            brandIconSize * scale, faded(Theme.hudText(), 191.0F, ease));
        cursor += brandIconSize * scale + brandGap * scale;

        String nick = nick();
        Ui.text(matrix, textFont, nick, cursor, Ui.textTop(textFont, centerY, nickSize * scale),
            nickSize * scale, faded(Theme.hudText(), 217.0F, ease));
        cursor += Ui.width(textFont, nick, nickSize * scale) + gap;

        glyphIcon(matrix, iconGauge, cursor + icon / 2.0F, centerY, icon,
            faded(Theme.hudText(), 191.0F, ease));
        cursor += icon + statGap * scale;
        String fps = String.valueOf(fps());
        Ui.text(matrix, textFont, fps, cursor, Ui.textTop(textFont, centerY, statSize * scale),
            statSize * scale, faded(Theme.hudText(), 255.0F, ease));
        cursor += Ui.width(textFont, fps, statSize * scale) + statsGap * scale;

        glyphIcon(matrix, iconWifi, cursor + icon / 2.0F, centerY, icon,
            faded(Theme.hudText(), 191.0F, ease));
        cursor += icon + statGap * scale;
        String ping = String.valueOf(ping());
        Ui.text(matrix, textFont, ping, cursor, Ui.textTop(textFont, centerY, statSize * scale),
            statSize * scale, faded(Theme.hudText(), 255.0F, ease));

        if (HudConfig.watermarkStyle != watermarkMonoton) {
            drawInfo(matrix, scale, ease);
        }

        RenderUtil.submit(() -> WatermarkSettings.draw(matrix));
    }

    private static void drawDelta(Matrix4f matrix, float scale, float ease) {
        float centerY = y + height / 2.0F;
        float cursor = x + padLeft * scale;
        float mark = markSize * scale;
        drawMark(matrix, cursor, centerY - mark / 2.0F, mark, ease);
        cursor += mark + brandGap * scale;
        deltaText(matrix, "vexance", cursor, centerY, nameSize * scale, ease);
        cursor += Ui.width(textFont, "vexance", nameSize * scale) + brandGap * scale;
        String nick = nick();
        deltaText(matrix, nick, cursor, centerY, nickSize * scale, ease);
        cursor += Ui.width(textFont, nick, nickSize * scale) + brandGap * scale;
        String fps = String.valueOf(fps());
        deltaText(matrix, fps, cursor, centerY, statSize * scale, ease);
        cursor += Ui.width(textFont, fps, statSize * scale) + brandGap * scale;
        deltaText(matrix, String.valueOf(ping()), cursor, centerY, statSize * scale, ease);
    }

    private static void deltaText(Matrix4f matrix, String text, float x, float centerY,
        float size, float ease) {
        float shadow = HudSkin.scale();
        float top = Ui.textTop(textFont, centerY, size);
        Ui.text(matrix, textFont, text, x + shadow, top + shadow, size,
            Ui.withAlpha(0xFF000000, Math.round(160.0F * ease)));
        Ui.text(matrix, textFont, text, x, top, size,
            faded(Theme.hudText(), 255.0F, ease));
    }

    private static void drawInfo(Matrix4f matrix, float scale, float ease) {
        float padL = padLeft * scale;
        float gap = panelGap * scale;
        float icon = statIconSize * scale;
        float centerY = infoY + infoH / 2.0F;
        float cursor = infoX + padL;

        glyphIcon(matrix, iconBoxes, cursor + icon / 2.0F, centerY, icon,
            faded(Theme.hudText(), 191.0F, ease));
        cursor += icon + statGap * scale;

        String bps = String.valueOf(bps());
        Ui.text(matrix, textFont, bps, cursor, Ui.textTop(textFont, centerY, statSize * scale),
            statSize * scale, faded(Theme.hudText(), 255.0F, ease));
        cursor += Ui.width(textFont, bps, statSize * scale) + statGap * scale;

        Ui.text(matrix, textFont, "bps", cursor, Ui.textTop(textFont, centerY, suffixSize * scale),
            suffixSize * scale, faded(Theme.hudText(), 153.0F, ease));
        cursor += Ui.width(textFont, "bps", suffixSize * scale) + gap;

        RenderUtil.drawRoundedRect(matrix, cursor, centerY - separatorHeight * scale / 2.0F,
            separatorWidth * scale, separatorHeight * scale, separatorWidth * scale / 2.0F,
            faded(Theme.hudText(), 64.0F, ease));
        cursor += separatorWidth * scale + gap;

        drawCoords(matrix, cursor, centerY, scale, ease);
    }

    private static void drawMark(Matrix4f matrix, float x, float y, float size, float ease) {
        if (logoFont == null || !logoFont.isLoaded()) {
            return;
        }

        Ui.glyph(matrix, logoFont, wtf.vexance.irc.IrcNames.logoGlyph, x + size / 2.0F,
            y + size / 2.0F, size * markGlyphScale, faded(Theme.hudText(), 255.0F, ease));
    }

    private static void drawCoords(Matrix4f matrix, float startX, float centerY, float scale, float ease) {
        MinecraftClient client = MinecraftClient.getInstance();
        String xValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getX()));
        String yValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getY()));
        String zValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getZ()));
        float textSize = statSize * scale;
        float top = Ui.textTop(textFont, centerY, textSize);
        int labelColor = faded(Theme.hudText(), 153.0F, ease);
        int valueColor = faded(Theme.hudText(), 255.0F, ease);
        float cursor = startX;

        cursor = coordPart(matrix, "x", xValue, cursor, top, textSize, scale, labelColor, valueColor);
        cursor += coordsGap * scale;
        cursor = coordPart(matrix, "y", yValue, cursor, top, textSize, scale, labelColor, valueColor);
        cursor += coordsGap * scale;
        coordPart(matrix, "z", zValue, cursor, top, textSize, scale, labelColor, valueColor);
    }

    private static float coordPart(Matrix4f matrix, String label, String value, float x, float top,
        float textSize, float scale, int labelColor, int valueColor) {
        Ui.text(matrix, textFont, label, x, top, textSize, labelColor);
        float labelWidth = Ui.width(textFont, label, textSize) + labelGap * scale;
        Ui.text(matrix, textFont, value, x + labelWidth, top, textSize, valueColor);
        return x + labelWidth + Ui.width(textFont, value, textSize);
    }

    private static float brandWidth(float scale) {
        return markSize * scale + brandGap * scale
            + Ui.width(textFont, "vexance", nameSize * scale) + brandGap * scale
            + brandIconSize * scale + brandGap * scale
            + Ui.width(textFont, nick(), nickSize * scale);
    }

    private static float statsWidth(float scale) {
        return statWidth(scale, String.valueOf(fps())) + statsGap * scale
            + statWidth(scale, String.valueOf(ping()));
    }

    private static float statWidth(float scale, String value) {
        return statIconSize * scale + statGap * scale + Ui.width(textFont, value, statSize * scale);
    }

    private static float bpsWidth(float scale) {
        return statIconSize * scale + statGap * scale
            + Ui.width(textFont, String.valueOf(bps()), statSize * scale) + statGap * scale
            + Ui.width(textFont, "bps", suffixSize * scale);
    }

    private static float coordsWidth(float scale) {
        MinecraftClient client = MinecraftClient.getInstance();
        String xValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getX()));
        String yValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getY()));
        String zValue = client.player == null ? "0" : String.valueOf((int) Math.floor(client.player.getZ()));
        float textSize = statSize * scale;
        float gap = coordsGap * scale;
        return coordWidth("x", xValue, textSize, scale) + gap
            + coordWidth("y", yValue, textSize, scale) + gap
            + coordWidth("z", zValue, textSize, scale);
    }

    private static float coordWidth(String label, String value, float textSize, float scale) {
        return Ui.width(textFont, label, textSize) + labelGap * scale
            + Ui.width(textFont, value, textSize);
    }

    private static void glyphIcon(Matrix4f matrix, int codePoint, float centerX, float centerY,
        float size, int color) {
        if (iconFont == null) {
            return;
        }
        Ui.glyph(matrix, iconFont, new String(Character.toChars(codePoint)), centerX, centerY, size, color);
    }

    private static int faded(int color, float alpha, float ease) {
        return Ui.withAlpha(color, Math.round(alpha * ease));
    }

    private static int fps() {
        return MinecraftClient.getInstance().getCurrentFps();
    }

    private static int ping() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getNetworkHandler() == null) {
            return 0;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? 0 : Math.max(0, entry.getLatency());
    }

    private static int bps() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return 0;
        }
        double deltaX = client.player.getX() - client.player.lastRenderX;
        double deltaZ = client.player.getZ() - client.player.lastRenderZ;
        return (int) Math.round(Math.sqrt(deltaX * deltaX + deltaZ * deltaZ) * 20.0D);
    }

    private static String nick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return "Player";
        }
        return client.player.getGameProfile().name();
    }

    public static boolean deltaStyle() {
        return false;
    }

    public static float positionX() {
        return x;
    }

    public static float positionY() {
        return y + height + 6.0F * HudSkin.scale();
    }

    public static float positionTop() {
        return y;
    }

    private static void clear() {
        appear = 0.0F;
    }
}
