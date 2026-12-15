package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.impl.player.FakeDonate;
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
import wtf.vexance.ui.Modules;

public final class Scoreboard {
    private static final float margin = 8.0F;
    private static final float padding = 6.0F;
    private static final float round = 6.0F;
    private static final float rowPitch = 12.0F;
    private static final float headerHeight = 15.0F;
    private static final int maxRows = 15;
    private static final int maxWidth = 200;

    private static final int[] legacyColors = {
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private static MsdfFont textFont;
    private static float appear;
    private static long lastNanos;

    private static float x;
    private static float y;
    private static float targetX;
    private static float targetY;
    private static boolean placed;

    private Scoreboard() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            appear = 0.0F;
            lastNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        List<Row> rows = collect(client);
        boolean visible = HudConfig.hudEnabled && HudConfig.scoreboardEnabled
            && client.world != null && client.player != null && !rows.isEmpty();

        appear = Motion.damp(appear, visible ? 1.0F : 0.0F, 9.0F, delta);

        if (appear < 0.02F) {
            appear = 0.0F;
            return;
        }
        if (rows.isEmpty()) {
            return;
        }

        if (textFont == null) {
            textFont = Msdf.font("unbounded");
        }
        if (textFont == null) {
            return;
        }

        float scale = HudSkin.scale();
        float ease = smooth(appear);
        float rowSize = 8.5F * scale;
        float paddingPx = padding * scale;

        float headerWidth = widthOf(rows.get(0).name, rowSize);
        float rowsWidth = 0.0F;

        for (int i = 1; i < rows.size(); i++) {
            Row row = rows.get(i);
            float rowWidth = row.nameWidth
                + (row.score.isEmpty() ? 0.0F : Ui.width(textFont, row.score, rowSize) + 10.0F);
            rowsWidth = Math.max(rowsWidth, rowWidth);
        }

        float width = paddingPx * 2.0F + Math.max(headerWidth,
            Math.min(rowsWidth, maxWidth * scale));
        float height = paddingPx * 2.0F + headerHeight * scale + (rows.size() - 1) * rowPitch * scale;
        boolean system = HudSkin.system();
        float head = HudSkin.head(scale);
        float contentHeight = system
            ? paddingPx * 2.0F + (rows.size() - 1) * rowPitch * scale : height;
        height = head + contentHeight;
        if (system) {
            width = paddingPx * 2.0F + Math.min(rowsWidth, Math.max(maxWidth * scale,
                Ui.width(textFont, segText(rows.get(0).name), rowSize)));
        }
        width = HudSkin.widen(width, segText(rows.get(0).name), (char) 0, scale);

        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();
        HudLayout.installIfAbsent("scoreboard", Slot.screen(Corner.centerRight,
            margin * scale, 0.0F));
        float[] slotPos = HudLayout.resolve("scoreboard", width, height, screenWidth, screenHeight);
        targetX = MathHelper.clamp(slotPos[0], 0.0F, Math.max(0.0F, screenWidth - width));
        targetY = MathHelper.clamp(slotPos[1], 0.0F, Math.max(0.0F, screenHeight - height));

        if (!placed || HudDrag.active("scoreboard")) {
            x = targetX;
            y = targetY;
            placed = true;
        } else {
            x = fast(x, targetX, 20.0F, delta);
            y = fast(y, targetY, 20.0F, delta);
        }
        x = MathHelper.clamp(x, 0.0F, Math.max(0.0F, screenWidth - width));
        y = MathHelper.clamp(y, 0.0F, Math.max(0.0F, screenHeight - height));

        float panelY = y + head - (1.0F - ease) * 8.0F * scale;
        viewBounds(x, panelY - head, width, height);
        Matrix4f matrix = RenderUtil.projection();
        float panelX = x;
        float drawW = width;
        float drawH = contentHeight;
        RenderUtil.submit(() -> draw(matrix, rows, panelX, panelY, drawW, drawH,
            rowSize, ease));
    }

