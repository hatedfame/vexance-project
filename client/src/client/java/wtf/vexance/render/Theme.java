package wtf.vexance.render;

import java.util.Arrays;
import wtf.vexance.config.HudConfig;

public final class Theme {
    public static int themeCount = 9;
    private static final int builtinCount = 9;
    public static String[] themeNames =
        {"Базовая", "Фиолетовая", "Океан", "Кровь", "Мята", "Янтарь",
            "Лето", "Зима", "Неон"};
    public static final int slotCount = 52;
    public static final int[] draftPalette = new int[slotCount];
    public static boolean draftActive;

    public static final int accent = 0;
    public static final int dim = 1;
    public static final int panel = 2;
    public static final int topbar = 3;
    public static final int panelBorder = 4;
    public static final int topbarBorder = 5;
    public static final int card = 6;
    public static final int cardDisabled = 7;
    public static final int cardHover = 8;
    public static final int cardBorder = 9;
    public static final int cardBorderHover = 10;
    public static final int text = 11;
    public static final int textMuted = 12;
    public static final int navIdle = 13;
    public static final int navHoverBg = 14;
    public static final int navHoverText = 15;
    public static final int navActiveBg = 16;
    public static final int searchBg = 17;
    public static final int searchBorder = 18;
    public static final int searchPlaceholder = 19;
    public static final int searchText = 20;
    public static final int searchIcon = 21;
    public static final int boxBg = 22;
    public static final int boxBorder = 23;
    public static final int boxPlaceholder = 24;
    public static final int boxText = 25;
    public static final int segmentIdle = 26;
    public static final int segmentHover = 27;
    public static final int segmentIdleBg = 28;
    public static final int segmentHoverBg = 29;
    public static final int value = 30;
    public static final int track = 31;
    public static final int toggle = 32;
    public static final int knob = 33;
    public static final int bind = 34;
    public static final int bindKey = 35;
    public static final int bindBg = 36;
    public static final int bindBorder = 37;
    public static final int hex = 38;
    public static final int scrollbar = 39;
    public static final int avatarBg = 40;
    public static final int iconDisabled = 41;
    public static final int dotRing = 42;
    public static final int dotRingBack = 43;
    public static final int hudSurface = 44;
    public static final int hudTop = 45;
    public static final int hudBottom = 46;
    public static final int hudText = 47;
    public static final int hudTextDim = 48;
    public static final int hudKeyBg = 49;
    public static final int hudBorder = 50;
    public static final int danger = 51;

