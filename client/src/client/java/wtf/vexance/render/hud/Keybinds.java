package wtf.vexance.render.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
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
import wtf.vexance.ui.Modules;
import wtf.vexance.modules.Module;

public final class Keybinds {
    private static final float margin = 16.0F;
    private static final float rowHeight = 19.0F;
    private static final float rowVisible = 0.01F;
    private static final float radius = 14.0F;
    private static final float padding = 8.0F;
    private static final float minWidth = 170.0F;
    private static final float titleSize = 13.0F;
    private static final float nameSize = 13.0F;
    private static final float keySizeVal = 11.0F;
    private static final float headerIcon = 15.0F;
    private static final char iconKeyboard = '\uE387';

    private static MsdfFont textFont;
    private static MsdfFont iconFont;
    private static final List<Module> visibleRows = new ArrayList<>();
    private static final Map<Module, Float> rowAnim = new HashMap<>();
    private static final Map<Integer, String> bindLabels = new HashMap<>();
    private static float frameDelta = 0.016F;
    private static long lastNanos;

    private static float animCenterX;
    private static float animY;
    private static boolean animInit;

    private Keybinds() {
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!HudScreens.visible(client.currentScreen)) {
            clear();
            return;
        }

        long now = System.nanoTime();
        frameDelta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        if (!HudConfig.keybindsEnabled || !HudConfig.hudEnabled) {
            clear();
            return;
        }

