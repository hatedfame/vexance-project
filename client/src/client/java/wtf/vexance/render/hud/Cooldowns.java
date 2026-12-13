package wtf.vexance.render.hud;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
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

public final class Cooldowns {
    private static final float panelRadius = 14.0F;
    private static final float panelPadding = 8.0F;
    private static final float headerHeight = 22.0F;
    private static final float headerIconSize = 15.0F;
    private static final float headerIconGap = 7.0F;
    private static final float headerIconCenterY = 8.5F;
    private static final float dividerOffset = 17.0F;
    private static final float titleSize = 13.0F;
    private static final float minWidth = 150.0F;
    private static final float rowHeight = 24.0F;
    private static final float nameSize = 13.0F;
    private static final float maxNameWidth = 132.0F;
    private static final float itemIconSize = 18.0F;
    private static final float iconGap = 8.0F;
    private static final float nameGap = 10.0F;
    private static final float chipTextSize = 11.0F;
    private static final float chipHeight = 16.0F;
    private static final float chipRadius = 5.0F;
    private static final float chipSidePadding = 4.0F;
    private static final float minChipWidth = 16.0F;
    private static final float progressBarHeight = 2.0F;
    private static final float progressBarGap = 3.0F;
    private static final float iconRadius = 3.0F;
    private static final char panelIcon = (char) 0xE1C6;

    private static final Identifier demoGroup = Identifier.of("minecraft", "ender_pearl");
    private static final float demoProgress = 0.38F;

    private static MsdfFont textFont;
    private static MsdfFont iconFont;
    private static SpriteAtlasTexture itemsAtlas;

    private static final Map<Identifier, Integer> durations = new HashMap<>();

    private static final Map<Identifier, Item> items = new HashMap<>();
    private static final Map<Identifier, ItemStack> stacks = new HashMap<>();
    private static final Map<Identifier, String> names = new HashMap<>();
    private static final Map<Identifier, Icon> icons = new HashMap<>();

    private static final Map<String, Row> track = new HashMap<>();
    private static final Map<String, Float> rowAnim = new HashMap<>();
    private static final List<String> stored = new ArrayList<>();

    private static float appear;
    private static long lastNanos;
    private static float frameDelta = 0.016F;

    private static float animCenterX;
    private static float animY;
    private static boolean animInit;

    private Cooldowns() {
    }

    private static final class Icon {
        final GpuTextureView view;
        final float u0;
        final float v0;
        final float u1;
        final float v1;

        Icon(GpuTextureView view, float u0, float v0, float u1, float v1) {
            this.view = view;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }
    }

    private static final class Row {
        final Identifier group;
        final String name;
        final float progress;
        final String timeText;
        final boolean low;

        Row(Identifier group, String name, float progress, String timeText, boolean low) {
            this.group = group;
            this.name = name;
            this.progress = progress;
            this.timeText = timeText;
            this.low = low;
        }
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            appear = 0.0F;
            rowAnim.clear();
            stored.clear();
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

        boolean chat = client.currentScreen instanceof ChatScreen;
        List<Row> rows = HudConfig.cooldownsEnabled && HudConfig.hudEnabled
            && client.world != null && client.player != null ? collect(client) : List.of();

