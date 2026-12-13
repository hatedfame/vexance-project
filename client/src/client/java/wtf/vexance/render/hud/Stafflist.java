package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.world.GameMode;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudLayout.Slot;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class Stafflist {
    private static final float panelRadius = 14.0F;
    private static final float panelPadding = 8.0F;
    private static final float headerPaddingTop = 4.0F;
    private static final float headerPaddingBottom = 8.0F;
    private static final float headerGap = 6.0F;
    private static final float headerBorder = 1.0F;
    private static final float headerIconSize = 15.0F;
    private static final float headerIconGap = 8.0F;
    private static final float titleSize = 13.0F;
    private static final float rowHeight = 19.0F;
    private static final float rowSidePadding = 6.0F;
    private static final float rowFont = 13.0F;
    private static final float roleMinWidth = 46.0F;
    private static final float roleGap = 10.0F;
    private static final float vanishIconSize = 14.0F;
    private static final float vanishOpacity = 0.6F;
    private static final float effectGap = 10.0F;
    private static final char headerIcon = (char) 0xE595;
    private static final char vanishIcon = (char) 0xE26A;

    private static final Role ownerRole = new Role("owner", 0xFFFFC46B, 0);
    private static final Role adminRole = new Role("admin", 0xFFFF5A5F, 1);
    private static final Role developerRole = new Role("dev", 0xFF9BE89B, 2);
    private static final Role moderatorRole = new Role("moder", 0xFF8FD8FF, 3);
    private static final Role helperRole = new Role("helper", 0xFFC9A7FF, 4);
    private static final Role staffRole = new Role("staff", 0xFFD7D7E2, 5);

    private static final List<RoleRule> roleRules = List.of(
        new RoleRule(ownerRole, new String[]{"owner", "владел", "основател", "creator"}),
        new RoleRule(adminRole, new String[]{"admin", "админ", "administrator"}),
        new RoleRule(developerRole, new String[]{"dev", "разраб", "developer"}),
        new RoleRule(moderatorRole, new String[]{"moder", "модер", "mod", "модератор"}),
        new RoleRule(helperRole, new String[]{"helper", "хелпер", "помощник", "support"}),
        new RoleRule(staffRole, new String[]{"staff", "стафф", "team", "тим", "curator", "куратор"}));

    private static final String[] seniorTokens = {
        "ст", "старш", "главн", "гл", "senior", "sr", "head", "chief", "lead"};
    private static final String[] juniorTokens = {
        "мл", "младш", "junior", "jr", "trial", "испытат"};

    private static List<Entry> entries = List.of();

    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private static float appear;
    private static long lastNanos;
    private static float frameDelta = 0.016F;

    private static float animCenterX;
    private static float animY;
    private static boolean animInit;

    private Stafflist() {
    }

    private record Entry(String role, int color, String nick, boolean vanish, int rank) {
    }

    private record Role(String label, int color, int rank) {
    }

    private record RoleRule(Role role, String[] keywords) {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            appear = 0.0F;
            animInit = false;
            lastNanos = 0L;
            return;
        }

        if (textFont == null || iconFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
        }

        if (textFont == null || iconFont == null
            || !textFont.isLoaded() || !iconFont.isLoaded()) {
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        frameDelta = delta;

        refreshEntries(client);
        boolean chat = client.currentScreen instanceof ChatScreen;

        if (chat && entries.isEmpty()) {
            entries = demoEntries();
        }

        boolean visible = HudConfig.stafflistEnabled && HudConfig.hudEnabled
            && (!entries.isEmpty() || chat);
        appear = Motion.damp(appear, visible ? 1.0F : 0.0F, 9.0F, delta);

        if (appear < 0.02F) {
            appear = 0.0F;
            animInit = false;
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));
    }

    private static void refreshEntries(MinecraftClient client) {
        if (client.getNetworkHandler() == null) {
            entries = List.of();
            return;
        }

        List<Entry> found = new ArrayList<>();

        for (PlayerListEntry player : client.getNetworkHandler().getPlayerList()) {
            String label = tabLabel(player);
            Role role = resolveRole(label);

            if (role == null) {
                continue;
            }

            boolean vanish = player.getGameMode() == GameMode.SPECTATOR
                || label.contains("vanish") || label.contains("ваниш");
            found.add(new Entry(role.label(), role.color(), player.getProfile().name(),
                vanish, role.rank()));
        }

        found.sort(Comparator.comparingInt(Entry::rank)
            .thenComparing(Entry::nick, String.CASE_INSENSITIVE_ORDER));
        entries = found;
    }

    private static List<Entry> demoEntries() {
        return List.of(
            new Entry(adminRole.label(), adminRole.color(), "StarikZako", false, adminRole.rank()),
            new Entry(moderatorRole.label(), moderatorRole.color(), "MrDomer", true,
                moderatorRole.rank()),
            new Entry(helperRole.label(), helperRole.color(), "FanzyST", false,
                helperRole.rank()));
    }

    private static String tabLabel(PlayerListEntry player) {        String prefix = "";

        Team team = player.getScoreboardTeam();
        if (team != null && team.getPrefix() != null) {
            prefix = team.getPrefix().getString();
        }

        Text display = player.getDisplayName();
        String decorated = display != null ? display.getString() : "";
        String nick = player.getProfile().name();
        int nickIndex = decorated.indexOf(nick);

        if (nickIndex >= 0) {
            decorated = decorated.substring(0, nickIndex)
                + decorated.substring(nickIndex + nick.length());
        }

        return (prefix + " " + decorated).toLowerCase(Locale.ROOT);
    }

    private static Role resolveRole(String label) {
        String normalized = normalizeLabel(label);
        String modifier = "";

        for (String token : normalized.split(" ")) {
            if (token.isEmpty()) {
                continue;
            }

            if (matchesAny(token, seniorTokens)) {
                modifier = "ст.";
                continue;
            }

            if (matchesAny(token, juniorTokens)) {
                if (modifier.isEmpty()) {
                    modifier = "мл.";
                }
                continue;
            }

            Role role = roleFor(token);

            if (role != null) {
                return new Role(modifier + role.label(), role.color(), role.rank());
            }
        }

        return null;
    }

    private static Role roleFor(String token) {
        for (RoleRule rule : roleRules) {
            for (String keyword : rule.keywords()) {
                if (token.startsWith(keyword)) {
                    return rule.role();
                }
            }
        }

        return null;
    }

    private static boolean matchesAny(String token, String[] prefixes) {
        for (String prefix : prefixes) {
            if (token.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }

    private static String normalizeLabel(String label) {
        if (label == null) {
            return "";
        }

        StringBuilder normalized = new StringBuilder(label.length());

        for (int i = 0; i < label.length(); i++) {
            char current = label.charAt(i);

            if (Character.isLetterOrDigit(current)) {
                normalized.append(Character.toLowerCase(smallCaps(current)));
            } else {
                normalized.append(' ');
            }
        }

        return normalized.toString().trim().replaceAll(" +", " ");
    }

    private static char smallCaps(char value) {
        return switch (value) {
            case '\u1D00' -> 'a';
            case '\u0299' -> 'b';
            case '\u1D04' -> 'c';
            case '\u1D05' -> 'd';
            case '\u1D07' -> 'e';
            case '\uA730' -> 'f';
            case '\u0262' -> 'g';
            case '\u029C' -> 'h';
            case '\u026A' -> 'i';
            case '\u1D0A' -> 'j';
            case '\u1D0B' -> 'k';
            case '\u029F' -> 'l';
            case '\u1D0D' -> 'm';
            case '\u0274' -> 'n';
            case '\u1D0F' -> 'o';
            case '\u1D18' -> 'p';
            case '\u01EB' -> 'q';
            case '\u0280' -> 'r';
            case '\uA731' -> 's';
            case '\u1D1B' -> 't';
            case '\u1D1C' -> 'u';
            case '\u1D20' -> 'v';
            case '\u1D21' -> 'w';
            case '\u028F' -> 'y';
            case '\u1D22' -> 'z';
            default -> value;
        };
    }

    private static void draw(Matrix4f matrix) {
        float scale = HudSkin.scale();
        float ease = smooth(appear);
        float pad = panelPadding * scale;
        float headerHeight = (headerPaddingTop + titleSize + headerPaddingBottom) * scale;
        float rowsTop = pad + headerHeight + (headerGap + headerBorder) * scale;
        float rowPixels = rowHeight * scale;
        float roleGapPixels = roleGap * scale;
        float vanishPixels = vanishIconSize * scale;
        float rowFontPixels = rowFont * scale;
        float titlePixels = titleSize * scale;
        float roleWidth = roleMinWidth * scale;

        for (Entry entry : entries) {
            roleWidth = Math.max(roleWidth, Ui.width(textFont, entry.role(), rowFontPixels));
        }

        float rowsWidth = 0.0F;

        for (Entry entry : entries) {
            rowsWidth = Math.max(rowsWidth, rowWidth(entry, roleWidth, roleGapPixels,
                vanishPixels, rowFontPixels, scale));
        }

        float headerWidth = rowSidePadding * scale + headerIconSize * scale
            + headerIconGap * scale + Ui.width(textFont, "Стаффлист", titlePixels)
            + rowSidePadding * scale;
        float width = pad * 2.0F + Math.max(rowsWidth, headerWidth);
        int rowCount = Math.max(1, entries.size());
        float panelHeight = rowsTop + rowCount * rowPixels + pad;
        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();

        HudLayout.installIfAbsent("stafflist", Slot.below("effects", effectGap * scale));

        float[] slotPos = resolveSlot(width, panelHeight, screenWidth, screenHeight, scale);
        float half = width / 2.0F;
        float targetCenterX = clamp(slotPos[0] + half, half,
            Math.max(half, screenWidth - half));
        float targetY = clamp(slotPos[1], 0.0F,
            Math.max(0.0F, screenHeight - panelHeight));
        targetY += (1.0F - ease) * 10.0F * scale;

        if (!animInit || HudDrag.active("stafflist")) {
            animCenterX = targetCenterX;
            animY = targetY;
            animInit = true;
        } else {
            animCenterX = Motion.damp(animCenterX, targetCenterX, 16.0F, frameDelta);
            animY = Motion.damp(animY, targetY, 16.0F, frameDelta);
        }

        float x = animCenterX - half;
        float y = animY;
        HudLayout.report("stafflist", x, y, width, panelHeight);

        HudSkin.drawPanel(matrix, x, y, width, panelHeight, panelRadius * scale, ease);
        drawHeader(matrix, x, y, width, pad, scale, ease);

        float rowTop = y + rowsTop;
        float contentX = x + pad;

        for (Entry entry : entries) {
            drawRow(matrix, entry, contentX, rowTop, roleWidth, roleGapPixels,
                vanishPixels, rowFontPixels, ease, scale);
            rowTop += rowPixels;
        }
    }

    private static float[] resolveSlot(float width, float height, float screenWidth,
        float screenHeight, float scale) {
        return HudLayout.resolve("stafflist", width, height, screenWidth, screenHeight);
    }

    private static float rowWidth(Entry entry, float roleWidth, float roleGapPixels,
        float vanishPixels, float rowFontPixels, float scale) {
        float width = rowSidePadding * 2.0F * scale + roleWidth + roleGapPixels
            + Ui.width(textFont, entry.nick(), rowFontPixels);

        if (entry.vanish()) {
            width += roleGapPixels + vanishPixels;
        }

        return width;
    }

    private static void drawHeader(Matrix4f matrix, float x, float y, float width,
        float pad, float scale, float alpha) {
        float icon = headerIconSize * scale;
        float centerY = y + pad + (headerPaddingTop + titleSize / 2.0F) * scale;

        Ui.glyph(matrix, iconFont, String.valueOf(headerIcon), x + pad + icon / 2.0F,
            centerY, icon, Ui.withAlpha(Theme.hudText(), Math.round(191.0F * alpha)));
        Ui.text(matrix, textFont, "Стаффлист", x + pad + icon + headerIconGap * scale,
            Ui.textTop(textFont, centerY, titleSize * scale), titleSize * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(255.0F * alpha)));

        float borderY = y + pad + (headerPaddingTop + titleSize + headerPaddingBottom) * scale;
        RenderUtil.drawRoundedRect(matrix, x + pad, borderY, width - pad * 2.0F,
            headerBorder * scale, 0.0F,
            Ui.withAlpha(Theme.hudText(), Math.round(36.0F * alpha)));
    }

    private static void drawRow(Matrix4f matrix, Entry entry, float x, float rowTop,
        float roleWidth, float roleGapPixels, float vanishPixels, float rowFontPixels,
        float alpha, float scale) {
        float centerY = rowTop + rowHeight * scale / 2.0F;
        float textTop = Ui.textTop(textFont, centerY, rowFontPixels);
        float cursor = x + rowSidePadding * scale;

        Ui.text(matrix, textFont, entry.role(), cursor, textTop, rowFontPixels,
            Ui.withAlpha(entry.color(), Math.round(255.0F * alpha)));
        cursor += roleWidth + roleGapPixels;
        Ui.text(matrix, textFont, entry.nick(), cursor, textTop, rowFontPixels,
            Ui.withAlpha(Theme.hudText(), Math.round(242.0F * alpha)));

        if (!entry.vanish()) {
            return;
        }

        cursor += Ui.width(textFont, entry.nick(), rowFontPixels) + roleGapPixels;
        Ui.glyph(matrix, iconFont, String.valueOf(vanishIcon), cursor + vanishPixels / 2.0F,
            centerY, vanishPixels,
            Ui.withAlpha(Theme.hudText(), Math.round(255.0F * vanishOpacity * alpha)));
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
