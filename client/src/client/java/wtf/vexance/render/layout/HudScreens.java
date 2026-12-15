package wtf.vexance.render.layout;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import org.joml.Matrix4f;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.hud.Cooldowns;
import wtf.vexance.render.hud.Crosshair;
import wtf.vexance.render.hud.EditHint;
import wtf.vexance.render.hud.Effects;
import wtf.vexance.render.hud.HitMarker;
import wtf.vexance.render.hud.HotBar;
import wtf.vexance.render.hud.Keybinds;
import wtf.vexance.render.hud.MediaPlayer;
import wtf.vexance.render.hud.Notifications;
import wtf.vexance.render.hud.Scoreboard;
import wtf.vexance.render.hud.Stafflist;
import wtf.vexance.render.hud.TargetHud;
import wtf.vexance.render.hud.TntTimer;
import wtf.vexance.render.hud.Watermark;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;

public final class HudScreens {
    private static boolean hudDrawnEarly;

    private HudScreens() {
    }

    public static boolean visible(Screen screen) {
        return screen == null
            || screen instanceof ChatScreen
            || screen instanceof ClickGuiModernScreen
            || screen instanceof ClickGuiScreenOld
            || screen instanceof GameMenuScreen;
    }

    public static boolean editable(Screen screen) {
        return screen instanceof ChatScreen;
    }

    public static boolean underScreen(Screen screen) {
        return screen instanceof ClickGuiModernScreen
            || screen instanceof ClickGuiScreenOld
            || screen instanceof GameMenuScreen;
    }

    public static boolean hotbar(Screen screen) {
        return !(screen instanceof GameMenuScreen);
    }

    public static void drawBeforeScreen(Screen screen) {
        if (hudDrawnEarly || !underScreen(screen)) {
            return;
        }

        hudDrawnEarly = true;
        Matrix4f matrix = RenderUtil.projection();

        if (hotbar(screen)) {
            RenderUtil.hudLayer = true;
            HotBar.renderBackdrop(matrix);
            RenderUtil.hudLayer = false;
        }

        renderHud(matrix);
        RenderUtil.flush(true);
    }

    public static boolean takeEarlyHud() {
        boolean drawn = hudDrawnEarly;
        hudDrawnEarly = false;
        return drawn;
    }

    public static void renderHud(Matrix4f matrix) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean tabOpen = client.currentScreen == null && client.options.playerListKey.isPressed();
        boolean chatOpen = client.currentScreen instanceof ChatScreen;
        RenderUtil.hudLayer = true;

        if (client.currentScreen == null) {
            Crosshair.render();
        }

        if (!tabOpen) {
            if (!chatOpen) {
                HitMarker.render();
            }

            Watermark.render();
            Keybinds.render();
            TntTimer.render();
            MediaPlayer.render();
            Effects.render();
            Stafflist.render();
            Cooldowns.render();
            Scoreboard.render();

            TargetHud.render();
            Notifications.render();
            EditHint.render();
        }

        if (hotbar(client.currentScreen)) {
            HotBar.renderOverlay(matrix);
        }

        RenderUtil.hudLayer = false;
    }
}
