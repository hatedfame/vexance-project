package wtf.vexance.render.hud;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudLayout.Corner;
import wtf.vexance.render.layout.HudLayout.Slot;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class Effects {
    private static final float margin = 16.0F;
    private static final float panelRadius = 14.0F;
    private static final float panelPadding = 8.0F;
    private static final float rowGap = 8.0F;

    private static final float headerIcon = 15.0F;
    private static final float headerIconGap = 8.0F;
    private static final float headerTitle = 13.0F;
    private static final float headerPaddingTop = 4.0F;
    private static final float headerPaddingBottom = 8.0F;
    private static final float headerPaddingX = 6.0F;
    private static final float headerGap = 6.0F;
    private static final float dividerHeight = 1.0F;

    private static final float rowPaddingX = 6.0F;
    private static final float rowPaddingY = 3.0F;
    private static final float effectIcon = 16.0F;
    private static final float effectIconGap = 10.0F;
    private static final float effectIconRadius = 3.0F;
    private static final float nameText = 13.0F;
    private static final float nameLevelGap = 6.0F;
    private static final float levelText = 10.0F;
    private static final float levelHeight = 14.0F;
    private static final float levelPadding = 4.0F;
    private static final float levelRadius = 4.0F;
    private static final float timeText = 11.0F;
    private static final float timeGap = 3.0F;
    private static final float bodyGap = 5.0F;
    private static final float barHeight = 4.0F;
    private static final float barRadius = 2.0F;
    private static final float emptyText = 12.0F;

    private static final float titleOpacity = 1.0F;
    private static final float iconOpacity = 0.75F;
    private static final float levelBackground = 0.14F;
    private static final float dividerOpacity = 0.14F;
    private static final float timeOpacity = 0.6F;
    private static final float barBackground = 0.15F;
    private static final float emptyOpacity = 0.5F;

    private static final char iconFlask = '\uE2C3';

    private static final Map<EffectEntry, Float> rowAnims = new HashMap<>();
    private static final List<EffectEntry> visibleRows = new ArrayList<>();
    private static final Map<StatusEffect, TrackedEffect> totals = new HashMap<>();
    private static final Set<StatusEffect> active = new HashSet<>();

    private static float appear;
    private static boolean wasVisible;
    private static float lastNanos;

    private static float animCenterX;
    private static float animY;
    private static boolean animInit;
    private static float frameDelta = 0.016F;
    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private Effects() {
    }

    private record EffectEntry(Identifier id, String name, String level, int color) {
    }

    private record TrackedEffect(int instance, int duration) {
    }


    private static final class EffectRow {
        final EffectEntry entry;
        final float progress;
        final String remaining;
        final boolean stub;

        EffectRow(EffectEntry entry, float progress, String remaining, boolean stub) {
            this.entry = entry;
            this.progress = progress;
            this.remaining = remaining;
            this.stub = stub;
        }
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

        if (!HudConfig.effectsEnabled || !HudConfig.hudEnabled) {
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

        if (textFont == null || iconFont == null
            || !textFont.isLoaded() || !iconFont.isLoaded()) {
            return;
        }

        List<EffectRow> rows = collectRows(client);
        boolean hasRows = !rows.isEmpty();
        boolean visible = hasRows;

        float target = visible ? 1.0F : 0.0F;
        appear += (target - appear) * Math.min(1.0F, frameDelta * 9.0F);

        if (!wasVisible && visible) {
            appear = 0.0F;
        }
        wasVisible = visible;

        if (!visible && appear < 0.02F) {
            appear = 0.0F;
            return;
        }

        float ease = smooth(appear);
        drawPanel(rows, ease);
    }

    private static List<EffectRow> collectRows(MinecraftClient client) {
        List<EffectRow> rows = new ArrayList<>();
        boolean chat = client.currentScreen instanceof ChatScreen;
        active.clear();

        if (client.world != null && client.player != null) {
            for (StatusEffectInstance effect : client.player.getStatusEffects()) {
                StatusEffect type = effect.getEffectType().value();
                active.add(type);

                int instance = System.identityHashCode(effect);
                TrackedEffect tracked = totals.get(type);

                if (tracked == null || tracked.instance != instance
                    || effect.getDuration() > tracked.duration) {
                    tracked = new TrackedEffect(instance, Math.max(effect.getDuration(), 1));
                    totals.put(type, tracked);
                }

                rows.add(row(effect, tracked.duration));
            }
        }

        totals.keySet().removeIf(type -> !active.contains(type));

        if (rows.isEmpty() && chat) {
            rows.add(new EffectRow(
                new EffectEntry(
                    Identifier.of("minecraft", "speed"),
                    "Скорость",
                    "II",
                    0xFF8FD4F8),
                0.62F,
                "0:28",
                true));
        }

        for (int i = 0; i < visibleRows.size(); i++) {
            EffectEntry entry = visibleRows.get(i);

            if (!contains(rows, entry)) {
                float next = Motion.damp(rowAnims.getOrDefault(entry, 1.0F), 0.0F, 9.0F, frameDelta);

                if (next < 0.02F) {
                    rowAnims.remove(entry);
                    visibleRows.remove(i);
                    i--;
                } else {
                    rowAnims.put(entry, next);
                }
            }
        }

        for (EffectRow row : rows) {
            if (!rowAnims.containsKey(row.entry)) {
                visibleRows.add(row.entry);
                rowAnims.put(row.entry, 0.0F);
            }

            rowAnims.put(row.entry, Motion.damp(rowAnims.get(row.entry), 1.0F, 9.0F, frameDelta));
        }

        return rows;
    }

    private static boolean contains(List<EffectRow> rows, EffectEntry entry) {
        for (EffectRow row : rows) {
            if (row.entry.equals(entry)) {
                return true;
            }
        }

        return false;
    }

    private static EffectRow row(StatusEffectInstance instance, int total) {
        StatusEffect type = instance.getEffectType().value();
        Identifier id = Registries.STATUS_EFFECT.getId(type);

        if (id == null) {
            id = Identifier.of("minecraft", "speed");
        }

        Text name = Text.translatable(instance.getTranslationKey());
        String label = name.getString();
        int level = instance.getAmplifier() + 1;
        float progress = Math.max(0.0F, Math.min(1.0F, instance.getDuration() / (float) Math.max(total, 1)));

        return new EffectRow(
            new EffectEntry(id, label, roman(level), type.getColor() | 0xFF000000),
            progress,
            formatDuration(instance.getDuration()),
            false);
    }

    private static String roman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(value);
        };
    }

    private static String formatDuration(int ticks) {
        if (ticks < 0) {
            return "∞";
        }

        int seconds = ticks / 20;
        int minutes = seconds / 60;
        seconds %= 60;

        return String.format("%d:%02d", minutes, seconds);
    }

    private static void drawPanel(List<EffectRow> rows, float ease) {
        float scale = HudSkin.scale();
        float pad = panelPadding * scale;
        float rowH = rowHeight(scale);
        float headerBlock = (headerPaddingTop + headerIcon + headerPaddingBottom + dividerHeight) * scale;
        float rowsTop = pad + headerBlock + headerGap * scale;
        float emptyHeight = (emptyText + rowPaddingY * 2.0F) * scale;

        float rowsHeight = 0.0F;
        if (rows.isEmpty()) {
            rowsHeight = emptyHeight;
        } else {
            for (EffectRow row : rows) {
                rowsHeight += rowH * smooth(rowAnims.getOrDefault(row.entry, 0.0F));
            }
            rowsHeight += rowGap * scale * (rows.size() - 1);
        }

        float panelHeight = rowsTop + rowsHeight + pad;
        float contentWidth = headerWidth(scale);

        if (rows.isEmpty()) {
            contentWidth = Math.max(contentWidth, Ui.width(textFont, "эффектов нету", emptyText * scale)
                + rowPaddingX * 2.0F * scale);
        } else {
            for (EffectRow row : rows) {
                contentWidth = Math.max(contentWidth, rowWidth(row, scale));
            }
        }

        float width = HudSkin.widen(contentWidth + pad * 2.0F, "Эффекты", iconFlask, scale);
        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();

        HudLayout.installIfAbsent("effects", Slot.screen(Corner.topRight,
            -margin * scale, margin * scale));

        float[] slotPos = HudLayout.resolve("effects", width, panelHeight,
            screenWidth, screenHeight);
        float targetX = clamp(slotPos[0], 0.0F, Math.max(0.0F, screenWidth - width));
        float targetY = clamp(slotPos[1], 0.0F, Math.max(0.0F, screenHeight - panelHeight));

        if (!animInit || HudDrag.active("effects")) {
            animCenterX = targetX + width / 2.0F;
            animY = targetY;
            animInit = true;
        } else {
            animCenterX = Motion.damp(animCenterX, targetX + width / 2.0F, 16.0F, frameDelta);
            animY = Motion.damp(animY, targetY, 16.0F, frameDelta);
        }

        float x = animCenterX - width / 2.0F;
        float y = animY;
        HudLayout.report("effects", x, y, width, panelHeight);

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> {
            HudSkin.drawPanel(matrix, x, y, width, panelHeight, panelRadius * scale, ease);
            drawHeader(matrix, x, y, width, pad, scale, ease);

            if (rows.isEmpty()) {
                Ui.text(matrix, textFont, "эффектов нету", x + pad + rowPaddingX * scale,
                    Ui.textTop(textFont, y + rowsTop + emptyHeight / 2.0F, emptyText * scale),
                    emptyText * scale, faded(Theme.hudText(), emptyOpacity * ease));
                return;
            }

            float cursor = y + rowsTop;
            for (EffectRow row : rows) {
                float anim = smooth(rowAnims.getOrDefault(row.entry, 0.0F));
                if (anim < 0.01F) {
                    continue;
                }
                float rh = rowH * anim;
                drawRow(matrix, row, x + pad, cursor + (rowH - rh) / 2.0F, width - pad * 2.0F,
                    rh, ease * anim, scale);
                cursor += rh + rowGap * scale;
            }
        });
    }

    private static float rowHeight(float scale) {
        return (rowPaddingY * 2.0F + levelHeight + timeGap + timeText + bodyGap + barHeight) * scale;
    }

    private static float headerWidth(float scale) {
        return (headerPaddingX * 2.0F + headerIcon + headerIconGap) * scale
            + Ui.width(textFont, "Эффекты", headerTitle * scale);
    }

    private static float rowWidth(EffectRow row, float scale) {
        float name = Ui.width(textFont, row.entry.name(), nameText * scale);
        float level = levelWidth(row.entry.level(), scale);
        float time = Ui.width(textFont, row.remaining, timeText * scale);
        float body = Math.max(name + nameLevelGap * scale + level, time);
        return (rowPaddingX * 2.0F + effectIcon + effectIconGap) * scale + body;
    }

    private static float levelWidth(String level, float scale) {
        return Ui.width(textFont, level, levelText * scale) + levelPadding * 2.0F * scale;
    }

    private static void drawHeader(Matrix4f matrix, float x, float y, float width, float pad,
        float scale, float alpha) {
        float icon = headerIcon * scale;
        float contentX = x + pad + headerPaddingX * scale;
        float centerY = y + pad + headerPaddingTop * scale + icon / 2.0F;

        Ui.glyph(matrix, iconFont, String.valueOf(iconFlask), contentX + icon / 2.0F, centerY, icon,
            faded(Theme.hudText(), iconOpacity * alpha));
        Ui.text(matrix, textFont, "Эффекты", contentX + icon + headerIconGap * scale,
            Ui.textTop(textFont, centerY, headerTitle * scale), headerTitle * scale,
            faded(Theme.hudText(), titleOpacity * alpha));

        float dividerY = y + pad + (headerPaddingTop + headerIcon + headerPaddingBottom) * scale;
        RenderUtil.drawRoundedRect(matrix, x + pad, dividerY, width - pad * 2.0F,
            dividerHeight * scale, 0.0F, faded(Theme.hudText(), dividerOpacity * alpha));
    }

    private static void drawRow(Matrix4f matrix, EffectRow row, float x, float y,
        float width, float rowH, float alpha, float scale) {
        float icon = effectIcon * scale;
        float rowPadX = rowPaddingX * scale;
        float iconY = y + (rowH - icon) / 2.0F;
        GpuTextureView view = view(row.entry.id());

        if (view != null) {
            ImagePipeline.drawTexture(view, matrix, x + rowPadX, iconY, icon, icon,
                effectIconRadius * scale, alpha);
        } else {
            RenderUtil.drawRoundedRect(matrix, x + rowPadX, iconY, icon, icon,
                effectIconRadius * scale, faded(Theme.hudText(), levelBackground * alpha));
        }

        float bodyX = x + rowPadX + icon + effectIconGap * scale;
        float bodyW = Math.max(0.0F, width - rowPadX * 2.0F - icon - effectIconGap * scale);
        float lineTop = y + rowPaddingY * scale;
        float lineCenterY = lineTop + levelHeight * scale / 2.0F;
        float nameSize = nameText * scale;

        Ui.text(matrix, textFont, row.entry.name(), bodyX,
            Ui.textTop(textFont, lineCenterY, nameSize), nameSize,
            faded(Theme.hudText(), alpha));

        String level = row.entry.level();
        float levelSize = levelText * scale;
        float levelH = levelHeight * scale;
        float levelW = levelWidth(level, scale);
        float levelX = bodyX + Ui.width(textFont, row.entry.name(), nameSize) + nameLevelGap * scale;
        RenderUtil.drawRoundedRect(matrix, levelX, lineTop, levelW, levelH, levelRadius * scale,
            faded(Theme.hudText(), levelBackground * alpha));
        Ui.text(matrix, textFont, level, levelX + (levelW - Ui.width(textFont, level, levelSize)) / 2.0F,
            Ui.textTop(textFont, lineCenterY, levelSize), levelSize, faded(Theme.hudText(), alpha));

        float timeSize = timeText * scale;
        float timeCenterY = lineTop + levelHeight * scale + timeGap * scale + timeSize / 2.0F;
        Ui.text(matrix, textFont, row.remaining, bodyX,
            Ui.textTop(textFont, timeCenterY, timeSize), timeSize,
            faded(Theme.hudText(), timeOpacity * alpha));

        float barY = lineTop + levelHeight * scale + timeGap * scale + timeSize + bodyGap * scale;
        float barH = barHeight * scale;
        RenderUtil.drawRoundedRect(matrix, bodyX, barY, bodyW, barH, barRadius * scale,
            faded(Theme.hudText(), barBackground * alpha));
        float fill = Math.min(bodyW, Math.max(barH, bodyW * row.progress));
        RenderUtil.drawRoundedRect(matrix, bodyX, barY, fill, barH, barRadius * scale,
            faded(Theme.hudText(), alpha));
    }

    private static int faded(int color, float opacity) {
        return Ui.withAlpha(color, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, opacity))));
    }

    private static GpuTextureView view(Identifier id) {
        Identifier path = Identifier.of(id.getNamespace(), "textures/mob_effect/" + id.getPath() + ".png");
        return ImagePipeline.load(path);
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void clear() {
        visibleRows.clear();
        rowAnims.clear();
        totals.clear();
        active.clear();
        appear = 0.0F;
        wasVisible = false;
        animInit = false;
        lastNanos = 0L;
    }
}
