package wtf.vexance.modules.impl.player;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class FakeDonate extends Module {
    private static final int tabSetting = 0;
    private static final int scoreboardSetting = 1;
    private static final int privilegeSetting = 2;
    private static final int glyphSetting = 3;
    private static final int statusSetting = 4;
    private static final int serverMatchSetting = 5;
    private static final int ownOnlySetting = 6;

    private static final String scoreboardLabel = "Ранг:";

    private static final String[] reallyWorldPrivileges = {
        "PLAYER", "HERO", "TITAN", "AVENGER", "OVERLORD", "MAGISTER", "IMPERATOR", "DRAGON",
        "BULL", "TIGER", "DRACULA", "BUNNY", "COBRA", "HYDRA", "RABBIT", "GOD", "GOD (2)",
        "GOD (3)", "D.HELPER", "HELPER", "ML.MODER", "MODER", "MODER+", "ST.MODER", "GL.MODER",
        "ML.ADMIN", "ADMIN", "MEDIA", "SPONSOR", "VAMPIRE", "VAMPIRE (2)", "PEGAS", "GHOST",
        "D.ST.MODER"
    };

    private static final String[] reallyWorldWords = {
        "PLAYER", "HERO", "TITAN", "AVENGER", "OVERLORD", "MAGISTER", "IMPERATOR", "DRAGON",
        "BULL", "TIGER", "DRACULA", "BUNNY", "COBRA", "HYDRA", "RABBIT", "GOD", "GOD", "GOD",
        "D.HELPER", "HELPER", "ML.MODER", "MODER", "MODER+", "ST.MODER", "GL.MODER", "ML.ADMIN",
        "ADMIN", "MEDIA", "SPONSOR", "VAMPIRE", "VAMPIRE", "PEGAS", "GHOST", "D.ST.MODER"
    };

    private static final String[] reallyWorldGlyphs = {
        "\uA500", "\uA504", "\uA508", "\uA512", "\uA516", "\uA520", "\uA524", "\uA528", "\uA532",
        "\uA536", "\uA544", "\uA556", "\uA548", "\uA540", "\uA552", "\uA541", "\uA502", "\uA538",
        "\uA560", "\uA509", "\uA513", "\uA517", "\uA521", "\uA525", "\uA529", "\uA533", "\uA537",
        "\uA501", "\uA557", "\uA545", "\uA506", "\uA549", "\uA553", "\uA522"
    };

    private static final String[] wellMineGlyphs = {
        "\u101E", "\u1039", "\u1027", "\u1032", "\u102F", "\u1031", "\u1021", "\u1029", "\u1036",
        "\u1035", "\u1023", "\u1025", "\u1038", "\u102D", "\u1034", "\u1022", "\u1037", "\u102B",
        "\u102C", "\u1026", "\u1024", "\u102A", "\u1030"
    };

    public FakeDonate() {
        super(3, "FakeDonate", "Подмена доната на ReallyWorld", 0xE301, false,
            Setting.check("Вкладка", true),
            Setting.check("Скорборд", true),
            Setting.choice("Привилегия", reallyWorldPrivileges[0], reallyWorldPrivileges),
            Setting.text("Глиф", "", ""),
            Setting.text("Статус", reallyWorldWords[0], ""),
            Setting.text("Матч сервера", "reallyworld", "reallyworld"),
            Setting.check("Только свой", false));

        settings.get(privilegeSetting).visibleWhen(() -> settings.get(tabSetting).checked
            || settings.get(scoreboardSetting).checked);
        settings.get(glyphSetting).visibleWhen(() -> settings.get(tabSetting).checked);
        settings.get(statusSetting).visibleWhen(() -> settings.get(scoreboardSetting).checked);
        settings.get(serverMatchSetting).visibleWhen(() -> settings.get(tabSetting).checked
            || settings.get(scoreboardSetting).checked);
        settings.get(ownOnlySetting).visibleWhen(() -> settings.get(tabSetting).checked);
    }

    @Override
    protected void sync() {
        settings.get(statusSetting).placeholder = defaultStatusText();
    }

    public FakeDonate active() {
        if (!enabled || !matchesServer(settings.get(serverMatchSetting).text)) {
            return null;
        }

        return this;
    }

    public Text tabName(PlayerListEntry entry, Text original) {
        if (original == null) {
            return null;
        }

        if (active() == null || !settings.get(tabSetting).checked) {
            return original;
        }

        String glyph = tabGlyph();
        if (glyph.isEmpty()) {
            return original;
        }

        if (settings.get(ownOnlySetting).checked && !isSelf(entry)) {
            return original;
        }

        String text = original.getString();
        String stripped = stripPrivilegeGlyphs(text);
        if (!stripped.equals(text)) {
            return Text.literal(glyph + stripped).setStyle(original.getStyle());
        }

        if (text.startsWith(glyph)) {
            return original;
        }

        MutableText prefixed = Text.empty();
        prefixed.setStyle(original.getStyle());
        prefixed.append(Text.literal(glyph));
        prefixed.append(original);
        return prefixed;
    }

    public Text scoreboardLine(Text original) {
        if (original == null) {
            return null;
        }

        if (active() == null || !settings.get(scoreboardSetting).checked) {
            return original;
        }

        String label = normalize(scoreboardLabel);
        if (label.isEmpty()) {
            return original;
        }

        String text = normalize(original.getString());
        String lowerCase = text.toLowerCase(Locale.ROOT);
        String needle = label.toLowerCase(Locale.ROOT);
        int index = lowerCase.indexOf(needle);
        if (index < 0 && needle.endsWith(":")) {
            needle = needle.substring(0, needle.length() - 1);
            index = lowerCase.indexOf(needle);
        }

        if (index < 0) {
            return original;
        }

        int cut = index + needle.length();
        String head = text.substring(0, cut);
        String rest = text.substring(cut).trim();
        String status = statusText();
        if (rest.equals(status)) {
            return original;
        }

        String prefix = head.endsWith(" ") ? head : head + " ";
        Style labelStyle = original.getStyle();
        MutableText line = Text.empty();
        line.setStyle(labelStyle);
        line.append(Text.literal(prefix).setStyle(labelStyle));
        line.append(Text.literal(status).setStyle(statusStyle(original, rest)));
        return line;
    }

    private String tabGlyph() {
        String customGlyph = settings.get(glyphSetting).text;
        if (customGlyph != null && !customGlyph.trim().isEmpty()) {
            return customGlyph.trim();
        }

        return glyphForPrivilege(selectedPrivilege());
    }

    private String statusText() {
        String customStatus = settings.get(statusSetting).text;
        if (customStatus != null && !customStatus.trim().isEmpty()) {
            return customStatus.trim();
        }

        return defaultStatusText();
    }

    private String defaultStatusText() {
        return wordForPrivilege(selectedPrivilege());
    }

    private String selectedPrivilege() {
        List<String> selected = settings.get(privilegeSetting).selected;
        return selected.isEmpty() ? reallyWorldPrivileges[0] : selected.get(0);
    }

    private static String glyphForPrivilege(String privilegeName) {
        int index = privilegeIndexOf(privilegeName);
        return index == -1 ? "" : reallyWorldGlyphs[index];
    }

    private static String wordForPrivilege(String privilegeName) {
        int index = privilegeIndexOf(privilegeName);
        if (index != -1) {
            return reallyWorldWords[index];
        }

        return privilegeName == null ? "" : privilegeName;
    }

    private static int privilegeIndexOf(String privilegeName) {
        if (privilegeName == null) {
            return -1;
        }

        String name = privilegeName.trim();
        for (int i = 0; i < reallyWorldPrivileges.length; i++) {
            if (reallyWorldPrivileges[i].equalsIgnoreCase(name)) {
                return i;
            }
        }

        return -1;
    }

    private static String stripPrivilegeGlyphs(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        StringBuilder clean = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            String current = String.valueOf(text.charAt(i));
            if (isPrivilegeGlyph(current)) {
                continue;
            }

            clean.append(text.charAt(i));
        }

        return clean.toString();
    }

    private static boolean isPrivilegeGlyph(String candidate) {
        for (String glyph : wellMineGlyphs) {
            if (glyph.equals(candidate)) {
                return true;
            }
        }

        for (String glyph : reallyWorldGlyphs) {
            if (glyph.equals(candidate)) {
                return true;
            }
        }

        return false;
    }

    private static Style statusStyle(Text line, String currentStatus) {
        List<Text> siblings = line.getSiblings();
        for (Text sibling : siblings) {
            if (!currentStatus.isEmpty() && sibling.getString().contains(currentStatus)) {
                return sibling.getStyle();
            }
        }

        if (!siblings.isEmpty()) {
            return siblings.get(siblings.size() - 1).getStyle();
        }

        return line.getStyle();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.replace('\u00A0', ' ');
    }

    private boolean matchesServer(String mask) {
        if (mask == null || mask.isBlank()) {
            return true;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return false;
        }

        ServerInfo server = client.getCurrentServerEntry();
        if (server == null) {
            return false;
        }

        String needle = mask.trim().toLowerCase(Locale.ROOT);
        return contains(server.address, needle) || contains(server.name, needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static boolean isSelf(PlayerListEntry entry) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || entry == null || entry.getProfile() == null) {
            return false;
        }

        String mine = client.player.getGameProfile().name();
        String other = entry.getProfile().name();
        return mine != null && mine.equalsIgnoreCase(other);
    }
}
