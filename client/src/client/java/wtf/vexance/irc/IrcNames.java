package wtf.vexance.irc;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import wtf.vexance.render.Theme;

public final class IrcNames {
    public static final String logoGlyph = "A";
    private static final String logoSlot = "   ";

    private IrcNames() {
    }

    public static Text decorate(Text original, String playerName) {
        return decorateInternal(original, playerName, false, true);
    }

    public static Text decorateTab(Text original, String playerName) {
        return decorateInternal(original, playerName, false, false);
    }

    public static Text decorateFakePlayer(Text original, String playerName) {
        return decorateInternal(original, playerName, true, false);
    }

    private static Text decorateInternal(Text original, String playerName, boolean forceMarked,
        boolean shimmerAllowed) {
        boolean marked = forceMarked
            ? wtf.vexance.config.IrcConfig.enabled && wtf.vexance.config.IrcConfig.showMarks
            : IrcService.isMarked(playerName);

        if (!marked) {
            return original;
        }

        if (original != null && original.getString().startsWith(logoSlot)) {
            return original;
        }

        MutableText output = Text.empty();
        output.append(Text.literal(logoSlot).setStyle(Style.EMPTY));

        if (original == null) {
            return output;
        }

        boolean shimmer = shimmerAllowed && (forceMarked
            ? wtf.vexance.config.IrcConfig.shimmer : IrcService.markedShimmer(playerName));

        if (!shimmer) {
            output.append(original.copy());
            return output;
        }

        float phase = (System.currentTimeMillis() % 7600L) / 7600.0F;
        int[] index = {0};
        original.visit((style, value) -> {
            int valueIndex = 0;

            while (valueIndex < value.length()) {
                int codePoint = value.codePointAt(valueIndex);
                String character = new String(Character.toChars(codePoint));
                output.append(Text.literal(character).setStyle(style.withColor(
                    TextColor.fromRgb(shimmerColor(index[0], phase)))));
                index[0]++;
                valueIndex += Character.charCount(codePoint);
            }

            return Optional.empty();
        }, Style.EMPTY);
        return output;
    }

    public static int shimmerColor(int position, float phase) {
        float offset = position * 0.09F + phase * 0.45F;
        float wave = (float) (Math.sin(offset * Math.PI * 2.0F) * 0.5F + 0.5F);
        return mixColor(Theme.accent() & 0xFFFFFF, Theme.textColor() & 0xFFFFFF,
            0.25F + wave * 0.75F);
    }

    private static int logoColor() {
        return 0xFF000000 | (Theme.accent() & 0xFFFFFF);
    }

    private static int mixColor(int from, int to, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int fr = (from >> 16) & 0xFF;
        int fg = (from >> 8) & 0xFF;
        int fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF;
        int tg = (to >> 8) & 0xFF;
        int tb = to & 0xFF;
        int r = Math.round(fr + (tr - fr) * t);
        int g = Math.round(fg + (tg - fg) * t);
        int b = Math.round(fb + (tb - fb) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static boolean isMarkedName(String playerName) {
        return IrcService.isMarked(playerName);
    }

    public static boolean hasLogo(Text text) {
        return text != null && text.getString().startsWith(logoSlot);
    }

    public static Text withoutLogo(Text text) {
        List<Text> siblings = text.getSiblings();

        if (siblings.size() < 2) {
            return Text.literal(text.getString().substring(logoSlot.length()));
        }

        MutableText remainder = Text.empty();
        remainder.setStyle(text.getStyle());

        for (int index = 1; index < siblings.size(); index++) {
            remainder.append(siblings.get(index));
        }

        return remainder;
    }

    public static int logoSlotWidth(TextRenderer renderer) {
        return renderer.getWidth(logoSlot);
    }

    public static float labelWidth(wtf.vexance.render.msdf.MsdfFont font, String playerName, float size) {
        if (playerName == null) {
            return 0.0F;
        }
        float width = wtf.vexance.render.msdf.Msdf.width(font, playerName, size);
        if (!IrcService.isMarked(playerName)) {
            return width;
        }
        wtf.vexance.render.msdf.MsdfFont logoFont = wtf.vexance.render.msdf.Msdf.font("logo");
        if (logoFont == null) {
            return width;
        }
        return wtf.vexance.render.msdf.Msdf.width(logoFont, logoGlyph, size) + size * 0.25F + width;
    }

    public static void drawLogo(org.joml.Matrix4f matrix, wtf.vexance.render.msdf.MsdfFont logoFont,
        float x, float y, float width, float height) {
        if (logoFont == null) {
            return;
        }
        float size = Math.max(width, height);
        wtf.vexance.render.msdf.Msdf.text(matrix, logoFont, logoGlyph, x, y, size,
            withAlpha(logoColor(), 255));
    }

    public static void drawMinecraftLabel(org.joml.Matrix4f matrix, wtf.vexance.render.msdf.MsdfFont font,
        Text original, float x, float y, float size, int color, boolean shimmer) {
        if (original == null) {
            return;
        }

        String playerName = original.getString();
        boolean marked = IrcService.isMarked(playerName);

        if (!marked) {
            wtf.vexance.render.msdf.Msdf.text(matrix, font, playerName, x, y, size, color);
            return;
        }

        wtf.vexance.render.msdf.MsdfFont logoFont = wtf.vexance.render.msdf.Msdf.font("logo");
        float cursor = x;

        if (logoFont != null) {
            wtf.vexance.render.msdf.Msdf.text(matrix, logoFont, logoGlyph, cursor, y, size,
                withAlpha(logoColor(), color >>> 24));
            cursor += wtf.vexance.render.msdf.Msdf.width(logoFont, logoGlyph, size) + size * 0.25F;
        }

        boolean useShimmer = IrcService.markedShimmer(playerName);
        float phase = (System.currentTimeMillis() % 7600L) / 7600.0F;
        int index = 0;
        int alpha = (color >>> 24) & 0xFF;
        int valueIndex = 0;
        String value = playerName;

        while (valueIndex < value.length()) {
            int codePoint = value.codePointAt(valueIndex);
            String character = new String(Character.toChars(codePoint));
            int drawColor = useShimmer && shimmer ? withAlpha(shimmerColor(index, phase), alpha)
                : color;
            wtf.vexance.render.msdf.Msdf.text(matrix, font, character, cursor, y, size, drawColor);
            cursor += wtf.vexance.render.msdf.Msdf.width(font, character, size);
            index++;
            valueIndex += Character.charCount(codePoint);
        }
    }

    private static int withAlpha(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }
}
