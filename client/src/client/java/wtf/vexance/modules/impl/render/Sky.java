package wtf.vexance.modules.impl.render;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.sky.SkyPipeline;

public final class Sky extends Module {
    private static final List<String> modes = List.of("Полярное сияние", "Туманность", "Галактика",
        "Закат", "Облака");
    private float fade;
    private long lastNanos;

    public Sky() {
        super(4, "Sky", "Небо шейдерами: аврора, туманность, галактика, закат, облака",
            0xE645, false,
            Setting.choice("Режим", "Полярное сияние", "Полярное сияние", "Туманность",
                "Галактика", "Закат", "Облака"),
            Setting.slider("Масштаб", 20.0F, 200.0F, 1.0F, 72.0F, ""),
            Setting.slider("Интенсивность", 0.1F, 2.0F, 0.05F, 1.0F, ""),
            Setting.slider("Скорость", 0.1F, 3.0F, 0.05F, 1.0F, ""),
            Setting.slider("Прозрачность", 0.1F, 1.0F, 0.05F, 1.0F, ""),
            Setting.color("Цвет", 0x947AFF));

        settings.get(2).visibleWhen(() -> !settings.get(0).selected.contains("Облака"));
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null) {
            fade = 0.0F;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.05F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        fade += (1.0F - fade) * Math.min(1.0F, delta * 7.0F);

        Setting modeSetting = settings.get(0);
        int mode = modeSetting.selected.isEmpty() ? 0
            : Math.max(0, modes.indexOf(modeSetting.selected.get(0)));

        SkyPipeline.render(client, mode, settings.get(5).color,
            settings.get(1).number, settings.get(2).number, settings.get(3).number,
            fade * settings.get(4).number);
    }
}
