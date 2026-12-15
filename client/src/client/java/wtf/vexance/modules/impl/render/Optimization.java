package wtf.vexance.modules.impl.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.ChunkBuilderMode;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import wtf.vexance.config.HudConfig;
import wtf.vexance.config.OptimizationConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class Optimization extends Module {
    private static final int settingEntityDetailDistance = 0;
    private static final int settingBlockEntityDistance = 1;
    private static final int settingSimplifyParticles = 2;
    private static final int settingBackgroundFps = 3;
    private static final int settingChunkPriority = 4;
    private static final int settingWarmup = 5;
    private static final int settingAdaptiveBlur = 6;
    private static final String backgroundFpsOff = "Выкл";
    private static final int unlimitedFps = 0;
    private static final float fpsSuppressThreshold = 30.0F;
    private static final float fpsRestoreThreshold = 50.0F;
    private static final long fpsWindowNanos = 2_000_000_000L;
    private static final Identifier warmupTextureId =
        Identifier.ofVanilla("textures/mob_effect/speed.png");

    private int savedMaxFps = -1;
    private ChunkBuilderMode savedChunkMode;
    private boolean warmedUp;
    private long fpsWindowStart;
    private float fpsSum;
    private int fpsSamples;

    public Optimization() {
        super(5, "Optimization", "Повышает FPS: детализация, частицы и фон", 0xE206, false,
            Setting.slider("Детализация сущностей", 16.0F, 96.0F, 8.0F, 40.0F, "блоков"),
            Setting.slider("Дальность блоков", 16.0F, 96.0F, 8.0F, 48.0F, "блоков"),
            Setting.check("Упростить частицы", true),
            Setting.choice("Фоновый FPS", "15", backgroundFpsOff, "15", "30", "60"),
            Setting.check("Ближние чанки в приоритете", true),
            Setting.check("Прогрев шейдеров", true),
            Setting.check("Адаптивный блюр", true));
    }

    @Override
    protected void sync() {
        OptimizationConfig.enabled = enabled;
        OptimizationConfig.entityDetailDistance = settings.get(settingEntityDetailDistance).number;
        OptimizationConfig.blockEntityDistance = settings.get(settingBlockEntityDistance).number;
        OptimizationConfig.simplifyParticles = settings.get(settingSimplifyParticles).checked;
        OptimizationConfig.backgroundFps = backgroundFps();
        OptimizationConfig.chunkPriority = settings.get(settingChunkPriority).checked;
        OptimizationConfig.pipelineWarmup = settings.get(settingWarmup).checked;
        OptimizationConfig.adaptiveBlur = settings.get(settingAdaptiveBlur).checked;

        if (!enabled) {
            OptimizationConfig.blurSuppressed = false;
        }
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        GameOptions options = client.options;

        if (options == null) {
            return;
        }

        applyBackgroundFps(client, options);
        applyChunkMode(options);
        monitorFps(client);
        warmup(client);
    }

    private void applyChunkMode(GameOptions options) {
        boolean wantsNearby = enabled && OptimizationConfig.chunkPriority;
        ChunkBuilderMode current = options.getChunkBuilderMode().getValue();

        if (wantsNearby) {
            if (current != ChunkBuilderMode.NEARBY) {
                if (savedChunkMode == null) {
                    savedChunkMode = current;
                }

                options.getChunkBuilderMode().setValue(ChunkBuilderMode.NEARBY);
            }
        } else if (savedChunkMode != null) {
            options.getChunkBuilderMode().setValue(savedChunkMode);
            savedChunkMode = null;
        }
    }

    private void monitorFps(MinecraftClient client) {
        long now = System.nanoTime();

        if (fpsWindowStart == 0L) {
            fpsWindowStart = now;
            fpsSum = 0.0F;
            fpsSamples = 0;
            return;
        }

        fpsSum += client.getCurrentFps();
        fpsSamples++;

        if (now - fpsWindowStart < fpsWindowNanos) {
            return;
        }

        float averageFps = fpsSamples == 0 ? 0.0F : fpsSum / fpsSamples;
        fpsWindowStart = now;
        fpsSum = 0.0F;
        fpsSamples = 0;

        if (!enabled || !OptimizationConfig.adaptiveBlur) {
            OptimizationConfig.blurSuppressed = false;
            return;
        }

        if (averageFps < fpsSuppressThreshold) {
            OptimizationConfig.blurSuppressed = true;
        } else if (averageFps > fpsRestoreThreshold) {
            OptimizationConfig.blurSuppressed = false;
        }
    }

    private void warmup(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            warmedUp = false;
            return;
        }

        if (!enabled || !OptimizationConfig.pipelineWarmup || warmedUp) {
            return;
        }

        warmedUp = true;
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> {
            RenderUtil.drawRoundedRect(matrix, 2.0F, 2.0F, 1.0F, 1.0F, 0.0F, 0x01000000);
            ShapePipeline.circle(matrix, 3.0F, 3.0F, 1.0F, 0x01000000);
            ShapePipeline.ring(matrix, 3.0F, 3.0F, 2.0F, 1.0F, 0x01000000);
            MsdfFont font = Msdf.font("comfortaa");

            if (font != null) {
                Ui.text(matrix, font, "I", 2.0F, 2.0F, 6.0F, 0x01000000);
            }

            GpuTextureView texture = ImagePipeline.load(warmupTextureId);

            if (texture != null) {
                ImagePipeline.drawRegion(texture, matrix, 2.0F, 2.0F, 1.0F, 1.0F,
                    0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1);
            }

            RenderUtil.drawBlur(matrix, 2.0F, 2.0F, 1.0F, 1.0F, 0.0F, HudConfig.blurStrength);
        });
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
