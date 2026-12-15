package wtf.vexance.render.hud;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;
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
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.ui.Modules;

public final class Notifications {
    private static final float radius = 14.0F;
    private static final float minWidth = 170.0F;

    private static float sidePadding() {
        return 8.0F;
    }

    private static float rowHeight() {
        return 35.0F;
    }

    private static float rowGap() {
        return 6.0F;
    }

    private static float iconSize() {
        return 15.0F;
    }

    private static float imageIconSize() {
        return 20.0F;
    }

    private static float timerDiameter() {
        return 13.0F;
    }

    private static float timerThickness() {
        return 1.8F;
    }

    private static float timerGap() {
        return 8.0F;
    }

    private static float iconGap() {
        return 8.0F;
    }

    private static float textSize() {
        return 13.0F;
    }

    private static float margin() {
        return 16.0F;
    }
    private static final float hold = 2.5F;
    private static final float scanInterval = 0.2F;
    private static final int maxToasts = 6;

    private static final Pattern authorPrefix =
        Pattern.compile("(?U)^(?:<([\\w]{2,16})>|([\\w]{2,16})\\s*:)");

    private static final char iconToggleOn = (char) 0xE155;
    private static final char iconToggleOff = (char) 0xE4F5;
    private static final char iconTotem = (char) 0xE301;
    private static final char iconMention = (char) 0xE0A4;
    private static final char iconDemo = (char) 0xE339;
    private static final char iconEffect = (char) 0xE2C3;

    private static final int onColor = 0xFF4BC98F;
    private static final int offColor = 0xFFDE6B7E;
    private static final int totemColor = 0xFFDE9B4B;
    private static final Identifier totemTextureId =
        Identifier.ofVanilla("textures/item/totem_of_undying.png");

    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private static final Map<String, Toast> toasts = new LinkedHashMap<>();
    private static final Map<Module, Boolean> toggles = new HashMap<>();
    private static final Map<StatusEffect, Integer> trackedEffects = new HashMap<>();
    private static final Map<String, Integer> trackedItems = new HashMap<>();
    private static boolean effectsReady;
    private static boolean itemsReady;
    private static boolean totemsReady;
    private static int trackedTotems;
    private static float scanTimer;

    private static long lastNanos;
    private static float frameDelta = 0.016F;

    private static float stackLeft;
    private static float stackTop;
    private static float stackWidth;
    private static float animLeft;
    private static float animTop;
    private static boolean animInit;

    private Notifications() {
    }

    private static final class Toast {
        final String key;
        final char icon;
        final int color;
        final String text;
        final String prefix;
        final String name;
        final GpuTextureView texture;
        final int gradientFirst;
        final int gradientSecond;
        float colY;
        float age = 0.0F;
        float appear = 0.0F;

        Toast(String key, char icon, int color, String text) {
            this(key, icon, color, text, "", "", null, 0, 0);
        }

        Toast(String key, char icon, int color, String text, String prefix, String name,
            GpuTextureView texture, int gradientFirst, int gradientSecond) {
            this.key = key;
            this.icon = icon;
            this.color = color;
            this.text = text;
            this.prefix = prefix;
            this.name = name;
            this.texture = texture;
            this.gradientFirst = gradientFirst;
            this.gradientSecond = gradientSecond;
            this.colY = Float.NaN;
        }
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            toasts.clear();
            toggles.clear();

            if (client.player == null || client.world == null) {
                clearWatchers();
            }

            animInit = false;
            lastNanos = 0L;
            return;
        }

        if (!HudConfig.notificationsEnabled || !HudConfig.hudEnabled) {
            clearWatchers();
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        frameDelta = delta;

        watchToggles();
        watchEffectsAndItems(client);

        if (textFont == null || iconFont == null) {
            textFont = Msdf.font("unbounded");
            iconFont = Msdf.font("icons");
        }

        if (textFont == null || iconFont == null
            || !textFont.isLoaded() || !iconFont.isLoaded()) {
            return;
        }

        tick(client);
    }