    private static int[][] palettes = {

        {0x7DFFAB, 0x0C0C0D, 0x101012, 0x141416, 0x28282C, 0x232326,
            0x17171A, 0x131316, 0x1E1E22, 0x232327, 0x2E2E33,
            0xF2F3F5, 0x93969C,
            0x9EA1A6, 0x1F1F23, 0xF2F3F5, 0x242428,
            0x0D0D0F, 0x242428, 0x8A8D93, 0xF2F3F5, 0x93969C,
            0x0D0D0F, 0x242428, 0x8A8D93, 0xF2F3F5,
            0xB5B8C5, 0xFFFFFF, 0x1D1D21, 0x242428,
            0xDDDFE8, 0x2A2A2E, 0x2A2A2E, 0xC5C7D2,
            0xB6B9C5, 0xE3E5ED, 0x16161A, 0x242428,
            0xD2D4DE, 0x333338, 0x1D1D21, 0x9095A5,
            0xE7E8F3, 0x1F1F23,
            0x101012, 0x141416, 0x0A0A0B, 0xD8F6E5, 0x8EB0A0, 0x24422F, 0x366D49, 0xFF5A5F},

        {0x9D7BFF, 0x0D0E15, 0x111420, 0x151827, 0x2B2F3C, 0x262A36,
            0x1F222C, 0x191C25, 0x262A37, 0x2B303C, 0x3A3F4E,
            0xF5F6FB, 0xA5AAB9,
            0x99A0B4, 0x242835, 0xE9E6FF, 0x2D3243,
            0x141720, 0x2D3140, 0x83889B, 0xF2F3F9, 0x99A0B0,
            0x141720, 0x2D3140, 0x83889B, 0xF2F3F9,
            0xB5B8C5, 0xFFFFFF, 0x21242F, 0x2D3140,
            0xDDDFE8, 0x363B4A, 0x363B4A, 0xC5C7D2,
            0xB6B9C5, 0xE3E5ED, 0x191D26, 0x2F3442,
            0xD2D4DE, 0x454B5B, 0x21252F, 0x9095A5,
            0xE7E8F3, 0x232733,
            0x111420, 0x151827, 0x0A0C13, 0xE2DBFC, 0xA39ECA, 0x2C2442, 0x44366D, 0xFF5A5F},

        {0x5AC8FF, 0x0A0D14, 0x101420, 0x141827, 0x212A42, 0x1C2338,
            0x161B29, 0x12161F, 0x1B2134, 0x1F2742, 0x2A3560,
            0xF2F7FC, 0x9FB2C8,
            0x8CA2BE, 0x1A2236, 0xE2F1FF, 0x223156,
            0x0D1119, 0x212A42, 0x7689A6, 0xEFF4FA, 0x8EA3C0,
            0x0D1119, 0x212A42, 0x7689A6, 0xEFF4FA,
            0xAEBEDC, 0xFFFFFF, 0x181E2C, 0x212945,
            0xD3DCE8, 0x273048, 0x273048, 0xBCC9D9,
            0xAEB4C4, 0xDCE3EE, 0x12161F, 0x222B44,
            0xC8D2DE, 0x33405F, 0x18202F, 0x8090AA,
            0xD2E2F2, 0x181E2C,
            0x101420, 0x141827, 0x0A0C13, 0xD1EDFD, 0x8EB8D6, 0x243842, 0x365B6D, 0xFF5A5F},

        {0xFF4D6A, 0x0F0A0B, 0x170F11, 0x1C1215, 0x2B1B20, 0x241619,
            0x191014, 0x140D0F, 0x20161B, 0x281A1F, 0x3A2430,
            0xFAF2F4, 0xC9A7B0,
            0xB18A94, 0x23151A, 0xFFE5EC, 0x2E1B24,
            0x120C0E, 0x291C21, 0x9A7E88, 0xF7EFF2, 0xAD8994,
            0x120C0E, 0x291C21, 0x9A7E88, 0xF7EFF2,
            0xC5AFB6, 0xFFFFFF, 0x1E1418, 0x2B1B26,
            0xE6D3D9, 0x34202A, 0x34202A, 0xD3BEC6,
            0xBEA6AE, 0xEBD9DE, 0x140D10, 0x2A1C22,
            0xDDC8CF, 0x45242F, 0x211618, 0xA0828C,
            0xF2DCE2, 0x1E1418,
            0x170F11, 0x1C1215, 0x0E090A, 0xFBCED6, 0xD6909E, 0x422429, 0x6D363F, 0xFF5A5F},

        {0x54E2A6, 0x090D0B, 0x0F1512, 0x131A16, 0x1E2A24, 0x192420,
            0x101714, 0x0D120F, 0x161D19, 0x1C2721, 0x25382F,
            0xF0FAF5, 0xA3BAAE,
            0x8DA897, 0x15211B, 0xE0FFF0, 0x1B3128,
            0x0C110E, 0x1F2B25, 0x7E9A8C, 0xEFF7F2, 0x8CA697,
            0x0C110E, 0x1F2B25, 0x7E9A8C, 0xEFF7F2,
            0xAFBEB4, 0xFFFFFF, 0x161F19, 0x1F2C25,
            0xD2E2D8, 0x24332B, 0x24332B, 0xBCCFC3,
            0xA8B8AD, 0xD8E6DE, 0x0E120F, 0x1E2923,
            0xC8D6CE, 0x2C4034, 0x16201A, 0x829B8B,
            0xD2EDE1, 0x161F19,
            0x0F1512, 0x131A16, 0x090D0B, 0xCEF5E4, 0x8FC4AC, 0x244235, 0x366D56, 0xFF5A5F},

        {0xFFB35C, 0x0E0B07, 0x16110A, 0x1B150D, 0x2B2113, 0x241B10,
            0x18120B, 0x130E08, 0x201810, 0x281F13, 0x3C2D1B,
            0xFAF5EE, 0xCBB59A,
            0xB39878, 0x231A10, 0xFFF0DE, 0x2E2214,
            0x120D08, 0x2A2013, 0x9A8772, 0xF6F1E9, 0xAC9478,
            0x120D08, 0x2A2013, 0x9A8772, 0xF6F1E9,
            0xC5B4A0, 0xFFFFFF, 0x1E1710, 0x2B2013,
            0xE8DCD0, 0x342817, 0x342817, 0xD6C6B4,
            0xBFAD99, 0xECDFD1, 0x140F0A, 0x292013,
            0xDECFBD, 0x44331C, 0x1F1810, 0x9E8B73,
            0xF0E4D4, 0x1E1710,
            0x16110A, 0x1B150D, 0x0D0A06, 0xFBE6CE, 0xD8B48A, 0x423424, 0x6D5336, 0xFF5A5F},

        
        {0x6EE3CB, 0x0A0E0D, 0x111716, 0x151C1B, 0x212E2B, 0x1C2725,
            0x121918, 0x0E1413, 0x18201E, 0x1F2B28,
            0x293D39, 0xF4FBFA, 0xB7C9C5,
            0x9FB5B0, 0x172421, 0xF0FFFC, 0x1E3531,
            0x0D1312, 0x222F2C, 0x8EA6A1, 0xF5FAF9, 0x9EB3AF,
            0x0D1312, 0x222F2C, 0x8EA6A1, 0xF5FAF9,
            0xC3CECC, 0xF7F7F7, 0x182220, 0x22302D,
            0xEDF3F2, 0x283835, 0x283835, 0xD3DFDD,
            0xBCC8C5, 0xF3F7F7, 0x101413, 0x212D2A,
            0xE0E7E6, 0x314642, 0x182321, 0x92A7A3,
            0xF2FAF8, 0x182220,
            0x111716, 0x151C1B, 0x0A0E0D, 0xD7F6F0, 0xA5D0C6, 0x24423C, 0x366D62, 0xFF5A5F},

        
        {0x52B7FF, 0x0A1116, 0x101B23, 0x14212A, 0x203748, 0x1B2F3D,
            0x16232D, 0x121B22, 0x1A2C39, 0x1E3648,
            0x284E69, 0xF2F8FD, 0xA8C0D1,
            0x93B2C7, 0x192D3B, 0xF0F9FF, 0x20445E,
            0x0D151B, 0x203748, 0x7B99AF, 0xF3F8FC, 0x95B4C9,
            0x0D151B, 0x203748, 0x7B99AF, 0xF3F8FC,
            0xB9D3E5, 0xF7F7F7, 0x182630, 0x20394B,
            0xE0EAF1, 0x263E4E, 0x263E4E, 0xC7D7E2,
            0xB7C4CD, 0xEBF1F6, 0x121B22, 0x21394A,
            0xD4DFE7, 0x325167, 0x172833, 0x86A0B3,
            0xE2EFF9, 0x182630,
            0x101B23, 0x14212A, 0x0A1015, 0xCFEAFD, 0x92BEDC, 0x243642, 0x36566D, 0xFF5A5F},

        
        {0xFF52D4, 0x160D14, 0x22111E, 0x291624, 0x3F2D3B, 0x392735,
            0x2F202B, 0x271A24, 0x3A2736, 0x3F2D3B,
            0x523C4D, 0xFBF4F9, 0xC1AEBC,
            0xBCA2B5, 0x382533, 0xFFF0FB, 0x472F41,
            0x22151F, 0x442F3E, 0xA28A9C, 0xFAF4F9, 0xB8A2B2,
            0x22151F, 0x442F3E, 0xA28A9C, 0xFAF4F9,
            0xCEBFCA, 0xF7F7F7, 0x32222E, 0x442F3E,
            0xF1EAF0, 0x4E3849, 0x4E3849, 0xDBD0D8,
            0xCEC0CA, 0xF6F1F5, 0x281A25, 0x463141,
            0xE7DEE5, 0x60485A, 0x32222E, 0xAC98A7,
            0xFAF5F9, 0x362432,
            0x22111E, 0x291624, 0x140A12, 0xFCD0F1, 0xD097C2, 0x42243B, 0x6D3660, 0xFF5A5F},
    };