        tick(client);
    }

    private static void tick(MinecraftClient client) {
        if (textFont == null || iconFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
        }

        if (textFont == null || iconFont == null || !textFont.isLoaded() || !iconFont.isLoaded()) {
            return;
        }

        List<Module> active = new ArrayList<>();

        for (Module module : Modules.all) {
            if (module.enabled && module.bind > 0) {
                active.add(module);
            }
        }

        boolean chat = client.currentScreen instanceof ChatScreen;
        boolean stub = active.isEmpty() && chat;
        for (int i = 0; i < visibleRows.size(); i++) {
            Module module = visibleRows.get(i);

            if (!module.enabled || module.bind <= 0) {
                float next = Motion.damp(rowAnim.getOrDefault(module, 1.0F), 0.0F, 9.0F, frameDelta);

                if (next < 0.02F) {
                    rowAnim.remove(module);
                    visibleRows.remove(i);
                    i--;
                } else {
                    rowAnim.put(module, next);
                }
            }
        }

        for (Module module : active) {
            if (!rowAnim.containsKey(module)) {
                visibleRows.add(module);
                rowAnim.put(module, 0.0F);
            }

            rowAnim.put(module, Motion.damp(rowAnim.get(module), 1.0F, 9.0F, frameDelta));
        }

        float rowsHeight = rowsHeight(stub);

        if (!stub && rowsHeight <= 0.0F) {
            return;
        }

        drawPanel(rowsHeight, stub);
    }

    private static float rowsHeight(boolean stub) {
        float rowH = rowHeight * HudSkin.scale();

        if (stub) {
            return rowH;
        }

        float height = 0.0F;

        for (Module module : visibleRows) {
            float ease = rowEase(module);

            if (ease < rowVisible) {
                continue;
            }

            height += rowH * ease;
        }

        return height;
    }

    private static float rowEase(Module module) {
        return smooth(rowAnim.getOrDefault(module, 0.0F));
    }

    private static void drawPanel(float rowsHeight, boolean stub) {
        float scale = HudSkin.scale();
        float pad = padding * scale;
        float rowH = rowHeight * scale;
        float tSize = titleSize * scale;
        float nSize = nameSize * scale;
        float kSize = keySizeVal * scale;
        float icon = headerIcon * scale;
        float headerH = 32.0F * scale;
        float dividerYOff = 25.0F * scale;

        float maxRowWidth = 0.0F;
        if (stub) {
            maxRowWidth = rowWidth("Hud", "G", nSize, kSize);
        } else {
            for (Module module : visibleRows) {
                if (rowEase(module) < rowVisible) {
                    continue;
                }
                maxRowWidth = Math.max(maxRowWidth, rowWidth(module.name, bindLabel(module), nSize, kSize));
            }
        }

        float width = Math.max(minWidth * scale, maxRowWidth + pad * 2.0F);
        float panelHeight = pad * 2.0F + headerH + rowsHeight;
        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();

        HudLayout.installIfAbsent("keybinds", Slot.screen(Corner.bottomLeft,
            margin * scale, -(margin * scale)));

        float[] slotPos = HudLayout.resolve("keybinds", width, panelHeight,
            screenWidth, screenHeight);
        float targetX = clamp(slotPos[0], 0.0F, Math.max(0.0F, screenWidth - width));
        float targetY = clamp(slotPos[1], 0.0F, Math.max(0.0F, screenHeight - panelHeight));

        if (!animInit || HudDrag.active("keybinds")) {
            animCenterX = targetX + width / 2.0F;
            animY = targetY;
            animInit = true;
        } else {
            animCenterX = Motion.damp(animCenterX, targetX + width / 2.0F, 16.0F, frameDelta);
            animY = Motion.damp(animY, targetY, 16.0F, frameDelta);
        }

        float x = animCenterX - width / 2.0F;
        float y = animY;
        HudLayout.report("keybinds", x, y, width, panelHeight);

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> {
            HudSkin.drawPanel(matrix, x, y, width, panelHeight, radius * scale, 1.0F);

            float headerCenterY = y + pad + 10.5F * scale;
            Ui.glyph(matrix, iconFont, String.valueOf(iconKeyboard), x + pad + icon / 2.0F, headerCenterY, icon,
                Ui.withAlpha(Theme.hudText(), Math.round(191.0F)));
            Ui.text(matrix, textFont, "Кейбинды", x + pad + icon + 8.0F * scale,
                Ui.textTop(textFont, headerCenterY, tSize), tSize, Ui.withAlpha(Theme.hudText(), 255));

            float lineY = y + pad + dividerYOff;
            RenderUtil.drawRoundedRect(matrix, x + pad, lineY, width - pad * 2.0F, 1.0F,
                0.0F, Ui.withAlpha(Theme.hudText(), 36));

            float rowTop = y + pad + headerH;
            if (stub) {
                drawRow(matrix, "Hud", "G", x + pad, rowTop + rowH / 2.0F, width - pad * 2.0F, nSize, kSize, 1.0F);
                return;
            }

            float cursor = rowTop;
            for (Module module : visibleRows) {
                float ease = rowEase(module);
                if (ease < rowVisible) {
                    continue;
                }
                float rh = rowH * ease;
                drawRow(matrix, module.name, bindLabel(module), x + pad,
                    cursor + rh / 2.0F, width - pad * 2.0F, nSize, kSize, ease);
                cursor += rh;
            }
        });
    }

    private static float rowWidth(String name, String key, float nameSize, float keySize) {
        float scale = HudSkin.scale();
        float keyW = keyChipWidth(key, keySize, scale);
        return Ui.width(textFont, name, nameSize) + 18.0F * scale + keyW;
    }

    private static float keyChipWidth(String key, float keySize, float scale) {
        float textW = Ui.width(textFont, key, keySize);
        return Math.max(16.0F * scale, textW + 8.0F * scale);
    }

    private static void drawRow(Matrix4f matrix, String name, String key,
        float x, float centerY, float rowWidth, float nameSize, float keySize, float alpha) {
        float scale = HudSkin.scale();
        float keyW = keyChipWidth(key, keySize, scale);
        float keyH = 16.0F * scale;
        float keyX = x + rowWidth - keyW;
        float keyY = centerY - keyH / 2.0F;

        Ui.text(matrix, textFont, name, x,
            Ui.textTop(textFont, centerY, nameSize), nameSize,
            Ui.withAlpha(Theme.hudText(), Math.round(230.0F * alpha)));

        RenderUtil.drawRoundedRect(matrix, keyX, keyY, keyW, keyH, 5.0F * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(36.0F * alpha)));
        float keyTextW = Ui.width(textFont, key, keySize);
        Ui.text(matrix, textFont, key, keyX + (keyW - keyTextW) / 2.0F,
            Ui.textTop(textFont, centerY, keySize), keySize,
            Ui.withAlpha(Theme.hudText(), Math.round(255.0F * alpha)));
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String bindLabel(Module module) {
        if (module.bind <= 0) {
            return "";
        }

        String cached = bindLabels.get(module.bind);

        if (cached != null) {
            return cached;
        }

        String name = InputUtil.fromKeyCode(new KeyInput(module.bind, 0, 0)).getLocalizedText().getString();
        String label = name.isEmpty() ? "KEY" : name;
        bindLabels.put(module.bind, label);
        return label;
    }

    private static void clear() {
        visibleRows.clear();
        rowAnim.clear();
        animInit = false;
        lastNanos = 0L;
    }
}
