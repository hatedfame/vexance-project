package wtf.vexance.modules.impl.render;

import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.sound.VexanceSounds;

public final class Sounds extends Module {
    public Sounds() {
        super(5, "Sounds", "Звуки интерфейса и модулей", 0xE3BF, true,
            Setting.check("При включении модуля", true),
            Setting.sound("Звук включения", HudConfig.soundModuleEnable, VexanceSounds.enableOptions()),
            Setting.check("При выключении модуля", true),
            Setting.sound("Звук выключения", HudConfig.soundModuleDisable, VexanceSounds.disableOptions()),
            Setting.check("При открытии меню", true),
            Setting.sound("Звук открытия", HudConfig.soundGuiOpen, VexanceSounds.openOptions()),
            Setting.check("При закрытии меню", true),
            Setting.sound("Звук закрытия", HudConfig.soundGuiClose, VexanceSounds.closeOptions()),
            Setting.check("При клике", true),
            Setting.sound("Звук клика", HudConfig.soundGuiClick, VexanceSounds.clickOptions()),
            Setting.check("При наведении", false),
            Setting.sound("Звук наведения", HudConfig.soundGuiHover, VexanceSounds.hoverOptions()),
            Setting.check("При назначении клавиши", true),
            Setting.sound("Звук бинда", HudConfig.soundGuiBind, VexanceSounds.bindOptions()),
            Setting.check("При движении слайдера", true),
            Setting.sound("Звук слайдера", HudConfig.soundGuiSlider, VexanceSounds.sliderOptions()),
            Setting.check("При смене вкладки", true),
            Setting.sound("Звук переключения", HudConfig.soundGuiSwitch, VexanceSounds.switchOptions()),
            Setting.check("При уведомлении", true),
            Setting.sound("Звук уведомления", HudConfig.soundNotification, VexanceSounds.notifyOptions()));

        settings.get(1).visibleWhen(() -> settings.get(0).checked);
        settings.get(3).visibleWhen(() -> settings.get(2).checked);
        settings.get(5).visibleWhen(() -> settings.get(4).checked);
        settings.get(7).visibleWhen(() -> settings.get(6).checked);
        settings.get(9).visibleWhen(() -> settings.get(8).checked);
        settings.get(11).visibleWhen(() -> settings.get(10).checked);
        settings.get(13).visibleWhen(() -> settings.get(12).checked);
        settings.get(15).visibleWhen(() -> settings.get(14).checked);
        settings.get(17).visibleWhen(() -> settings.get(16).checked);
        settings.get(19).visibleWhen(() -> settings.get(18).checked);
    }

    @Override
    protected void sync() {
        HudConfig.interfaceSounds = enabled;
        HudConfig.soundModuleEnableEnabled = settings.get(0).checked;
        HudConfig.soundModuleEnable = value(1, HudConfig.soundModuleEnable);
        HudConfig.soundModuleDisableEnabled = settings.get(2).checked;
        HudConfig.soundModuleDisable = value(3, HudConfig.soundModuleDisable);
        HudConfig.soundGuiOpenEnabled = settings.get(4).checked;
        HudConfig.soundGuiOpen = value(5, HudConfig.soundGuiOpen);
        HudConfig.soundGuiCloseEnabled = settings.get(6).checked;
        HudConfig.soundGuiClose = value(7, HudConfig.soundGuiClose);
        HudConfig.soundGuiClickEnabled = settings.get(8).checked;
        HudConfig.soundGuiClick = value(9, HudConfig.soundGuiClick);
        HudConfig.soundGuiHoverEnabled = settings.get(10).checked;
        HudConfig.soundGuiHover = value(11, HudConfig.soundGuiHover);
        HudConfig.soundGuiBindEnabled = settings.get(12).checked;
        HudConfig.soundGuiBind = value(13, HudConfig.soundGuiBind);
        HudConfig.soundGuiSliderEnabled = settings.get(14).checked;
        HudConfig.soundGuiSlider = value(15, HudConfig.soundGuiSlider);
        HudConfig.soundGuiSwitchEnabled = settings.get(16).checked;
        HudConfig.soundGuiSwitch = value(17, HudConfig.soundGuiSwitch);
        HudConfig.soundNotificationEnabled = settings.get(18).checked;
        HudConfig.soundNotification = value(19, HudConfig.soundNotification);
    }

    private String value(int index, String fallback) {
        Setting setting = settings.get(index);
        if (setting.selected.isEmpty()) {
            return fallback;
        }
        return setting.selected.get(0);
    }
}
