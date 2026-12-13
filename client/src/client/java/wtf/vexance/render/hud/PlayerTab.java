package wtf.vexance.render.hud;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.irc.IrcNames;
import wtf.vexance.mixin.PlayerListHudAccessor;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class PlayerTab {
    private static final int maxRows = 20;
    private static final float rowHeight = 20.0F;
    private static final float headSize = 16.0F;
    private static final float nameSize = 14.0F;
    private static final float titleSize = 12.0F;
    private static final float pingWidth = 15.0F;
    private static final float padding = 7.0F;
    private static final float columnGap = 8.0F;
    private static final float nameGap = 5.0F;
    private static final float radius = 14.0F;
    private static final float maxNameWidth = 150.0F;
    private static final float titleGap = 5.0F;
    private static final float skinSize = 64.0F;
    private static final float headU = 8.0F / skinSize;
    private static final float headV = 8.0F / skinSize;
    private static final float hatU = 40.0F / skinSize;
    private static final float headSizeUv = 8.0F / skinSize;

    private static MsdfFont textFont;

    private PlayerTab() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudConfig.hudEnabled || client.world == null || client.player == null
            || client.currentScreen != null || !client.options.playerListKey.isPressed()) {
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("inter");
        }

        if (textFont == null) {
            return;
        }

        PlayerListHudAccessor accessor = (PlayerListHudAccessor) client.inGameHud.getPlayerListHud();
        List<PlayerListEntry> entries = accessor.vexance$collectPlayerEntries();

        float scale = HudSkin.scale();
        float row = Math.max(1.0F, rowHeight * scale);
        float head = headSize * scale;
        float name = nameSize * scale;
        float pad = padding * scale;
        float gap = columnGap * scale;
        float nameOffset = nameGap * scale;
        float ping = pingWidth * scale;
        float maximumName = maxNameWidth * scale;
        Text header = accessor.vexance$header();
        Text footer = accessor.vexance$footer();
        List<String> headerLines = lines(header);
        List<String> footerLines = lines(footer);
        float titleLine = titleSize * scale;
        float titleHeight = titleLine + titleGap * scale;
        float titleWidth = 0.0F;

        for (String line : headerLines) {
            titleWidth = Math.max(titleWidth, Ui.width(textFont, line, titleLine));
        }

        for (String line : footerLines) {
            titleWidth = Math.max(titleWidth, Ui.width(textFont, line, titleLine));
        }

        float nameWidth = 0.0F;

        for (PlayerListEntry entry : entries) {
            if (entry.getProfile() == null) {
                continue;
            }

            nameWidth = Math.max(nameWidth,
                IrcNames.labelWidth(textFont, entry.getProfile().name(), name));
        }

        nameWidth = Math.min(nameWidth, maximumName);
        float baseColumnWidth = head + nameOffset + nameWidth + nameOffset + ping;
        float columnWidth = entries.isEmpty() ? Math.max(baseColumnWidth, 120.0F * scale)
            : baseColumnWidth;
        int rows = Math.min(maxRows, Math.max(1, entries.size()));
        int columns = Math.max(1, (entries.size() + rows - 1) / rows);

        float contentWidth = columns * columnWidth + (columns - 1) * gap;
        float headerHeight = (headerLines.isEmpty() ? 0.0F
            : headerLines.size() * titleHeight + titleGap * scale) + pad;
        float footerHeight = footerLines.isEmpty() ? pad
            : footerLines.size() * titleHeight + pad * 2.0F;
        float panelWidth = Math.max(contentWidth, titleWidth) + pad * 2.0F;
        float panelHeight = headerHeight + rows * row + footerHeight;
        float panelX = (RenderUtil.scaledWidth() - panelWidth) / 2.0F;
        float panelY = (RenderUtil.scaledHeight() - panelHeight) / 2.0F;

        Matrix4f matrix = RenderUtil.projection();
        int entryCount = entries.size();
        RenderUtil.submit(() -> draw(matrix, panelX, panelY, panelWidth, panelHeight, contentWidth,
            columnWidth, gap, row, head, name, pad, scale, headerLines, footerLines, titleLine,
            titleHeight, entries, entryCount, rows));
    }

    private static void draw(Matrix4f matrix, float x, float y, float width, float height,
        float contentWidth, float columnWidth, float gap, float row, float head, float nameSize,
        float pad, float scale, List<String> headerLines, List<String> footerLines,
        float titleLine, float titleHeight, List<PlayerListEntry> entries, int entryCount,
        int rows) {
        HudSkin.drawPanel(matrix, x, y, width, height, radius * scale, 1.0F);
        RenderUtil.drawRoundedRect(matrix, x - scale, y - scale, width + 2.0F * scale,
            height + 2.0F * scale, radius * scale + scale,
            Ui.withAlpha(Theme.hudBorder(), 11));

        float cursorY = y + pad;

        for (String line : headerLines) {
            float lineWidth = Ui.width(textFont, line, titleLine);
            Ui.text(matrix, textFont, line, x + (width - lineWidth) / 2.0F,
                Ui.textTop(textFont, cursorY + titleLine / 2.0F, titleLine), titleLine,
                Ui.withAlpha(Theme.hudText(), 235));
            cursorY += titleHeight;
        }

        float left = x + (width - contentWidth) / 2.0F;
        float top = cursorY + (headerLines.isEmpty() ? 0.0F : titleGap * scale);

        for (int index = 0; index < entryCount; index++) {
            PlayerListEntry entry = entries.get(index);
            int column = index / rows;
            int rowIndex = index % rows;
            float entryX = left + column * (columnWidth + gap);
            float centerY = top + rowIndex * row + row / 2.0F;
            drawEntry(matrix, entry, entryX, centerY, columnWidth, head, nameSize, scale, row);
        }

        float footerY = top + rows * row + (footerLines.isEmpty() ? 0.0F : titleGap * scale);

        for (String line : footerLines) {
            float lineWidth = Ui.width(textFont, line, titleLine);
            Ui.text(matrix, textFont, line, x + (width - lineWidth) / 2.0F,
                Ui.textTop(textFont, footerY + titleLine / 2.0F, titleLine), titleLine,
                Ui.withAlpha(Theme.hudTextDim(), 235));
            footerY += titleHeight;
        }
    }

    private static void drawEntry(Matrix4f matrix, PlayerListEntry entry, float x, float centerY,
        float columnWidth, float head, float nameSize, float scale, float row) {
        if (entry.getProfile() == null) {
            return;
        }

        float headY = centerY - head / 2.0F;
        drawHead(matrix, entry, x, headY, head, scale);
        String playerName = entry.getProfile().name();
        float textX = x + head + nameGap * scale;
        float textWidth = columnWidth - head - nameGap * scale * 2.0F - pingWidth * scale;
        RenderUtil.pushScissor(textX, centerY - row / 2.0F, Math.max(0.0F, textWidth), row);
        IrcNames.drawMinecraftLabel(matrix, textFont, Text.literal(playerName), textX,
            Ui.textTop(textFont, centerY, nameSize), nameSize,
            Ui.withAlpha(Theme.hudText(), 240), true);
        RenderUtil.popScissor();
        drawPing(matrix, entry.getLatency(), x + columnWidth - pingWidth * scale, centerY,
            pingWidth * scale, scale);
    }

    private static void drawHead(Matrix4f matrix, PlayerListEntry entry, float x, float y,
        float size, float scale) {
        GpuTextureView headView = headView(entry);

        if (headView == null) {
            RenderUtil.drawRoundedRect(matrix, x, y, size, size, 3.0F * scale,
                Ui.withAlpha(Theme.hudKeyBg(), 220));
            return;
        }

        ImagePipeline.drawRegion(headView, matrix, x, y, size, size, headU, headV,
            headU + headSizeUv, headV + headSizeUv, 3.0F * scale, 255);

        if (entry.shouldShowHat()) {
            ImagePipeline.drawRegion(headView, matrix, x, y, size, size, hatU, headV,
                hatU + headSizeUv, headV + headSizeUv, 3.0F * scale, 255);
        }
    }

    private static GpuTextureView headView(PlayerListEntry entry) {
        AbstractTexture texture = MinecraftClient.getInstance().getTextureManager()
            .getTexture(entry.getSkinTextures().body().texturePath());
        return texture == null ? null : texture.getGlTextureView();
    }

    private static void drawPing(Matrix4f matrix, int latency, float x, float centerY,
        float width, float scale) {
        int level = latency < 0 ? 0
            : latency < 80 ? 5 : latency < 150 ? 4 : latency < 250 ? 3 : latency < 400 ? 2 : 1;
        int tint = latency < 150 ? Theme.accent()
            : latency < 300 ? Ui.mix(Theme.accent(), Theme.danger(), 0.55F) : Theme.danger();
        float barWidth = width / 7.0F;
        float gap = width / 30.0F;
        float baseline = centerY + 3.5F * scale;

        for (int index = 0; index < 5; index++) {
            float barHeight = (2.0F + index * 1.4F) * scale;
            float barX = x + index * (barWidth + gap);
            RenderUtil.drawRoundedRect(matrix, barX, baseline - barHeight, barWidth, barHeight,
                barWidth / 2.0F, Ui.withAlpha(index < level ? tint : Theme.hudTextDim(),
                index < level ? 230 : 60));
        }
    }

    private static List<String> lines(Text text) {
        List<String> output = new ArrayList<>();

        if (text == null) {
            return output;
        }

        for (String line : text.getString().split("\n")) {
            if (!line.isBlank()) {
                output.add(line);
            }
        }

        return output;
    }
}
