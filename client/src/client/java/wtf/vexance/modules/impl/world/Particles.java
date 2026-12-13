package wtf.vexance.modules.impl.world;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.ParticleConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Particles extends Module {
    public Particles() {
        super(4, "Particles", "Декоративные частицы вокруг игрока", 0xE5C4,
            ParticleConfig.enabled,
            Setting.modes("Типы", List.of("Снежинка"), "Снежинка", "Лист", "Сакура", "Светлячки",
                "Искры"),
            Setting.slider("Количество", 10.0F, 300.0F, 5.0F, 80.0F, "шт"),
            Setting.slider("Скорость", 0.1F, 3.0F, 0.1F, 1.0F, null),
            Setting.slider("Время жизни", 2.0F, 20.0F, 1.0F, 6.0F, "с"),
            Setting.slider("Размер", 0.4F, 2.5F, 0.1F, 1.0F, null),
            Setting.slider("Ветер", 0.0F, 2.0F, 0.1F, 0.5F, null));
    }

    @Override
    protected void sync() {
        ParticleConfig.enabled = enabled;
        ParticleConfig.types = new ArrayList<>(settings.get(0).selected);
        ParticleConfig.count = settings.get(1).number;
        ParticleConfig.speed = settings.get(2).number;
        ParticleConfig.lifetime = settings.get(3).number;
        ParticleConfig.size = settings.get(4).number;
        ParticleConfig.wind = settings.get(5).number;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        wtf.vexance.particles.Particles.tick(client);
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        wtf.vexance.particles.Particles.render(context);
    }
}
