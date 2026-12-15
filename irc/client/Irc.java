package wtf.vexance.modules.impl.player;

import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.IrcConfig;
import wtf.vexance.irc.IrcService;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Irc extends Module {
    public static final String relayUrl = "https://vexance.vercel.app";

    public Irc() {
        super(3, "Irc", "Обнаружение других пользователей клиента", 0xE41B, true,
            Setting.check("Метки", true),
            Setting.check("Анонимно", false),
            Setting.check("Переливание", true));

        settings.get(2).visibleWhen(() -> settings.get(0).checked);
    }

    @Override
    protected void sync() {
        IrcConfig.enabled = enabled;
        IrcConfig.showMarks = settings.get(0).checked;
        IrcConfig.anonymize = settings.get(1).checked;
        IrcConfig.shimmer = settings.get(2).checked;
        IrcConfig.relayEndpoint = relayUrl;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        IrcService.tick(client);
    }
}
