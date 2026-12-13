package wtf.vexance.ui.clickgui.elements;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.input.CharInput;
import org.joml.Matrix4f;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class TextFieldElement {
    private static final float typedCharDuration = 0.22F;
    private static final float caretPulseSpeed = 5.7F;

    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;
    private final Map<String, Float> focusAnims = new HashMap<>();
    private String lastFocusedValue = "";
    private String typedValue = "";
    private long lastTypedAt;

    public TextFieldElement(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawField(Matrix4f matrix, float x, float y, float width, float height,
        String value, String placeholder, boolean focused, float alpha) {
        long now = System.nanoTime();
        float focusProgress = focusAnims.compute(placeholder, (key, current) ->
            Motion.damp(current == null ? 0.0F : current, focused ? 1.0F : 0.0F, 12.0F,
                gui.frameDelta));
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, 5.0F * size,
            Ui.withAlpha(Theme.boxBackground(), opaque(alpha)));
        Ui.border(matrix, x, y, width, height, 5.0F * size,
            alpha * (0.5F + 0.5F * focusProgress));

        if (focusProgress > 0.01F) {
            Ui.ring(matrix, x, y, width, height, 5.0F * size, Theme.accent(),
                Math.round(150.0F * alpha * focusProgress));
        }

        boolean empty = value.isEmpty() && !focused;
        String shown = empty ? placeholder : value;
        int color = empty ? Theme.boxPlaceholder() : Theme.boxText();
        float textX = x + 8.0F * size;
        float centerY = y + height / 2.0F;

        if (focused) {
            if (!value.isEmpty() && value.length() == lastFocusedValue.length() + 1
                && value.startsWith(lastFocusedValue)) {
                typedValue = value;
                lastTypedAt = now;
            }

            lastFocusedValue = value;
        }

        float typedAge = lastTypedAt == 0L ? 1.0F : (now - lastTypedAt) / 1_000_000_000.0F;
        boolean animateLast = focused && !value.isEmpty() && typedValue.equals(value)
            && typedAge < typedCharDuration;

        if (animateLast) {
            float progress = Math.min(1.0F, typedAge / typedCharDuration);
            float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
            int lastStart = value.offsetByCodePoints(0,
                value.codePointCount(0, value.length()) - 1);
            String prefix = value.substring(0, lastStart);
            String lastChar = value.substring(lastStart);
            style.rtextCenter(matrix, prefix, textX, centerY, 7.0F, style.ct(color, alpha));
            float charX = textX + Ui.width(gui.textFont, prefix, 7.0F * size);
            int charColor = Ui.mix(Theme.accent(), color, ease);
            style.rtextCenter(matrix, lastChar, charX, centerY + (1.0F - ease) * 2.0F * size, 7.0F,
                style.ct(charColor, alpha * (0.35F + 0.65F * ease)));
        } else {
            style.rtextCenter(matrix, shown, textX, centerY, 7.0F, style.ct(color, alpha));
        }

        if (focused) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(now * 1.0E-9 * caretPulseSpeed);
            float textW = Ui.width(gui.textFont, shown, 7.0F * size);
            RenderUtil.drawRoundedRect(matrix, textX + textW + 1.5F * size,
                y + (height - 8.0F * size) / 2.0F, 1.0F * size, 8.0F * size, 0.0F,
                Ui.withAlpha(Theme.boxText(),
                    Math.round(opaque(alpha) * (0.45F + 0.55F * pulse))));
        }
    }

    public boolean type(CharInput input) {
        int codepoint = input.codepoint();

        if (Character.isISOControl(codepoint)) {
            return true;
        }

        String character = new String(Character.toChars(codepoint));

        if (gui.focusType == focusSearch) {
            if (gui.searchQuery.length() < 40) {
                gui.searchQuery += character;
            }

            return true;
        }

        if (gui.focusType == focusTrack) {
            if (gui.trackQuery.length() < 60) {
                gui.trackQuery += character;
            }

            return true;
        }

        if (gui.focusType == focusCosmetic) {
            if (gui.cosmeticQuery.length() < 60) {
                gui.cosmeticQuery += character;
            }

            return true;
        }

        if (gui.focusType == focusBlockSearch) {
            gui.blockPicker.type(character);
            return true;
        }

        if (gui.focusType == focusText) {
            if (gui.focusSetting.text.length() < 48) {
                gui.focusSetting.text += character;
            }

            return true;
        }

        if (gui.focusType == focusHex && codepoint <= 0xFFFF) {
            char digit = Character.toUpperCase((char) codepoint);

            if (gui.hexBuffer.length() < 6 && "0123456789ABCDEF".indexOf(digit) >= 0) {
                gui.hexBuffer += digit;

                if (gui.hexBuffer.length() == 6) {
                    gui.focusSetting.color = Integer.parseInt(gui.hexBuffer, 16);

                    if (gui.focusSetting == gui.pickerSetting) {
                        gui.colorPicker.syncPicker();
                    }
                }
            }

            return true;
        }

        if (gui.focusType == focusImport) {
            if ((Character.isLetterOrDigit(codepoint) || codepoint == '-' || codepoint == ':')
                && gui.importBuffer.length() < 48) {
                gui.importBuffer += character;
            }

            return true;
        }

        if (gui.focusType == focusName) {
            if ((Character.isLetterOrDigit(codepoint) || codepoint == ' '
                || codepoint == '-' || codepoint == '_' || codepoint == '.')
                && gui.nameBuffer.length() < 24) {
                gui.nameBuffer += character;
            }

            return true;
        }

        if (gui.focusType == focusThemeName) {
            if ((Character.isLetterOrDigit(codepoint) || codepoint == ' '
                || codepoint == '-' || codepoint == '_' || codepoint == '.')
                && gui.themeNameBuffer.length() < 24) {
                gui.themeNameBuffer += character;
            }

            return true;
        }

        return true;
    }

    public void erase() {
        if (gui.focusType == focusSearch) {
            if (!gui.searchQuery.isEmpty()) {
                gui.searchQuery = gui.searchQuery.substring(0, gui.searchQuery.length() - 1);
            }

            return;
        }

        if (gui.focusType == focusTrack) {
            if (!gui.trackQuery.isEmpty()) {
                gui.trackQuery = gui.trackQuery.substring(0, gui.trackQuery.length() - 1);
            }

            return;
        }

        if (gui.focusType == focusCosmetic) {
            if (!gui.cosmeticQuery.isEmpty()) {
                gui.cosmeticQuery = gui.cosmeticQuery.substring(0, gui.cosmeticQuery.length() - 1);
            }

            return;
        }

        if (gui.focusType == focusBlockSearch) {
            gui.blockPicker.erase();
            return;
        }

        if (gui.focusType == focusText) {
            if (!gui.focusSetting.text.isEmpty()) {
                gui.focusSetting.text = gui.focusSetting.text.substring(0, gui.focusSetting.text.length() - 1);
            }

            return;
        }

        if (gui.focusType == focusHex && !gui.hexBuffer.isEmpty()) {
            gui.hexBuffer = gui.hexBuffer.substring(0, gui.hexBuffer.length() - 1);
            return;
        }

        if (gui.focusType == focusImport && !gui.importBuffer.isEmpty()) {
            gui.importBuffer = gui.importBuffer.substring(0, gui.importBuffer.length() - 1);
            return;
        }

        if (gui.focusType == focusName && !gui.nameBuffer.isEmpty()) {
            gui.nameBuffer = gui.nameBuffer.substring(0, gui.nameBuffer.length() - 1);
            return;
        }

        if (gui.focusType == focusThemeName && !gui.themeNameBuffer.isEmpty()) {
            gui.themeNameBuffer = gui.themeNameBuffer.substring(0, gui.themeNameBuffer.length() - 1);
        }
    }

    public void clearFocus() {
        if (gui.focusType == focusSearch) {
            gui.searchQuery = "";
        } else if (gui.focusType == focusText) {
            gui.focusSetting.text = "";
        } else if (gui.focusType == focusHex) {
            gui.hexBuffer = "";
        } else if (gui.focusType == focusName) {
            gui.nameBuffer = "";
        } else if (gui.focusType == focusThemeName) {
            gui.themeNameBuffer = "";
        } else if (gui.focusType == focusBlockSearch) {
            gui.blockPicker.clearQuery();
        }
    }

    public void unfocus() {
        gui.focusType = focusNone;
        gui.focusSetting = null;
    }
}
