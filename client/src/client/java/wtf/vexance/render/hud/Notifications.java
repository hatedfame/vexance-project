package wtf.vexance.render.hud;

import com.mojang.authlib.GameProfile;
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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;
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
    private static final int maxToasts = 6;

    private static final Pattern authorPrefix =
        Pattern.compile("(?U)^(?:<([\\w]{2,16})>|([\\w]{2,16})\\s*:)");

    private static final char iconToggleOn = (char) 0xE155;
    private static final char iconToggleOff = (char) 0xE4F5;
    private static final char iconTotem = (char) 0xE301;
    private static final char iconMention = (char) 0xE0A4;
    private static final char iconDemo = (char) 0xE339;

    private static final int onColor = 0xFF4BC98F;
    private static final int offColor = 0xFFDE6B7E;
    private static final int totemColor = 0xFFDE9B4B;

    private static MsdfFont textFont;
    private static MsdfFont iconFont;

    private static final Map<String, Toast> toasts = new LinkedHashMap<>();
    private static final Map<Module, Boolean> toggles = new HashMap<>();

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
        float colY;
        float age = 0.0F;
        float appear = 0.0F;

        Toast(String key, char icon, int color, String text) {
            this.key = key;
            this.icon = icon;
            this.color = color;
            this.text = text;
            this.colY = Float.NaN;
        }
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.visible(client.currentScreen)) {
            toasts.clear();
            toggles.clear();
            animInit = false;
            lastNanos = 0L;
            return;
        }

        if (!HudConfig.notificationsEnabled || !HudConfig.hudEnabled) {
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        frameDelta = delta;

        watchToggles();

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
        Toast existing = toasts.get(text);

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

        toasts.put(text, new Toast(text, icon, color, text));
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

    public static void totem(String name) {
        if (name == null || !HudConfig.notificationsEnabled || !HudConfig.hudEnabled) {
            return;
        }

        post(iconTotem, totemColor, "Игрок " + name + " потерял тотем");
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
        HudSkin.drawPanel(matrix, x, y, width, height, round, fade);

        float centerY = y + height / 2.0F;
        int color = toast.color == 0 ? Theme.accent() : toast.color;
        float iconX = x + sidePadding() * scale;

        Ui.glyph(matrix, iconFont, String.valueOf(toast.icon), iconX + iconSize() * scale / 2.0F,
            centerY, iconSize() * scale, Ui.withAlpha(color, Math.round(240.0F * fade)));

        float textX = iconX + iconSize() * scale + iconGap() * scale;
        Ui.text(matrix, textFont, toast.text, textX,
            Ui.textTop(textFont, centerY, textSize() * scale), textSize() * scale,
            Ui.withAlpha(Theme.hudText(), Math.round(235.0F * fade)));
    }

    private static float rowWidth(Toast toast) {
        float scale = HudSkin.scale();
        float textWidth = Ui.width(textFont, toast.text, textSize() * scale);
        float width = sidePadding() * scale + iconSize() * scale + iconGap() * scale
            + textWidth + sidePadding() * scale;
        return Math.max(width, minWidth * scale);
    }

    private static float smooth(float phase) {
        phase = Math.max(0.0F, Math.min(1.0F, phase));
        return phase * phase * (3.0F - 2.0F * phase);
    }
}
