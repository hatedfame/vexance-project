package wtf.vexance.ui.clickgui.render;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.fonts.Fonts;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.ClickGuiStyle;
import wtf.vexance.ui.clickgui.ClickGuiRegion;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public final class SettingsRenderer {
    private final ClickGuiModernScreen gui;
    private final ClickGuiStyle style;

    public SettingsRenderer(ClickGuiModernScreen gui) {
        this.gui = gui;
        this.style = gui.style;
    }

    public void drawSection(Matrix4f matrix, ClickGuiRegion region) {
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            8.0F * size, Ui.withAlpha(Theme.cardBackground(), Math.round(246.0F * region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 8.0F * size,
            region.alpha * 0.4F);
    }

    public void drawSectionTitle(Matrix4f matrix, ClickGuiRegion region) {
        style.rtextCenter(matrix, (String) region.data, region.x, region.y + region.height / 2.0F,
            8.0F, style.ct(Theme.textColor(), region.alpha));
    }

    public void drawSettingsShelf(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        float hover = style.trackHover("shelf" + index, style.pointer(region));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            10.0F * size, Ui.withAlpha(hover > 0.01F
                ? Ui.mix(Theme.cardDisabled(), Theme.cardHover(), hover) : Theme.cardDisabled(),
                opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 10.0F * size,
            region.alpha * 0.5F);

        float tile = 26.0F * size;
        float tileY = region.y + (region.height - tile) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, region.x + 9.0F * size, tileY, tile, tile,
            8.0F * size, Ui.withAlpha(Theme.accent(), Math.round(40.0F * region.alpha)));
        if (index == 3) {
            String letters = "Aa";
            float lettersSize = 13.0F * size;
            float lettersW = Ui.width(gui.textFont, letters, lettersSize);
            Ui.text(matrix, gui.textFont, letters,
                region.x + 9.0F * size + (tile - lettersW) / 2.0F,
                Ui.textTop(gui.textFont, tileY + tile / 2.0F, lettersSize), lettersSize,
                Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        } else {
            int icon = switch (index) {
                case 0 -> iconBlurShelf;
                case 1 -> iconThemeShelf;
                case 4 -> iconBaritoneShelf;
                case 5 -> 0xE41B;
                default -> iconHudShelf;
            };
            Ui.glyph(matrix, gui.iconFont, glyph(icon), region.x + 9.0F * size + tile / 2.0F,
                tileY + tile / 2.0F, 14.0F * size,
                Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }

        String title = switch (index) {
            case 0 -> "Блюр";
            case 1 -> "Тема";
            case 3 -> "Шрифты";
            case 4 -> "Baritone";
            case 5 -> "IRC";
            default -> "Hud";
        };
        String sub = switch (index) {
            case 0 -> "Шейдеры, сила и скругление блюра";
            case 1 -> "Палитра интерфейса";
            case 3 -> Fonts.byId(Fonts.selected()).title();
            case 4 -> "Стелс, камера, движение, ломание";
            case 5 -> "Метки, переливание, приватность";
            default -> HudConfig.hudStyleNames[HudConfig.hudStyle];
        };
        Ui.text(matrix, gui.textFont, title, region.x + 44.0F * size,
            Ui.textTop(gui.textFont, region.y + 17.0F * size, 10.0F * size), 10.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(region.alpha)));
        Ui.text(matrix, gui.textFont, sub, region.x + 44.0F * size,
            Ui.textTop(gui.textFont, region.y + 31.0F * size, 8.0F * size), 8.0F * size,
            Ui.withAlpha(hover > 0.5F ? Theme.accent() : Theme.mutedColor(),
                opaque(region.alpha)));

        Ui.text(matrix, gui.textFont, ">", region.x + region.width - 22.0F * size,
            Ui.textTop(gui.textFont, region.y + region.height / 2.0F, 11.0F * size), 11.0F * size,
            Ui.withAlpha(hover > 0.5F ? Theme.accent() : Theme.mutedColor(),
                opaque(region.alpha)));
    }

    public void drawSettingsBack(Matrix4f matrix, ClickGuiRegion region) {
        float hover = style.trackHover("setback", style.pointer(region));

        if (hover > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                7.0F * size, Ui.withAlpha(Theme.navHoverBackground(),
                    Math.round(70.0F * hover * region.alpha)));
        }

        Ui.glyph(matrix, gui.iconFont, glyph(iconBack), region.x + 9.0F * size,
            region.y + region.height / 2.0F, 11.0F * size,
            Ui.withAlpha(Theme.mutedColor(), opaque(region.alpha)));
        Ui.text(matrix, gui.textFont, "Назад", region.x + 22.0F * size,
            Ui.textTop(gui.textFont, region.y + region.height / 2.0F, 8.5F * size), 8.5F * size,
            Ui.withAlpha(Theme.mutedColor(), opaque(region.alpha)));
    }

    public void drawHudPreview(Matrix4f matrix, ClickGuiRegion region) {
        float a = region.alpha;
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            12.0F * size, Ui.withAlpha(Theme.boxBackground(), opaque(a)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 12.0F * size,
            a * 0.5F);

        long now = System.nanoTime();
        int element = (int) (now / 1000000000L % 4);
        float phase = (float) (now % 1000000000L) / 1.0E9F;
        float slideIn = Math.min(1.0F, phase / 0.3F);
        float ease = slideIn * slideIn * (3.0F - 2.0F * slideIn);
        float slide = (1.0F - ease) * 16.0F * size;
        float fade = 0.35F + 0.65F * ease;

        float mockW = Math.min(region.width - 24.0F * size, 200.0F * size);
        float mockX = region.x + (region.width - mockW) / 2.0F + slide;
        float mockY = region.y + (region.height - hudMockHeight(element)) / 2.0F;
        drawHudMock(matrix, mockX, mockY, mockW, element, a * fade);
    }

    public float hudMockHeight(int element) {
        float s = hudMockScale();
        return switch (element) {
            case 0 -> 114.0F * s;
            case 1, 2 -> 94.0F * s;
            default -> 92.0F * s;
        };
    }

    public float hudMockScale() {
        boolean system = HudConfig.hudStyle == HudConfig.hudSystem;
        float factor = MinecraftClient.getInstance().getWindow().getScaleFactor();
        return size / (system ? Math.max(1.0F, factor) : 1.0F);
    }

    public void drawHudMock(Matrix4f matrix, float x, float y, float width, int element,
        float a) {
        if (a <= 0.01F) {
            return;
        }

        boolean system = HudConfig.hudStyle == HudConfig.hudSystem;
        float s = hudMockScale();
        String[] titles = {"Кейбинды", "Эффекты", "Кулдауны", "Медиа"};
        char[] glyphs = {(char) 0xE387, (char) 0xE4DC, (char) 0xE1C6, (char) 0xE471};
        float headerH = system ? 32.0F * s : 0.0F;
        float gap = system ? 6.0F * s : 0.0F;
        float mockPanelH = hudMockHeight(element) - headerH - gap;
        float mockPanelY = y + headerH + gap;

        RenderUtil.drawRoundedRect(matrix, x, mockPanelY, width, mockPanelH, 12.0F * s,
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * a)));
        Ui.border(matrix, x, mockPanelY, width, mockPanelH, 12.0F * s, a * 0.45F);

        if (system) {
            String title = titles[element];
            float textW = Ui.width(gui.textFont, title, 14.0F * s);
            float chipW = 8.0F * s + 20.0F * s + 6.0F * s + textW + 8.0F * s;
            float chipX = x + (width - chipW) / 2.0F;

            RenderUtil.drawRoundedRect(matrix, chipX, y, chipW, headerH, 12.0F * s,
                Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * a)));
            Ui.border(matrix, chipX, y, chipW, headerH, 12.0F * s, a * 0.45F);
            RenderUtil.drawRoundedRect(matrix, chipX + 8.0F * s, y + 6.0F * s, 20.0F * s,
                20.0F * s, 6.0F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            Ui.glyph(matrix, gui.iconFont, glyph(glyphs[element]), chipX + 18.0F * s,
                y + 16.0F * s, 14.0F * s, Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
            Ui.text(matrix, gui.textFont, title, chipX + 34.0F * s,
                Ui.textTop(gui.textFont, y + 16.0F * s, 14.0F * s), 14.0F * s,
                Ui.withAlpha(Theme.hudText(), Math.round(240.0F * a)));
        } else {
            Ui.glyph(matrix, gui.iconFont, glyph(glyphs[element]), x + width / 2.0F,
                mockPanelY + 10.0F * s, 14.0F * s, Ui.withAlpha(Theme.accent(),
                    Math.round(160.0F * a)));
        }

        float rowTop = mockPanelY + 8.0F * s;
        float rowPitch = 20.0F * s;

        switch (element) {
            case 0 -> {
                String[][] rows = {{"Аура", "R"}, {"Бег", "W"}, {"Полёт", "F"}};

                for (int i = 0; i < 3; i++) {
                    float centerY = rowTop + i * rowPitch + rowPitch / 2.0F;
                    Ui.text(matrix, gui.textFont, rows[i][0], x + 8.0F * s,
                        Ui.textTop(gui.textFont, centerY, 12.0F * s), 12.0F * s,
                        Ui.withAlpha(Theme.hudText(), opaque(a)));
                    float keyW = Ui.width(gui.textFont, rows[i][1], 12.0F * s) + 10.0F * s;
                    float keyX = x + width - 8.0F * s - keyW;
                    RenderUtil.drawRoundedRect(matrix, keyX, centerY - 7.0F * s, keyW,
                        14.0F * s, 4.0F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                    Ui.text(matrix, gui.textFont, rows[i][1], keyX + 5.0F * s,
                        Ui.textTop(gui.textFont, centerY, 12.0F * s), 12.0F * s,
                        Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
                }
            }
            case 1 -> drawMockStatRows(matrix, x, rowTop, width, rowPitch, a, 0x4C9CD4,
                "0:47", new String[]{"Скорость II", "Сила"});
            case 2 -> drawMockStatRows(matrix, x, rowTop, width, rowPitch, a, 0xD48F4C,
                "2.3s", new String[]{"Жемчуг Края", "Хорус"});
            default -> {
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * s, rowTop + 2.0F * s, 22.0F * s,
                    22.0F * s, 6.0F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                Ui.glyph(matrix, gui.iconFont, glyph(0xE474), x + 19.0F * s, rowTop + 13.0F * s,
                    12.0F * s, Ui.withAlpha(Theme.accent(), opaque(a)));
                Ui.text(matrix, gui.textFont, "Название трека", x + 36.0F * s,
                    Ui.textTop(gui.textFont, rowTop + 9.0F * s, 12.0F * s), 12.0F * s,
                    Ui.withAlpha(Theme.hudText(), opaque(a)));
                Ui.text(matrix, gui.textFont, "Исполнитель", x + 36.0F * s,
                    Ui.textTop(gui.textFont, rowTop + 22.0F * s, 10.0F * s), 10.0F * s,
                    Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
                float barY = rowTop + 34.0F * s;
                float barW = width - 16.0F * s;
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * s, barY, barW, 3.0F * s,
                    1.5F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * s, barY, barW * 0.45F, 3.0F * s,
                    1.5F * s, Ui.withAlpha(Theme.accent(), opaque(a)));
            }
        }
    }

    public void drawMockStatRows(Matrix4f matrix, float x, float rowTop, float width,
        float rowPitch, float a, int color, String time, String[] names) {
        float s = hudMockScale();

        for (int i = 0; i < 2; i++) {
            float centerY = rowTop + i * rowPitch + rowPitch / 2.0F;
            RenderUtil.drawRoundedRect(matrix, x + 8.0F * s, centerY - 12.0F * s, 24.0F * s,
                24.0F * s, 4.0F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            Ui.glyph(matrix, gui.iconFont, glyph(i == 0 ? 0xE301 : 0xE1C6),
                x + 20.0F * s, centerY, 12.0F * s, Ui.withAlpha(color, opaque(a)));
            Ui.text(matrix, gui.textFont, names[i], x + 34.0F * s,
                Ui.textTop(gui.textFont, centerY, 12.0F * s), 12.0F * s,
                Ui.withAlpha(Theme.hudText(), opaque(a)));
            float barX = x + 34.0F * s;
            float barEnd = x + width - 8.0F * s;
            float barW = barEnd - barX;
            RenderUtil.drawRoundedRect(matrix, barX, centerY + 6.5F * s, barW, 1.5F * s,
                0.75F * s, Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            float fraction = i == 0 ? 0.62F : 0.28F;
            RenderUtil.drawRoundedRect(matrix, barX, centerY + 6.5F * s, barW * fraction,
                1.5F * s, 0.75F * s, Ui.withAlpha(color, opaque(a)));
            Ui.text(matrix, gui.textFont, time, barEnd
                - Ui.width(gui.textFont, time, 12.0F * s),
                Ui.textTop(gui.textFont, centerY, 12.0F * s), 12.0F * s,
                Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
        }
    }

    public void drawBlurCard(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        boolean selected = HudConfig.blurShader == index;
        float select = gui.chipAnims.compute("blurcard" + index, (key, current) -> {
            float target = selected ? 1.0F : 0.0F;
            return current == null ? target
                : Motion.damp(current, target, 11.0F, gui.frameDelta);
        });
        float hover = style.trackHover("blurcardhover" + index, style.pointer(region));
        float radius = 8.0F * size;
        int alpha = opaque(region.alpha);
        int fill = Ui.mix(Theme.cardDisabled(), Theme.cardHover(), hover * 0.7F);

        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            radius, Ui.withAlpha(fill, alpha));
        Ui.border(matrix, region.x, region.y, region.width, region.height, radius,
            region.alpha * (0.7F + 0.3F * select));

        if (select > 0.01F) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, radius,
                Theme.accent(), Math.round(150.0F * select * region.alpha));
        }

        float inset = 8.0F * size;
        float innerX = region.x + inset;
        float innerY = region.y + 7.0F * size;
        float innerW = region.width - inset * 2.0F;
        float innerH = region.height - 27.0F * size;
        float innerR = 5.0F * size;
        int innerTop = Ui.withAlpha(Ui.mix(Theme.cardBackground(), Theme.accent(),
            0.12F + 0.1F * hover + 0.1F * select), alpha);
        int innerBottom = Ui.withAlpha(Theme.cardBackground(), Math.round(190.0F * region.alpha));
        RenderUtil.drawRoundedGradient(matrix, innerX, innerY, innerW, innerH, innerR,
            innerTop, innerBottom);

        float stripH = 14.0F * size;
        float stripX = innerX + 2.0F * size;
        float stripY = region.y + region.height - stripH - 3.0F * size;
        float stripW = innerW - 4.0F * size;
        RenderUtil.drawRoundedRect(matrix, stripX, stripY, stripW, stripH, 4.0F * size,
            Ui.withAlpha(0xFF0C0D12, Math.round(205.0F * region.alpha)));
        float nameSize = 7.0F * size;
        float textW = Ui.width(gui.textFont, shaderNames[index], nameSize);
        Ui.text(matrix, gui.textFont, shaderNames[index],
            stripX + (stripW - textW) / 2.0F,
            Ui.textTop(gui.textFont, stripY + stripH / 2.0F, nameSize), nameSize,
            Ui.withAlpha(Ui.mix(Theme.mutedColor(), Theme.accent(), select), alpha));
    }

    public void drawBlurSlider(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        float value;
        int label;
        String suffix;

        switch (index) {
            case 0 -> {
                value = HudConfig.blurStrength / 1.5F;
                label = 0;
                suffix = String.format(Locale.ROOT, "%.2f", HudConfig.blurStrength);
            }
            case 1 -> {
                value = HudConfig.blurSaturation;
                label = 1;
                suffix = String.format(Locale.ROOT, "%.0f%%", HudConfig.blurSaturation * 100.0F);
            }
            case 2 -> {
                value = HudConfig.blurDarken;
                label = 2;
                suffix = String.format(Locale.ROOT, "%.0f%%", HudConfig.blurDarken * 100.0F);
            }
            default -> {
                value = HudConfig.cornerSmoothing;
                label = 3;
                suffix = String.format(Locale.ROOT, "%.0f%%", HudConfig.cornerSmoothing * 100.0F);
            }
        }

        String[] names = {"Сила", "Насыщенность", "Затемнение", "Скругление"};
        style.rtextCenter(matrix, names[label], region.x, region.y + 6.2F * size, 7.0F,
            style.ct(Theme.textColor(), region.alpha * 0.78F));
        float textW = Ui.width(gui.textFont, suffix, 7.0F * size);
        style.rtextCenter(matrix, suffix, region.x + region.width - textW, region.y + 6.2F * size,
            7.0F, style.ct(Theme.textColor(), region.alpha));
        float target = clamp01(value);
        Integer held = gui.heldBlur == null ? null : (Integer) gui.heldBlur.data;
        Float previous = gui.blurSliderAnims.get(label);
        float shown = held != null && held == index || previous == null ? target
            : Motion.damp(previous, target, 9.0F, gui.frameDelta);
        gui.blurSliderAnims.put(label, shown);

        boolean active = held != null && held == index;
        slider(matrix, region.x, region.y, region.width, shown, region.alpha, active);
    }

    public void drawFontCard(Matrix4f matrix, ClickGuiRegion region) {
        int index = (Integer) region.data;
        Fonts.Choice choice = Fonts.choices[index];
        boolean selected = Fonts.selected().equals(choice.id());
        float select = gui.chipAnims.compute("fontcard" + index, (key, current) -> {
            float target = selected ? 1.0F : 0.0F;
            return current == null ? target
                : Motion.damp(current, target, 11.0F, gui.frameDelta);
        });
        float hover = style.trackHover("fontcard" + index, style.pointer(region));
        int idle = Ui.withAlpha(hover > 0.01F
            ? Ui.mix(Theme.segmentIdleBackground(), Theme.segmentHoverBackground(), hover)
            : Theme.segmentIdleBackground(), opaque(region.alpha));
        int accent = Ui.withAlpha(Theme.accent(), Math.round(46.0F * region.alpha));
        int fill = Ui.mix(idle, accent, select);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            region.alpha * (0.35F + 0.65F * select));

        MsdfFont sample = Fonts.sample(choice.id());
        String status = selected ? "Выбран" : "Встроенный";
        float statusSize = 7.0F * size;
        float statusW = Ui.width(gui.textFont, status, statusSize);
        Ui.text(matrix, gui.textFont, status, region.x + region.width - statusW - 9.0F * size,
            Ui.textTop(gui.textFont, region.y + 14.0F * size, statusSize), statusSize,
            style.ct(Ui.mix(Theme.mutedColor(), Theme.accent(), select), region.alpha));
        Ui.text(matrix, sample, choice.title(), region.x + 9.0F * size,
            Ui.textTop(gui.textFont, region.y + 14.0F * size, 9.5F * size), 9.5F * size,
            style.ct(Ui.mix(Theme.textColor(), Theme.accent(), select), region.alpha));
        Ui.text(matrix, sample, "Vexance 123", region.x + 9.0F * size,
            Ui.textTop(gui.textFont, region.y + 34.0F * size, 11.0F * size), 11.0F * size,
            style.ct(Theme.hudTextDim(), region.alpha));
    }
}
