package wtf.vexance;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.pathfinder.BaritoneTweaks;
import wtf.vexance.config.ClientInfo;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.fonts.Fonts;
import wtf.vexance.config.ProtectionInfo;
import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.configs.ConfigCodec;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.configs.ConfigStore;
import wtf.vexance.render.ThemeStore;
import wtf.vexance.render.hud.MediaPlayer;
import wtf.vexance.render.hud.Notifications;
import wtf.vexance.render.blur.KawasePipeline;
import wtf.vexance.render.shape.ShapePipeline;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.modules.impl.player.MissDetector;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.combat.neuro.Neuro;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;
import wtf.vexance.ui.MainMenuScreen;
import wtf.vexance.ui.MenuServers;
import wtf.vexance.ui.Modules;

public class VexanceClient implements ClientModInitializer {
    private static KeyBinding clickGuiKey;

    private static boolean autoloadPending;

    private static String recordedAddress = "";

    @Override
    public void onInitializeClient() {
        ConfigStore.load();
        ThemeStore.load();
        wtf.vexance.render.Warnings.auditTheme();
        wtf.vexance.render.image.ExternalAssets.downloadAsync();
        Neuro.initialize();
        autoloadPending = !ConfigStore.autoload.isBlank();
        System.out.println("[" + ClientInfo.clientName + "] " + ProtectionInfo.getUsername()
            + " / " + ProtectionInfo.getSubscription() + " / hwid " + ProtectionInfo.getUuid());

        clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vexance.clickgui",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyBinding.Category.create(Identifier.of("vexance", "main"))
        ));

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Modules.afterEntities(context);
        });

        WorldRenderEvents.END_MAIN.register(context -> {
            KawasePipeline.captureIfRequested(MinecraftClient.getInstance());
            Modules.endMain(context);

            ShapePipeline.flushBatch();
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            MissDetector.hit(entity);
            Modules.onAttack(entity);
            return ActionResult.PASS;
        });

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params,
            timestamp) -> {
            Notifications.mention(message, sender);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Notifications.mention(message, null);
        });

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            RotationManager.get().onClientTickStart();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (clickGuiKey.wasPressed()) {
                boolean clickGuiOpen = client.currentScreen instanceof ClickGuiScreenOld
                    || client.currentScreen instanceof ClickGuiModernScreen;

                if (!clickGuiOpen) {
                    client.setScreen(HudConfig.guiStyle == 1 ? new ClickGuiModernScreen()
                        : new ClickGuiScreenOld());
                    VexanceSounds.guiOpen();
                }
            }

            if (client.world == null && client.currentScreen instanceof TitleScreen) {
                client.setScreen(new MainMenuScreen());
            }

            ServerInfo joined = client.getCurrentServerEntry();

            if (joined != null && client.player != null && !joined.address.isBlank()
                && !joined.address.equals(recordedAddress)) {
                recordedAddress = joined.address;
                MenuServers.record(joined.name, joined.address);
            }

            client.getWindow().setTitle(ClientInfo.windowTitle());

            Modules.tick(client);
            BaritoneTweaks.tick(client);
            MediaPlayer.tick(client);
            Fonts.tick();

            if (autoloadPending && !Modules.all.isEmpty()) {
                autoloadPending = false;
                CloudConfigEntry entry = ConfigStore.byName(ConfigStore.autoload);

                if (entry != null) {
                    ConfigCodec.apply(entry.payload);
                    System.out.println("[Vexance] конфиг «" + entry.name
                        + "» подхвачен автозагрузкой");
                }
            }
        });
    }
}