        if (rows.isEmpty() && chat) {
            rows = List.of(demoRow());
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        frameDelta = delta;

        animate(rows, delta);

        boolean anyVisible = !rows.isEmpty() || (!chat && !stored.isEmpty());
        appear = Motion.damp(appear, anyVisible ? 1.0F : 0.0F, 9.0F, delta);

        if (appear < 0.02F && stored.isEmpty()) {
            appear = 0.0F;
            return;
        }

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));
    }

    public static void started(Identifier group, int ticks) {
        durations.put(group, Math.max(1, ticks));
    }

    public static void finished(Identifier group) {
        durations.remove(group);
    }

    private static List<Row> collect(MinecraftClient client) {
        ItemCooldownManager manager = client.player.getItemCooldownManager();
        List<Row> rows = new ArrayList<>();

        for (Identifier group : List.copyOf(durations.keySet())) {
            ItemStack stack = exemplar(group);

            if (stack == null) {
                continue;
            }

            float progress = clamp(manager.getCooldownProgress(stack, 0.0F), 0.0F, 1.0F);

            if (progress <= 0.005F) {
                durations.remove(group);
                continue;
            }

            float seconds = progress * durations.get(group) / 20.0F;
            rows.add(new Row(group, nameOf(group), progress,
                seconds >= 10.0F ? Math.round(seconds) + "с"
                    : String.format("%.1fс", seconds), seconds <= 3.0F));
        }

        rows.sort((left, right) -> left.name.compareToIgnoreCase(right.name));
        return rows;
    }

    private static Row demoRow() {
        return new Row(demoGroup, nameOf(demoGroup), demoProgress, "0.4с", false);
    }

    private static void animate(List<Row> rows, float delta) {
        Map<String, Row> next = new LinkedHashMap<>();

        for (Row row : rows) {
            next.put(row.group.toString(), row);
        }

        Set<String> ids = new HashSet<>(rowAnim.keySet());
        ids.addAll(next.keySet());

        for (String id : ids) {
            float current = rowAnim.getOrDefault(id, 0.0F);
            current = Motion.damp(current, next.containsKey(id) ? 1.0F : 0.0F, 11.0F, delta);

            if (current < 0.02F && !next.containsKey(id)) {
                rowAnim.remove(id);
            } else {
                rowAnim.put(id, current);
            }
        }

        for (Map.Entry<String, Row> entry : next.entrySet()) {
            track.put(entry.getKey(), entry.getValue());
        }

        for (String id : List.copyOf(track.keySet())) {
            if (!rowAnim.containsKey(id)) {
                track.remove(id);
            }
        }

        stored.clear();
        stored.addAll(next.keySet());

        for (String id : rowAnim.keySet()) {
            if (!next.containsKey(id) && track.containsKey(id)) {
                stored.add(id);
            }
        }

        stored.sort((left, right) -> {
            Row leftRow = track.get(left);
            Row rightRow = track.get(right);

            if (leftRow == null || rightRow == null) {
                return 0;
            }

            return leftRow.name.compareToIgnoreCase(rightRow.name);
        });
    }

    private static void draw(Matrix4f matrix) {
        float scale = HudSkin.scale();
        float ease = smooth(appear);
        float pad = panelPadding * scale;
        float rowPitch = rowHeight * scale;
        float namePixels = nameSize * scale;
        float chipTextPixels = chipTextSize * scale;

        float rowsHeight = 0.0F;
        float contentWidth = 0.0F;

        for (String id : stored) {
            float anim = smooth(rowAnim.getOrDefault(id, 0.0F));
            Row row = track.get(id);

            if (anim >= 0.02F) {
                rowsHeight += rowPitch * anim;
            }

            if (row != null) {
                contentWidth = Math.max(contentWidth,
                    rowContentWidth(row, namePixels, chipTextPixels, scale));
            }
        }

        float width = Math.max(minWidth * scale, pad * 2.0F + contentWidth);
        float panelHeight = pad * 2.0F + headerHeight * scale + rowsHeight;
        float screenWidth = RenderUtil.scaledWidth();
        float screenHeight = RenderUtil.scaledHeight();

        HudLayout.installIfAbsent("cooldowns", Slot.screen(Corner.bottomCenter,
            0.0F, 86.0F * scale));

        float[] slotPos = HudLayout.resolve("cooldowns", width, panelHeight,
            screenWidth, screenHeight);
        float half = width / 2.0F;
        float targetCenterX = clamp(slotPos[0] + half, half,
            Math.max(half, screenWidth - half));
        float targetY = clamp(slotPos[1], 0.0F,
            Math.max(0.0F, screenHeight - panelHeight));
        targetY += (1.0F - ease) * 10.0F * scale;

        if (!animInit || HudDrag.active("cooldowns")) {
            animCenterX = targetCenterX;
            animY = targetY;
            animInit = true;
        } else {
            animCenterX = Motion.damp(animCenterX, targetCenterX, 16.0F, frameDelta);
            animY = Motion.damp(animY, targetY, 16.0F, frameDelta);
        }

        float x = animCenterX - half;
        float y = animY;
        HudLayout.report("cooldowns", x, y, width, panelHeight);

        HudSkin.drawPanel(matrix, x, y, width, panelHeight, panelRadius * scale, ease);
        drawHeader(matrix, x, y, width, scale, ease);

        float rowTop = y + pad + headerHeight * scale;
        float contentWidthPixels = width - pad * 2.0F;

        for (String id : stored) {
            float anim = smooth(rowAnim.getOrDefault(id, 0.0F));

            if (anim < 0.02F) {
                continue;
            }

            Row row = track.get(id);

            if (row != null) {
                drawRow(matrix, row, x + pad, rowTop, contentWidthPixels, rowPitch,
                    ease * anim, scale);
            }

            rowTop += rowPitch * anim;
        }
    }

    private static void drawHeader(Matrix4f matrix, float x, float y, float width,
        float scale, float alpha) {
        float pad = panelPadding * scale;
        float icon = headerIconSize * scale;
        float centerY = y + pad + headerIconCenterY * scale;

        Ui.glyph(matrix, iconFont, String.valueOf(panelIcon), x + pad + icon / 2.0F, centerY, icon,
            Ui.withAlpha(Theme.hudText(), Math.round(191.0F * alpha)));
        Ui.text(matrix, textFont, "Кулдауны", x + pad + icon + headerIconGap * scale,
            Ui.textTop(textFont, centerY, titleSize * scale), titleSize * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(255.0F * alpha)));

        RenderUtil.drawRoundedRect(matrix, x + pad, y + pad + dividerOffset * scale,
            width - pad * 2.0F, 1.0F * scale, 0.0F,
            Ui.withAlpha(Theme.hudText(), Math.round(36.0F * alpha)));
    }

    private static void drawRow(Matrix4f matrix, Row row, float x, float rowTop,
        float width, float rowPixels, float alpha, float scale) {
        if (alpha <= 0.001F) {
            return;
        }

        float icon = itemIconSize * scale;
        float barHeight = progressBarHeight * scale;
        float barY = rowTop + rowPixels - barHeight - progressBarGap * scale;
        float centerY = rowTop + (barY - rowTop) / 2.0F;
        float iconY = centerY - icon / 2.0F;
        Icon sprite = iconOf(row.group);

        if (sprite != null) {
            ImagePipeline.drawRegion(sprite.view, matrix, x, iconY, icon, icon,
                sprite.u0, sprite.v0, sprite.u1, sprite.v1, iconRadius * scale, alpha);
        } else {
            RenderUtil.drawRoundedRect(matrix, x, iconY, icon, icon, iconRadius * scale,
                Ui.withAlpha(Theme.hudKeyBg(), Math.round(255.0F * alpha)));
        }

        float bodyX = x + icon + iconGap * scale;
        float chipTextPixels = chipTextSize * scale;
        float chipPixels = measureChipWidth(row.timeText, chipTextPixels, scale);
        float chipX = x + width - chipPixels;
        float chipHeightPixels = chipHeight * scale;
        float chipY = centerY - chipHeightPixels / 2.0F;
        float namePixels = nameSize * scale;
        float nameLimit = Math.max(0.0F, chipX - nameGap * scale - bodyX);
        String nameText = Ui.ellipsize(textFont, row.name, namePixels, nameLimit);

        Ui.text(matrix, textFont, nameText, bodyX,
            Ui.textTop(textFont, centerY, namePixels), namePixels,
            Ui.withAlpha(Theme.hudText(), Math.round(230.0F * alpha)));

        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipPixels, chipHeightPixels,
            chipRadius * scale, Ui.withAlpha(Theme.hudText(), Math.round(36.0F * alpha)));
        float timeWidth = Ui.width(textFont, row.timeText, chipTextPixels);
        Ui.text(matrix, textFont, row.timeText, chipX + (chipPixels - timeWidth) / 2.0F,
            Ui.textTop(textFont, centerY, chipTextPixels), chipTextPixels,
            Ui.withAlpha(Theme.hudText(), Math.round(255.0F * alpha)));

        float barWidth = x + width - bodyX;
        RenderUtil.drawRoundedRect(matrix, bodyX, barY, barWidth, barHeight, barHeight / 2.0F,
            Ui.withAlpha(Theme.hudText(), Math.round(38.0F * alpha)));
        float fill = barWidth * clamp(row.progress, 0.0F, 1.0F);

        if (fill > 0.5F) {
            RenderUtil.drawRoundedRect(matrix, bodyX, barY, Math.max(barHeight, fill), barHeight,
                barHeight / 2.0F,
                Ui.withAlpha(row.low ? Theme.danger() : Theme.hudText(), Math.round(255.0F * alpha)));
        }
    }

    private static float rowContentWidth(Row row, float namePixels, float chipTextPixels,
        float scale) {
        float nameWidth = Math.min(Ui.width(textFont, row.name, namePixels), maxNameWidth * scale);
        return itemIconSize * scale + iconGap * scale + nameWidth + nameGap * scale
            + measureChipWidth(row.timeText, chipTextPixels, scale);
    }

    private static float measureChipWidth(String timeText, float chipTextPixels, float scale) {
        return Math.max(minChipWidth * scale,
            Ui.width(textFont, timeText, chipTextPixels) + chipSidePadding * 2.0F * scale);
    }

    private static ItemStack exemplar(Identifier group) {
        if (!items.containsKey(group) && MinecraftClient.getInstance().player != null) {
            items.put(group, scanGroup(group));
        }

        Item item = items.get(group);

        if (item == null) {
            return null;
        }

        return stacks.computeIfAbsent(group, key -> new ItemStack(item));
    }

    private static Item scanGroup(Identifier group) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null) {
            return null;
        }

        ItemCooldownManager manager = client.player.getItemCooldownManager();

        for (Item candidate : Registries.ITEM) {
            if (manager.getGroup(new ItemStack(candidate)).equals(group)) {
                return candidate;
            }
        }

        return null;
    }

    private static String nameOf(Identifier group) {
        return names.computeIfAbsent(group, key -> {
            ItemStack stack = exemplar(key);
            return stack == null ? key.getPath() : stack.getName().getString();
        });
    }

    private static Icon iconOf(Identifier group) {
        if (icons.containsKey(group)) {
            return icons.get(group);
        }

        Item item = items.get(group);

        if (item == null) {
            return null;
        }

        MinecraftClient client = MinecraftClient.getInstance();

        if (itemsAtlas == null) {
            try {
                itemsAtlas = client.getAtlasManager()
                    .getAtlasTexture(Identifier.of("minecraft", "items"));
            } catch (Exception exception) {
                return null;
            }
        }

        Identifier itemId = Registries.ITEM.getId(item);

        try {
            Sprite sprite = itemsAtlas.getSprite(Identifier.of(itemId.getNamespace(),
                "item/" + itemId.getPath()));
            Icon fresh = new Icon(itemsAtlas.getGlTextureView(), sprite.getMinU(),
                sprite.getMinV(), sprite.getMaxU(), sprite.getMaxV());
            icons.put(group, fresh);
            return fresh;
        } catch (Exception exception) {
            icons.put(group, null);
            return null;
        }
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
