package wtf.vexance.modules.impl.world;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.KillEffectConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class KillEffect extends Module {
    public KillEffect() {
        super(4, "KillEffect", "Эффект после убийства цели", 0xE5B3, false,
            Setting.choice("Режим", "Шахед", "Шахед", "Кристаллизация", "Сингулярность"),
            Setting.modes("Цели", List.of("Игроки", "Мобы", "Мирные"),
                "Игроки", "Мобы", "Мирные"));
    }

    @Override
    protected void sync() {
        KillEffectConfig.enabled = enabled;
        KillEffectConfig.mode = settings.get(0).selected.get(0);
        KillEffectConfig.targets = new ArrayList<>(settings.get(1).selected);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        wtf.vexance.effects.KillEffect.tick(client);
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        wtf.vexance.effects.KillEffect.renderWorld(context);
    }
}