    private static final float[] channels = new float[slotCount * 3];
    private static long lastNanos;
    private static boolean started;

    private Theme() {
    }

    public static int index() {
        return Math.max(0, Math.min(themeCount - 1, HudConfig.uiTheme));
    }

    public static void select(int value) {
        HudConfig.uiTheme = Math.max(0, Math.min(themeCount - 1, value));
        draftActive = false;
    }

    public static int findTheme(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }

        for (int i = 0; i < themeCount; i++) {
            if (themeNames[i].equalsIgnoreCase(name.trim())) {
                return i;
            }
        }

        return -1;
    }

    public static int registerTheme(String name, int[] palette) {
        int existing = findTheme(name);

        if (existing >= 0) {
            updateTheme(existing, palette);
            return existing;
        }

        int index = themeCount;
        grow(index + 1);
        themeCount++;
        themeNames[index] = name.trim();
        updateTheme(index, palette);
        return index;
    }

    public static boolean removable(int index) {
        return index >= builtinCount && index < themeCount;
    }

    public static void remove(int index) {
        if (!removable(index)) {
            return;
        }

        if (HudConfig.uiTheme > index) {
            HudConfig.uiTheme--;
        } else if (HudConfig.uiTheme >= themeCount - 1) {
            HudConfig.uiTheme = Math.max(0, themeCount - 2);
        }

        for (int i = index; i < themeCount - 1; i++) {
            palettes[i] = palettes[i + 1];
            themeNames[i] = themeNames[i + 1];
        }

        themeNames[themeCount - 1] = null;
        palettes[themeCount - 1] = new int[slotCount];
        themeCount--;
        draftActive = false;
    }

    public static void updateTheme(int index, int[] palette) {
        if (index < 0 || index >= themeCount || palette == null) {
            return;
        }

        int[] target = palettes[index];
        int length = Math.min(slotCount, palette.length);

        for (int slot = 0; slot < length; slot++) {
            target[slot] = palette[slot] & 0xFFFFFF;
        }
    }

    private static void grow(int required) {
        if (required <= palettes.length) {
            return;
        }

        int capacity = Math.max(required, palettes.length * 2);
        palettes = Arrays.copyOf(palettes, capacity);
        themeNames = Arrays.copyOf(themeNames, capacity);

        for (int i = themeCount; i < capacity; i++) {
            palettes[i] = new int[slotCount];
        }
    }

    public static void beginDraft() {
        syncDraftFromSelection();
        draftActive = true;
    }

    public static void syncDraftFromSelection() {
        System.arraycopy(palettes[index()], 0, draftPalette, 0, slotCount);
    }

    public static void randomDraft() {
        int builtins = Math.min(themeCount, 9);
        int[] template = palettes[(int) (Math.random() * builtins)];
        float baseHue = (float) Math.random();
        float hueSpread = 0.55F + (float) Math.random() * 0.9F;
        float saturationShift = 0.7F + (float) Math.random() * 0.6F;
        float lightShift = 0.82F + (float) Math.random() * 0.36F;
        float accentShift = 0.45F + (float) Math.random() * 0.2F;
        float[] templateAccent = rgbToHsl(template[accent]);

        for (int slot = 0; slot < slotCount; slot++) {
            float[] hsl = rgbToHsl(template[slot]);
            float relative = hsl[0] - templateAccent[0];
            relative -= Math.round(relative);
            float hue = wrapHue(baseHue + relative * hueSpread
                + ((float) Math.random() - 0.5F) * 0.06F);
            float saturation = Math.min(1.0F, Math.max(0.0F,
                hsl[1] * saturationShift + ((float) Math.random() - 0.5F) * 0.14F));
            float lightness = Math.min(0.98F, Math.max(0.02F,
                hsl[2] * lightShift + ((float) Math.random() - 0.5F) * 0.05F));

            if (saturation < 0.06F) {
                saturation = 0.0F;
            }

            draftPalette[slot] = hslToRgb(hue, saturation, lightness) & 0xFFFFFF;
        }

        draftPalette[accent] = hslToRgb(baseHue, 0.6F + (float) Math.random() * 0.3F,
            0.58F + (float) Math.random() * 0.12F) & 0xFFFFFF;
        draftPalette[danger] = hslToRgb(wrapHue(baseHue + accentShift),
            0.58F + (float) Math.random() * 0.25F,
            0.55F + (float) Math.random() * 0.12F) & 0xFFFFFF;
        draftActive = true;
    }

    private static float wrapHue(float hue) {
        return hue - (float) Math.floor(hue);
    }

    private static float[] rgbToHsl(int rgb) {
        float red = (rgb >> 16 & 0xFF) / 255.0F;
        float green = (rgb >> 8 & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;
        float light = (max + min) / 2.0F;
        float hue = 0.0F;
        float sat = 0.0F;

        if (delta > 0.0F) {
            sat = delta / (1.0F - Math.abs(2.0F * light - 1.0F));

            if (max == red) {
                hue = (green - blue) / delta;
            } else if (max == green) {
                hue = (blue - red) / delta + 2.0F;
            } else {
                hue = (red - green) / delta + 4.0F;
            }

            hue = wrapHue(hue / 6.0F);
        }

        return new float[]{hue, sat, light};
    }

    private static int hslToRgb(float hue, float sat, float light) {
        float chroma = (1.0F - Math.abs(2.0F * light - 1.0F)) * sat;
        float segment = hue * 6.0F;
        float x = chroma * (1.0F - Math.abs(segment % 2.0F - 1.0F));
        float m = light - chroma / 2.0F;
        float red;
        float green;
        float blue;

        if (segment < 1.0F) {
            red = chroma;
            green = x;
            blue = 0.0F;
        } else if (segment < 2.0F) {
            red = x;
            green = chroma;
            blue = 0.0F;
        } else if (segment < 3.0F) {
            red = 0.0F;
            green = chroma;
            blue = x;
        } else if (segment < 4.0F) {
            red = 0.0F;
            green = x;
            blue = chroma;
        } else if (segment < 5.0F) {
            red = x;
            green = 0.0F;
            blue = chroma;
        } else {
            red = chroma;
            green = 0.0F;
            blue = x;
        }

        return 0xFF000000 | Math.round((red + m) * 255.0F) << 16
            | Math.round((green + m) * 255.0F) << 8
            | Math.round((blue + m) * 255.0F);
    }

    public static int accentOf(int theme) {
        return paletteColor(theme, accent);
    }

    public static int paletteColor(int theme, int slot) {
        int index = Math.max(0, Math.min(themeCount - 1, theme));
        return 0xFF000000 | (palettes[index][slot] & 0xFFFFFF);
    }

    public static void update() {
        long now = System.nanoTime();
        int[] target = draftActive ? draftPalette : palettes[index()];
        float k;

        if (!started || lastNanos == 0L) {
            started = true;
            k = 1.0F;
        } else {
            float delta = Math.min(0.25F, (float) (now - lastNanos) / 1.0E9F);
            k = 1.0F - (float) Math.exp(-delta * 8.5F);
        }

        lastNanos = now;

        for (int slot = 0; slot < slotCount; slot++) {
            int value = target[slot];
            float r = (value >> 16 & 0xFF) / 255.0F;
            float g = (value >> 8 & 0xFF) / 255.0F;
            float b = (value & 0xFF) / 255.0F;
            int base = slot * 3;
            channels[base] += (r - channels[base]) * k;
            channels[base + 1] += (g - channels[base + 1]) * k;
            channels[base + 2] += (b - channels[base + 2]) * k;
        }
    }

    public static int color(int slot) {
        int base = slot * 3;
        int r = Math.round(channels[base] * 255.0F);
        int g = Math.round(channels[base + 1] * 255.0F);
        int b = Math.round(channels[base + 2] * 255.0F);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static int color(int slot, int alpha) {
        return withAlpha(color(slot), alpha);
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    public static int accent() {
        return color(accent);
    }

    public static int dim() {
        return color(dim);
    }

    public static int panelBackground() {
        return color(panel);
    }

    public static int topbarBackground() {
        return color(topbar);
    }

    public static int panelBorder() {
        return color(panelBorder);
    }

    public static int topbarBorder() {
        return color(topbarBorder);
    }

    public static int cardBackground() {
        return color(card);
    }

    public static int cardDisabled() {
        return color(cardDisabled);
    }

    public static int cardHover() {
        return color(cardHover);
    }

    public static int cardBorder() {
        return color(cardBorder);
    }

    public static int cardBorderHover() {
        return color(cardBorderHover);
    }

    public static int textColor() {
        return color(text);
    }

    public static int mutedColor() {
        return color(textMuted);
    }

    public static int navIdle() {
        return color(navIdle);
    }

    public static int navHoverBackground() {
        return color(navHoverBg);
    }

    public static int navHoverText() {
        return color(navHoverText);
    }

    public static int navActiveBackground() {
        return color(navActiveBg);
    }

    public static int searchBackground() {
        return color(searchBg);
    }

    public static int searchBorder() {
        return color(searchBorder);
    }

    public static int searchPlaceholder() {
        return color(searchPlaceholder);
    }

    public static int searchText() {
        return color(searchText);
    }

    public static int searchIcon() {
        return color(searchIcon);
    }

    public static int boxBackground() {
        return color(boxBg);
    }

    public static int boxBorder() {
        return color(boxBorder);
    }

    public static int boxPlaceholder() {
        return color(boxPlaceholder);
    }

    public static int boxText() {
        return color(boxText);
    }

    public static int segmentIdle() {
        return color(segmentIdle);
    }

    public static int segmentHover() {
        return color(segmentHover);
    }

    public static int segmentIdleBackground() {
        return color(segmentIdleBg);
    }

    public static int segmentHoverBackground() {
        return color(segmentHoverBg);
    }

    public static int valueColor() {
        return color(value);
    }

    public static int trackRest() {
        return color(track);
    }

    public static int toggleRest() {
        return color(toggle);
    }

    public static int toggleKnobRest() {
        return color(knob);
    }

    public static int bindColor() {
        return color(bind);
    }

    public static int bindKey() {
        return color(bindKey);
    }

    public static int bindBackground() {
        return color(bindBg);
    }

    public static int bindBorder() {
        return color(bindBorder);
    }

    public static int hexColor() {
        return color(hex);
    }

    public static int scrollbarColor() {
        return color(scrollbar);
    }

    public static int avatarBackground() {
        return color(avatarBg);
    }

    public static int iconDisabled() {
        return color(iconDisabled);
    }

    public static int dotRing() {
        return color(dotRing);
    }

    public static int dotRingBack() {
        return color(dotRingBack);
    }

    public static int hudSurface() {
        return color(hudSurface);
    }

    public static int hudSurfaceTop() {
        return color(hudTop);
    }

    public static int hudSurfaceBottom() {
        return color(hudBottom);
    }

    public static int hudText() {
        return color(hudText);
    }

    public static int hudTextDim() {
        return color(hudTextDim);
    }

    public static int hudKeyBg() {
        return color(hudKeyBg);
    }

    public static int hudBorder() {
        return color(hudBorder);
    }

    public static int danger() {
        return color(danger);
    }
}
