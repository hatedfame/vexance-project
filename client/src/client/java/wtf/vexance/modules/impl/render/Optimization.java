package wtf.vexance.modules.impl.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import wtf.vexance.config.OptimizationConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Optimization extends Module {
    private static final int settingEntityDetailDistance = 0;
    private static final int settingBlockEntityDistance = 1;
    private static final int settingSimplifyParticles = 2;
    private static final int settingBackgroundFps = 3;
    private static final String backgroundFpsOff = "Выкл";
    private static final int unlimitedFps = 0;

    private int savedMaxFps = -1;

    public Optimization() {
        super(5, "Optimization", "Повышает FPS: детализация, частицы и фон", 0xE206, false,
            Setting.slider("Детализация сущностей", 16.0F, 96.0F, 8.0F, 40.0F, "блоков"),
            Setting.slider("Дальность блоков", 16.0F, 96.0F, 8.0F, 48.0F, "блоков"),
            Setting.check("Упростить частицы", true),
            Setting.choice("Фоновый FPS", "15", backgroundFpsOff, "15", "30", "60"));
    }

    @Override
    protected void sync() {
        OptimizationConfig.enabled = enabled;
        OptimizationConfig.entityDetailDistance = settings.get(settingEntityDetailDistance).number;
        OptimizationConfig.blockEntityDistance = settings.get(settingBlockEntityDistance).number;
        OptimizationConfig.simplifyParticles = settings.get(settingSimplifyParticles).checked;
        OptimizationConfig.backgroundFps = backgroundFps();
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        GameOptions options = client.options;

        if (options == null) {
            return;
        }

        applyBackgroundFps(client, options);
    }

    private int backgroundFps() {
        Setting setting = settings.get(settingBackgroundFps);
        String selected = setting.selected.isEmpty() ? backgroundFpsOff : setting.selected.getFirst();

        if (backgroundFpsOff.equals(selected)) {
            return unlimitedFps;
        }

        try {
            return Integer.parseInt(selected);
        } catch (NumberFormatException exception) {
            return 15;
        }
    }

    private void applyBackgroundFps(MinecraftClient client, GameOptions options) {
        int limit = OptimizationConfig.backgroundFps;
        boolean wantsLimit = enabled && limit > unlimitedFps && !client.isWindowFocused();

        if (wantsLimit) {
            if (savedMaxFps < 0) {
                savedMaxFps = options.getMaxFps().getValue();
            }

            boolean canLower = savedMaxFps == unlimitedFps || savedMaxFps > limit;

            if (canLower && options.getMaxFps().getValue() != limit) {
                options.getMaxFps().setValue(limit);
            }

            return;
        }

        if (savedMaxFps >= 0) {
            options.getMaxFps().setValue(savedMaxFps);
            savedMaxFps = -1;
        }
    }
}
