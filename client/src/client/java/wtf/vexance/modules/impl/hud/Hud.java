package wtf.vexance.modules.impl.hud;

import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.hud.MediaPlayerConfig;

public final class Hud extends Module {
    public Hud() {
        super(2, "Hud", "Элементы поверх экрана: ватермарка, бинды и медиаплеер", 0xE004,
            HudConfig.hudEnabled,
            Setting.check("Ватермарка", HudConfig.watermarkEnabled),
            Setting.check("Keybinds", HudConfig.keybindsEnabled),
            Setting.check("Медиаплеер", MediaPlayerConfig.enabled),
            Setting.check("Обложка", MediaPlayerConfig.showAlbumArt),
            Setting.check("Прогресс", MediaPlayerConfig.showProgress),
            Setting.check("Размытие", MediaPlayerConfig.blur),
            Setting.slider("Масштаб", 0.75F, 1.4F, 0.05F, MediaPlayerConfig.scale, null),
            Setting.check("Кулдауны", HudConfig.cooldownsEnabled),
            Setting.check("Уведомления", HudConfig.notificationsEnabled),
            Setting.check("Эффекты", HudConfig.effectsEnabled),
            Setting.check("Стаффлист", HudConfig.stafflistEnabled),
            Setting.check("TargetHud", HudConfig.targetHudEnabled),
            Setting.check("Scoreboard", HudConfig.scoreboardEnabled));

        settings.get(3).visibleWhen(() -> settings.get(2).checked);
        settings.get(4).visibleWhen(() -> settings.get(2).checked);
        settings.get(5).visibleWhen(() -> settings.get(2).checked);
        settings.get(6).visibleWhen(() -> settings.get(2).checked);
    }

    @Override
    protected void sync() {
        HudConfig.hudEnabled = enabled;
        HudConfig.watermarkEnabled = settings.get(0).checked;
        HudConfig.keybindsEnabled = settings.get(1).checked;
        MediaPlayerConfig.enabled = enabled && settings.get(2).checked;
        MediaPlayerConfig.showAlbumArt = settings.get(3).checked;
        MediaPlayerConfig.showProgress = settings.get(4).checked;
        MediaPlayerConfig.blur = settings.get(5).checked;
        MediaPlayerConfig.scale = settings.get(6).number;
        HudConfig.cooldownsEnabled = settings.get(7).checked;
        HudConfig.notificationsEnabled = settings.get(8).checked;
        HudConfig.effectsEnabled = settings.get(9).checked;
        HudConfig.stafflistEnabled = settings.get(10).checked;
        HudConfig.targetHudEnabled = settings.get(11).checked;
        HudConfig.scoreboardEnabled = settings.get(12).checked;
    }
}
