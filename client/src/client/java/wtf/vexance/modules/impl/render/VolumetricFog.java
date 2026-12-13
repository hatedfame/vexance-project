package wtf.vexance.modules.impl.render;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.fog.FogPipeline;

public final class VolumetricFog extends Module {
    private static final int quarterDownsample = 4;
    private static final int halfDownsample = 2;

    private float fade;
    private long lastNanos;
    private boolean wasEnabled;

    public VolumetricFog() {
        super(4, "VolumetricFog", "Объемный туман: клубы, завихрения, расступается перед игроком", 0xE1DB, false,
            Setting.color("Цвет", 0xFFDCE8F2),
            Setting.slider("Плотность", 0.0F, 1.0F, 0.01F, 0.45F, "%"),
            Setting.slider("Прозрачность", 0.0F, 0.95F, 0.01F, 0.10F, "%"),
            Setting.slider("Клубы", 0.0F, 1.0F, 0.05F, 0.70F, "%"),
            Setting.slider("Яркость", 0.3F, 2.0F, 0.05F, 1.0F, ""),
            Setting.slider("Спад по высоте", 0.0F, 1.0F, 0.05F, 0.15F, "%"),
            Setting.slider("Слой", -24.0F, 24.0F, 1.0F, 0.0F, "блоков"),
            Setting.slider("Размер", 0.4F, 2.5F, 0.05F, 1.0F, ""),
            Setting.slider("Скорость", 0.0F, 3.0F, 0.1F, 1.0F, "x"),
            Setting.slider("Завихрения", 0.0F, 2.0F, 0.05F, 1.0F, "%"),
            Setting.slider("Свет солнца", 0.0F, 2.0F, 0.05F, 1.0F, ""),
            Setting.check("Скрыть облака", true),
            Setting.choice("Качество", "Среднее", "Низкое", "Среднее", "Высокое", "Ультра"),
            Setting.check("Расступается", true));
    }

    @Override
    protected void sync() {
        if (enabled && !wasEnabled) {
            FogPipeline.resetAnchor();
        }

        if (!enabled) {
            FogPipeline.restoreClouds(MinecraftClient.getInstance());
        }

        wasEnabled = enabled;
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

        int steps;
        float octaves;
        float lightOctaves;
        float scale;
        int downsample;

        switch (settings.get(12).selected.get(0)) {
            case "Низкое" -> {
                steps = 24;
                octaves = 3.0F;
                lightOctaves = 1.0F;
                scale = 0.35F;
                downsample = quarterDownsample;
            }
            case "Ультра" -> {
                steps = 64;
                octaves = 5.0F;
                lightOctaves = 3.0F;
                scale = 0.75F;
                downsample = halfDownsample;
            }
            case "Высокое" -> {
                steps = 40;
                octaves = 4.0F;
                lightOctaves = 2.0F;
                scale = 0.50F;
                downsample = halfDownsample;
            }
            default -> {
                steps = 32;
                octaves = 3.5F;
                lightOctaves = 2.0F;
                scale = 0.50F;
                downsample = quarterDownsample;
            }
        }

        FogPipeline.render(client, settings.get(1).number, settings.get(2).number,
            settings.get(3).number, settings.get(4).number, settings.get(6).number,
            settings.get(5).number, settings.get(7).number, settings.get(8).number,
            settings.get(9).number, settings.get(10).number, settings.get(13).checked,
            settings.get(0).color, fade * scale, steps, octaves, lightOctaves, downsample,
            settings.get(11).checked);
    }
}
