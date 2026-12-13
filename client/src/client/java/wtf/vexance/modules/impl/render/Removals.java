package wtf.vexance.modules.impl.render;

import net.minecraft.client.MinecraftClient;
import wtf.vexance.config.RemovalsConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Removals extends Module {
    private int snapshot = -1;
    private int reloadCooldown;

    public Removals() {
        super(4, "Removals", "Убирает траву, цветы, частицы и виньетку", 0xE26A, false,
            Setting.check("Виньетка", true),
            Setting.check("Высокая трава", true),
            Setting.check("Обычная трава", true),
            Setting.check("Цветы", true),
            Setting.check("Частицы", true),
            Setting.check("Огонь", true));
    }

    @Override
    protected void sync() {
        RemovalsConfig.enabled = enabled;
        RemovalsConfig.vignette = settings.get(0).checked;
        RemovalsConfig.tallGrass = settings.get(1).checked;
        RemovalsConfig.grass = settings.get(2).checked;
        RemovalsConfig.flowers = settings.get(3).checked;
        RemovalsConfig.particles = settings.get(4).checked;
        RemovalsConfig.fire = settings.get(5).checked;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        int current = (RemovalsConfig.enabled ? 1 : 0)
            | (RemovalsConfig.tallGrass ? 2 : 0)
            | (RemovalsConfig.grass ? 4 : 0)
            | (RemovalsConfig.flowers ? 8 : 0);

        if (snapshot >= 0 && current != snapshot && client.world != null
            && client.worldRenderer != null && reloadCooldown <= 0) {
            client.worldRenderer.reload();
            reloadCooldown = 10;
        }

        snapshot = current;

        if (reloadCooldown > 0) {
            reloadCooldown--;
        }
    }
}