    public static void post(char icon, int color, String text) {
        enqueue(new Toast(text, icon, color, text));
    }

    private static void enqueue(Toast toast) {
        Toast existing = toasts.get(toast.key);

        if (existing != null) {
            existing.age = 0.0F;
            existing.appear = 0.0F;
            return;
        }

        while (toasts.size() >= maxToasts) {
            Iterator<Toast> iterator = toasts.values().iterator();
            iterator.next();
            iterator.remove();
        }

        toasts.put(toast.key, toast);
        VexanceSounds.notification();
    }

    public static void mention(Text message, GameProfile sender) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;

        if (player == null || message == null
            || !HudConfig.notificationsEnabled || !HudConfig.hudEnabled) {
            return;
        }

        String nick = player.getGameProfile().name();
        String raw = message.getString();

        if (nick == null || !raw.toLowerCase().contains(nick.toLowerCase())) {
            return;
        }

        if (sender != null && !player.getGameProfile().id().equals(sender.id())) {
            post(iconMention, Theme.accent(), "Вас упомянул " + sender.name() + " в чате");
            return;
        }

        String author = messageAuthor(raw);

        if (author != null && !author.equalsIgnoreCase(nick)) {
            post(iconMention, Theme.accent(), "Вас упомянул " + author + " в чате");
        }
    }

    private static String messageAuthor(String raw) {
        Matcher matcher = authorPrefix.matcher(raw.trim());

        if (!matcher.find()) {
            return null;
        }

        return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
    }

    private static void watchToggles() {
        for (Module module : Modules.all) {
            boolean current = module.enabled;
            Boolean last = toggles.get(module);

            if (last != null && last.booleanValue() != current) {
                post(current ? iconToggleOn : iconToggleOff,
                    current ? onColor : offColor,
                    "Модуль " + module.name + (current ? " включен" : " выключен"));
            }

            toggles.put(module, current);
        }
    }

    private static void clearWatchers() {
        trackedEffects.clear();
        trackedItems.clear();
        effectsReady = false;
        itemsReady = false;
        totemsReady = false;
        trackedTotems = 0;
        scanTimer = 0.0F;
    }

    private static void watchEffectsAndItems(MinecraftClient client) {
        if (client.player == null) {
            clearWatchers();
            return;
        }

        NotificationItems.initialize();
        scanTimer += frameDelta;

        if (scanTimer < scanInterval) {
            return;
        }

        scanTimer = 0.0F;
        watchEffects(client);
        watchItems(client);
    }

    private static void watchEffects(MinecraftClient client) {
        Map<StatusEffect, Integer> currentEffects = new HashMap<>();

        for (StatusEffectInstance instance : client.player.getStatusEffects()) {
            StatusEffect type = instance.getEffectType().value();
            int amplifier = instance.getAmplifier();
            currentEffects.put(type, amplifier);

            if (effectsReady) {
                Integer previous = trackedEffects.get(type);

                if (previous == null || amplifier > previous) {
                    postEffect(instance);
                }
            }
        }

        trackedEffects.clear();
        trackedEffects.putAll(currentEffects);
        effectsReady = true;
    }

    private static void postEffect(StatusEffectInstance instance) {
        StatusEffect type = instance.getEffectType().value();
        Identifier effectId = Registries.STATUS_EFFECT.getId(type);

        if (effectId == null) {
            return;
        }

        Identifier textureId = Identifier.of(effectId.getNamespace(),
            "textures/mob_effect/" + effectId.getPath() + ".png");
        GpuTextureView texture = ImagePipeline.load(textureId);
        int effectColor = type.getColor() | 0xFF000000;
        int gradientFirst = raisedColor(effectColor);
        int gradientSecond = Ui.mix(gradientFirst, 0xFFFFFFFF, 0.35F);
        String label = Text.translatable(instance.getTranslationKey()).getString().trim();
        int amplifier = instance.getAmplifier();
        String name = amplifier > 0 ? label + " " + roman(amplifier + 1) : label;
        String prefix = "Получен эффект ";
        String text = prefix + name;
        char icon = texture == null ? iconEffect : (char) 0;
        int color = texture == null ? effectColor : gradientFirst;

        enqueue(new Toast(text, icon, color, text, prefix, name, texture,
            gradientFirst, gradientSecond));
    }

    private static void watchItems(MinecraftClient client) {
        Map<String, Integer> currentItems = new HashMap<>();
        Map<String, NotificationItems.Entry> foundEntries = new HashMap<>();
        int currentTotems = 0;

        for (int slot = 0; slot < client.player.getInventory().size(); slot++) {
            ItemStack stack = client.player.getInventory().getStack(slot);

            if (stack.isEmpty()) {
                continue;
            }

            if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
                currentTotems += stack.getCount();
            }

            NotificationItems.Entry entry = NotificationItems.find(
                stack.getName().getString().trim());

            if (entry == null) {
                continue;
            }

            currentItems.merge(entry.itemName(), stack.getCount(), Integer::sum);
            foundEntries.put(entry.itemName(), entry);
        }

        if (itemsReady) {
            for (Map.Entry<String, Integer> currentEntry : currentItems.entrySet()) {
                int previousCount = trackedItems.getOrDefault(currentEntry.getKey(), 0);

                if (currentEntry.getValue() > previousCount) {
                    postItem(foundEntries.get(currentEntry.getKey()));
                }
            }
        }

        if (totemsReady && currentTotems < trackedTotems
            && client.player.getHealth() > 0.0F && !client.player.isDead()) {
            postTotem("Вы потеряли тотем");
        }

        trackedTotems = currentTotems;
        totemsReady = true;
        trackedItems.clear();
        trackedItems.putAll(currentItems);
        itemsReady = true;
    }

    private static void postItem(NotificationItems.Entry entry) {
        if (entry == null) {
            return;
        }

        String prefix = "Получен предмет ";
        String text = prefix + entry.itemName();

        enqueue(new Toast(text, (char) 0, entry.gradientFirst(), text, prefix,
            entry.itemName(), entry.texture(), entry.gradientFirst(), entry.gradientSecond()));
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

    private static int raisedColor(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        int channelMaximum = Math.max(red, Math.max(green, blue));

        if (channelMaximum == 0 || channelMaximum >= 170) {
            return 0xFF000000 | color & 0xFFFFFF;
        }

        float factor = 170.0F / channelMaximum;
        int raisedRed = Math.min(255, Math.round(red * factor));
        int raisedGreen = Math.min(255, Math.round(green * factor));
        int raisedBlue = Math.min(255, Math.round(blue * factor));
        return 0xFF000000 | raisedRed << 16 | raisedGreen << 8 | raisedBlue;
    }

    public static void totem(String name) {
        if (name == null || !HudConfig.notificationsEnabled || !HudConfig.hudEnabled) {
            return;
        }

        postTotem("Игрок " + name + " потерял тотем");
    }

    private static void postTotem(String text) {
        GpuTextureView texture = ImagePipeline.load(totemTextureId);

        if (texture == null) {
            post(iconTotem, totemColor, text);
            return;
        }

        String prefix = text.startsWith("Вы ") ? "Вы " : "Игрок ";
        String name = text.substring(prefix.length());
        enqueue(new Toast(text, (char) 0, totemColor, text, prefix, name, texture,
            totemColor, Ui.mix(totemColor, 0xFFFFFFFF, 0.35F)));
    }

    private static void tick(MinecraftClient client) {
        boolean chat = client.currentScreen instanceof ChatScreen;
        List<Toast> visible = new ArrayList<>();
        Iterator<Toast> iterator = toasts.values().iterator();

        while (iterator.hasNext()) {
            Toast toast = iterator.next();
            boolean chatDemo = toast.key.equals("demo");
            boolean dying = chatDemo ? !chat : toast.age > hold;
            float target = dying ? 0.0F : 1.0F;

            toast.appear = Motion.damp(toast.appear, target, 9.0F, frameDelta);

            if (dying && toast.appear < 0.02F) {
                iterator.remove();
                continue;
            }

            if (chatDemo) {
                if (!chat) {
                    toast.age = hold;
                }
            } else {
                toast.age += frameDelta;
            }

            visible.add(toast);
        }

        if (toasts.size() > 1 && toasts.containsKey("demo")) {
            toasts.remove("demo");
        }

        if (chat && visible.isEmpty() && !toasts.containsKey("demo")) {
            toasts.put("demo", new Toast("demo", iconDemo, 0, "Привет, я уведомление!"));
        }

        if (!visible.isEmpty()) {
            Matrix4f matrix = RenderUtil.projection();
            RenderUtil.submit(() -> draw(matrix, visible));
        }
    }

    private static void draw(Matrix4f matrix, List<Toast> visible) {
        float scale = HudSkin.scale();
        float maxWidth = 0.0F;

        for (Toast toast : visible) {
            maxWidth = Math.max(maxWidth, rowWidth(toast));
        }

        float screenHeight = RenderUtil.scaledHeight();
        float screenWidth = RenderUtil.scaledWidth();
        float height = visible.size() * rowHeight() * scale
            + (visible.size() - 1) * rowGap() * scale;
        float totalH = height;

        HudLayout.installIfAbsent("notifications", Slot.screen(Corner.topRight,
            margin() * scale, margin() * scale));

        float[] slotPos = HudLayout.resolve("notifications", maxWidth, totalH,
            screenWidth, screenHeight);
        float targetLeft = slotPos[0];
        float targetTop = slotPos[1];

        if (!animInit || HudDrag.active("notifications")) {
            animLeft = targetLeft;
            animTop = targetTop;
            animInit = true;
        } else {
            animLeft = Motion.damp(animLeft, targetLeft, 16.0F, frameDelta);
            animTop = Motion.damp(animTop, targetTop, 16.0F, frameDelta);
        }

        stackLeft = animLeft;
        stackTop = animTop;
        stackWidth = maxWidth;
        HudLayout.report("notifications", stackLeft, stackTop, stackWidth, totalH);

        float rowStep = rowHeight() * scale + rowGap() * scale;
        float rowTop = stackTop;

        for (int i = 0; i < visible.size(); i++) {
            Toast toast = visible.get(i);
            float targetY = rowTop + i * rowStep;

            if (Float.isNaN(toast.colY)) {
                toast.colY = targetY;
            } else {
                toast.colY = Motion.damp(toast.colY, targetY, 16.0F, frameDelta);
            }

            float ease = smooth(toast.appear);
            float drawY = toast.colY - (1.0F - ease) * 10.0F * scale;
            float width = rowWidth(toast);
            float x = stackLeft + stackWidth - width;

            drawToast(matrix, toast, x, drawY, width, rowHeight() * scale, ease, scale);
        }
    }

    private static void drawToast(Matrix4f matrix, Toast toast, float x, float y,
        float width, float height, float fade, float scale) {
        if (fade <= 0.004F) {
            return;
        }

        float round = radius * scale;

        if (toast.gradientFirst != 0 && toast.gradientSecond != 0) {
            RenderUtil.drawHorizontalGradient(matrix, x, y, width, height, round,
                Ui.withAlpha(toast.gradientFirst, Math.round(210.0F * fade)),
                Ui.withAlpha(toast.gradientSecond, Math.round(210.0F * fade)));
            float inset = 1.5F * scale;
            HudSkin.drawPanel(matrix, x + inset, y + inset, width - inset * 2.0F,
                height - inset * 2.0F, Math.max(0.0F, round - inset), fade);
        } else {
            HudSkin.drawPanel(matrix, x, y, width, height, round, fade);
        }

        float centerY = y + height / 2.0F;
        int color = toast.color == 0 ? Theme.accent() : toast.color;
        float iconX = x + sidePadding() * scale;
        float currentIconSize = (toast.texture != null ? imageIconSize() : iconSize()) * scale;

        if (toast.texture != null) {
            ImagePipeline.drawTexture(toast.texture, matrix, iconX,
                centerY - currentIconSize / 2.0F, currentIconSize, currentIconSize,
                3.0F * scale, fade);
        } else if (toast.icon != 0) {
            Ui.glyph(matrix, iconFont, String.valueOf(toast.icon),
                iconX + currentIconSize / 2.0F, centerY, currentIconSize,
                Ui.withAlpha(color, Math.round(240.0F * fade)));
        }

        float textX = iconX + currentIconSize + iconGap() * scale;
        float currentTextSize = textSize() * scale;
        float textTop = Ui.textTop(textFont, centerY, currentTextSize);

        if (!toast.name.isEmpty()) {
            Ui.text(matrix, textFont, toast.prefix, textX, textTop, currentTextSize,
                Ui.withAlpha(Theme.hudText(), Math.round(235.0F * fade)));
            float nameX = textX + Ui.width(textFont, toast.prefix, currentTextSize);
            drawGradientText(matrix, toast.name, nameX, textTop, currentTextSize,
                toast.gradientFirst, toast.gradientSecond, fade);
        } else {
            Ui.text(matrix, textFont, toast.text, textX, textTop, currentTextSize,
                Ui.withAlpha(Theme.hudText(), Math.round(235.0F * fade)));
        }

        if (!toast.key.equals("demo")) {
            drawTimer(matrix, toast, x, width, centerY, fade, scale);
        }
    }

    private static void drawTimer(Matrix4f matrix, Toast toast, float x, float width,
        float centerY, float fade, float scale) {
        float timerRadius = timerDiameter() * scale / 2.0F;
        float timerX = x + width - sidePadding() * scale - timerRadius;
        float progress = Math.max(0.0F, Math.min(1.0F, 1.0F - toast.age / hold));

        RenderUtil.drawRing(matrix, timerX, centerY, timerRadius, timerThickness() * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(51.0F * fade)));
        RenderUtil.drawArc(matrix, timerX, centerY, timerRadius, timerThickness() * scale,
            progress, Ui.withAlpha(Theme.hudText(), Math.round(220.0F * fade)));
    }

    private static void drawGradientText(Matrix4f matrix, String value, float x, float textTop,
        float size, int gradientFirst, int gradientSecond, float fade) {
        if (gradientFirst == 0 || gradientSecond == 0) {
            Ui.text(matrix, textFont, value, x, textTop, size,
                Ui.withAlpha(Theme.hudText(), Math.round(235.0F * fade)));
            return;
        }

        float totalWidth = Ui.width(textFont, value, size);
        float cursorX = x;
        double currentSeconds = System.nanoTime() / 1.0E9;

        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            String characterText = String.valueOf(character);
            float characterWidth = Ui.width(textFont, characterText, size);

            if (character != ' ') {
                float fraction = totalWidth > 0.0F ? (cursorX - x) / totalWidth : 0.0F;
                float phase = (float) ((currentSeconds / 3.0 + fraction) % 1.0);
                int characterColor = phase < 0.5F
                    ? Ui.mix(gradientFirst, gradientSecond, phase * 2.0F)
                    : Ui.mix(gradientSecond, gradientFirst, (phase - 0.5F) * 2.0F);
                Ui.text(matrix, textFont, characterText, cursorX, textTop, size,
                    Ui.withAlpha(characterColor, Math.round(255.0F * fade)));
            }

            cursorX += characterWidth;
        }
    }

    private static float rowWidth(Toast toast) {
        float scale = HudSkin.scale();
        float textWidth = Ui.width(textFont, toast.text, textSize() * scale);
        float currentIconSize = toast.texture != null ? imageIconSize() : iconSize();
        float timerWidth = toast.key.equals("demo") ? 0.0F
            : (timerDiameter() + timerGap()) * scale;
        float width = sidePadding() * scale + currentIconSize * scale + iconGap() * scale
            + textWidth + timerWidth + sidePadding() * scale;
        return Math.max(width, minWidth * scale);
    }

    private static float smooth(float phase) {
        phase = Math.max(0.0F, Math.min(1.0F, phase));
        return phase * phase * (3.0F - 2.0F * phase);
    }
}