    private static void draw(Matrix4f matrix, List<Row> rows, float x, float y, float width,
        float height, float rowSize, float ease) {
        float scale = HudSkin.scale();
        float radius = HudSkin.radius(round) * scale;
        float paddingPx = padding * scale;
        int alpha = Math.round(255.0F * ease);
        boolean system = HudSkin.system();
        float head = HudSkin.head(scale);
        float dataOffset = system ? 0.0F : headerHeight * scale;

        if (head > 0.0F) {
            HudSkin.drawHeader(matrix, x, width, y - head, scale, ease,
                segText(rows.get(0).name), (char) 0);
        }

        if (HudConfig.blurEnabled) {
            RenderUtil.drawBlur(matrix, x, y, width, height, radius, HudConfig.blurStrength);
        }
        RenderUtil.drawRoundedRect(matrix, x - scale, y - scale, width + 2.0F * scale,
            height + 2.0F * scale, radius + scale,
            Ui.withAlpha(Theme.hudBorder(), Math.round(11.0F * ease)));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * ease)));

        if (!system) {
            drawRow(matrix, rows.get(0).name, x + paddingPx, y + paddingPx
                + headerHeight * scale * 0.5F - rowSize * 0.42F, rowSize, Ui.withAlpha(
                Theme.hudText(), alpha));

            float line = y + paddingPx + headerHeight * scale;
            RenderUtil.drawRoundedRect(matrix, x + paddingPx, line, width - paddingPx * 2.0F,
                1.0F, 0.5F, Ui.withAlpha(Theme.hudBorder(), Math.round(90.0F * ease)));
        }

        for (int i = 1; i < rows.size(); i++) {
            Row row = rows.get(i);
            float centerY = y + paddingPx + dataOffset + 3.0F * scale
                + (i - 1) * rowPitch * scale + rowPitch * scale / 2.0F;
            float textY = centerY - rowSize * 0.42F;
            drawRow(matrix, row.name, x + paddingPx, textY, rowSize, Ui.withAlpha(
                Theme.hudText(), alpha));

            if (!row.score.isEmpty()) {
                float scoreWidth = Ui.width(textFont, row.score, rowSize);
                Ui.text(matrix, textFont, row.score, x + width - paddingPx - scoreWidth, textY,
                    rowSize, Ui.withAlpha(Theme.hudTextDim(), alpha));
            }
        }
    }

    private static String segText(List<Seg> segments) {
        StringBuilder text = new StringBuilder();

        for (Seg segment : segments) {
            text.append(segment.text);
        }

        return text.toString();
    }

    private static void drawRow(Matrix4f matrix, List<Seg> segments, float x, float y,
        float size, int baseColor) {        float cursor = x;
        for (Seg segment : segments) {
            if (segment.text.isEmpty()) {
                continue;
            }
            int color = segment.color >= 0 ? segment.color : baseColor;
            Ui.text(matrix, textFont, segment.text, cursor, y, size, color & 0x00FFFFFF
                | (baseColor & 0xFF000000));
            cursor += Ui.width(textFont, segment.text, size);
        }
    }

    private static List<Row> collect(MinecraftClient client) {
        List<Row> rows = new ArrayList<>();
        if (client.world == null || client.player == null) {
            return rows;
        }
        net.minecraft.scoreboard.Scoreboard scoreboard = client.world.getScoreboard();
        ScoreboardObjective objective = scoreboard
            .getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (objective == null) {
            return rows;
        }
        boolean showScore = objective.getRenderType() == ScoreboardCriterion.RenderType.INTEGER;

        rows.add(new Row(flatten(objective.getDisplayName()), 0.0F, ""));

        List<ScoreboardEntry> entries = new ArrayList<>(scoreboard.getScoreboardEntries(
            objective));
        entries.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed());

        int added = 0;
        for (ScoreboardEntry entry : entries) {
            if (added >= maxRows) {
                break;
            }
            if (entry.hidden()) {
                continue;
            }
            Team team = scoreboard.getScoreHolderTeam(entry.owner());
            Text name = team != null ? Team.decorateName(team, entry.name()) : entry.name();
            if (Modules.fakeDonate instanceof FakeDonate fakeDonate) {
                name = fakeDonate.scoreboardLine(name);
            }

            List<Seg> segments = flatten(name);
            float nameWidth = widthOf(segments, 8.5F);
            rows.add(new Row(segments, nameWidth, showScore
                ? String.valueOf(entry.value()) : ""));
            added++;
        }
        return rows;
    }

    private static List<Seg> flatten(Text text) {
        List<Seg> segments = new ArrayList<>();
        text.visit((section, content) -> {
            if (content == null || content.isEmpty()) {
                return Optional.empty();
            }
            int color = section.getColor() != null ? section.getColor().getRgb() : -1;
            segments.addAll(legacy(content, color));
            return Optional.empty();
        }, Style.EMPTY);

        if (segments.size() > 1) {
            for (int i = segments.size() - 1; i > 0; i--) {
                Seg previous = segments.get(i - 1);
                Seg current = segments.get(i);
                if (previous.color == current.color) {
                    segments.set(i - 1, new Seg(previous.text + current.text, previous.color));
                    segments.remove(i);
                }
            }
        }
        return segments;
    }

    private static List<Seg> legacy(String value, int color) {
        List<Seg> segments = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {
            char symbol = value.charAt(i);
            if (symbol == '§' && i + 1 < value.length()) {
                char code = Character.toLowerCase(value.charAt(i + 1));
                int index = "0123456789abcdef".indexOf(code);
                if (index >= 0 || code == 'r') {
                    if (!buffer.isEmpty()) {
                        segments.add(new Seg(buffer.toString(), color));
                        buffer.setLength(0);
                    }
                    color = index >= 0 ? legacyColors[index] : -1;
                    i++;
                    continue;
                }
            }
            buffer.append(symbol);
        }

        if (!buffer.isEmpty()) {
            segments.add(new Seg(buffer.toString(), color));
        }
        return segments;
    }

    private static float widthOf(List<Seg> segments, float size) {
        float width = 0.0F;
        for (Seg segment : segments) {
            width += Ui.width(textFont, segment.text, size);
        }
        return width;
    }

    private record Seg(String text, int color) { }

    private record Row(List<Seg> name, float nameWidth, String score) { }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float fast(float current, float target, float speed, float delta) {
        return Motion.damp(current, target, speed, delta);
    }

    private static void viewBounds(float x, float y, float width, float height) {
        HudLayout.report("scoreboard", x, y, width, height);
    }
}
