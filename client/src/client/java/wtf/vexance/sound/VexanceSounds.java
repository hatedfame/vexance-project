package wtf.vexance.sound;

import java.util.LinkedHashSet;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import wtf.vexance.config.HudConfig;

public final class VexanceSounds {
    private static final String[] enable = {
        "module_enable", "module_on", "module_on2", "module_on3", "module_toggle_on", "function_on",
        "enable", "enabled", "enable1", "enable2", "enable3", "enable4", "enable5",
        "enable41", "enable42", "popenable", "heavyenable", "slideenable", "dropletenable",
        "winenable", "enablevl", "enablebubbles", "guienablecheckbox"
    };
    private static final String[] disable = {
        "module_disable", "module_off", "module_off2", "module_off3", "module_toggle_off", "function_off",
        "disable", "disabled", "disable1", "disable2", "disable3", "disable4", "disable5",
        "disable41", "disable42", "popdisable", "heavydisable", "slidedisable", "dropletdisable",
        "windisable", "disablevl", "disablebubbles", "guidisablecheckbox"
    };
    private static final String[] guiOpen = {"gui_open", "guiopen", "openselectsettings", "openmodescreen", "guicoloropen"};
    private static final String[] guiClose = {"gui_close", "guiclose", "closeselectsettings", "closemodescreen", "guicolorclose"};
    private static final String[] click = {"click_left", "click", "buttonclick", "select", "click_right", "guicolorselect"};
    private static final String[] hover = {"hovered", "guimodulehover"};
    private static final String[] bind = {"bind", "binding", "guibinding", "guibindingstart", "guibindreset", "unbind"};
    private static final String[] slider = {"slider_step", "slidermove", "guislidermove", "slider"};
    private static final String[] switchSounds = {"switchcategory", "guichangemode", "mode", "modeselect"};
    private static final String[] notify = {"notification", "notifications_on", "notifications_off", "warning", "warning_esp", "irc", "playerping", "title", "title1", "firework"};

    public static final String[] options;

    static {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (String[] group : new String[][]{enable, disable, guiOpen, guiClose, click, hover, bind, slider, switchSounds, notify}) {
            for (String value : group) {
                values.add(value);
            }
        }
        options = values.toArray(new String[0]);
    }

    private VexanceSounds() {
    }

    public static String[] options() {
        return options.clone();
    }

    public static String[] enableOptions() { return enable.clone(); }
    public static String[] disableOptions() { return disable.clone(); }
    public static String[] openOptions() { return guiOpen.clone(); }
    public static String[] closeOptions() { return guiClose.clone(); }
    public static String[] clickOptions() { return click.clone(); }
    public static String[] hoverOptions() { return hover.clone(); }
    public static String[] bindOptions() { return bind.clone(); }
    public static String[] sliderOptions() { return slider.clone(); }
    public static String[] switchOptions() { return switchSounds.clone(); }
    public static String[] notifyOptions() { return notify.clone(); }

    public static String label(String id) {
        if (id == null || id.isBlank()) {
            return "Нет";
        }
        return switch (id) {
            case "module_enable" -> "Модуль вкл";
            case "module_disable" -> "Модуль выкл";
            case "module_on" -> "Модуль вкл 2";
            case "module_on2" -> "Модуль вкл 3";
            case "module_on3" -> "Модуль вкл 4";
            case "module_off" -> "Модуль выкл 2";
            case "module_off2" -> "Модуль выкл 3";
            case "module_off3" -> "Модуль выкл 4";
            case "module_toggle_on" -> "Переключение вкл";
            case "module_toggle_off" -> "Переключение выкл";
            case "function_on" -> "Функция вкл";
            case "function_off" -> "Функция выкл";
            case "gui_open", "guiopen" -> "Открыть GUI";
            case "gui_close", "guiclose" -> "Закрыть GUI";
            case "click_left" -> "Клик левый";
            case "click_right" -> "Клик правый";
            case "click" -> "Клик";
            case "buttonclick" -> "Кнопка";
            case "select" -> "Выбор";
            case "hovered" -> "Наведение";
            case "guimodulehover" -> "Наведение модуль";
            case "mode" -> "Режим";
            case "modeselect" -> "Выбор режима";
            case "switchcategory" -> "Смена категории";
            case "guichangemode" -> "Смена режима GUI";
            case "bind" -> "Бинд";
            case "binding", "guibinding" -> "Назначение бинда";
            case "guibindingstart" -> "Старт бинда";
            case "guibindreset" -> "Сброс бинда";
            case "unbind" -> "Снять бинд";
            case "slider" -> "Слайдер";
            case "slider_step" -> "Шаг слайдера";
            case "slidermove", "guislidermove" -> "Движение слайдера";
            case "guienablecheckbox" -> "Чекбокс вкл";
            case "guidisablecheckbox" -> "Чекбокс выкл";
            case "guicoloropen" -> "Цвет открыть";
            case "guicolorclose" -> "Цвет закрыть";
            case "guicolorselect" -> "Цвет выбрать";
            case "openmodescreen" -> "Открыть режимы";
            case "closemodescreen" -> "Закрыть режимы";
            case "openselectsettings" -> "Открыть настройки";
            case "closeselectsettings" -> "Закрыть настройки";
            case "notifications_on" -> "Уведомления вкл";
            case "notifications_off" -> "Уведомления выкл";
            case "notification" -> "Уведомление";
            case "warning" -> "Предупреждение";
            case "warning_esp" -> "Предупреждение ESP";
            case "enable", "enabled" -> "Вкл";
            case "enable1" -> "Вкл 2";
            case "enable2" -> "Вкл 3";
            case "enable3" -> "Вкл 4";
            case "enable4" -> "Вкл 5";
            case "enable5" -> "Вкл 6";
            case "enable41" -> "Вкл 7";
            case "enable42" -> "Вкл 8";
            case "popenable" -> "Pop вкл";
            case "heavyenable" -> "Тяжелый вкл";
            case "slideenable" -> "Слайд вкл";
            case "dropletenable" -> "Капля вкл";
            case "winenable" -> "Win вкл";
            case "enablevl" -> "VL вкл";
            case "enablebubbles" -> "Пузыри вкл";
            case "disable", "disabled" -> "Выкл";
            case "disable1" -> "Выкл 2";
            case "disable2" -> "Выкл 3";
            case "disable3" -> "Выкл 4";
            case "disable4" -> "Выкл 5";
            case "disable5" -> "Выкл 6";
            case "disable41" -> "Выкл 7";
            case "disable42" -> "Выкл 8";
            case "popdisable" -> "Pop выкл";
            case "heavydisable" -> "Тяжелый выкл";
            case "slidedisable" -> "Слайд выкл";
            case "dropletdisable" -> "Капля выкл";
            case "windisable" -> "Win выкл";
            case "disablevl" -> "VL выкл";
            case "disablebubbles" -> "Пузыри выкл";
            case "irc" -> "IRC";
            case "playerping" -> "Пинг игрока";
            case "title" -> "Титул";
            case "title1" -> "Титул 2";
            case "firework" -> "Фейерверк";
            case "searchfield" -> "Поиск";
            case "searchtyping" -> "Ввод поиска";
            default -> id.replace('_', ' ');
        };
    }

    public static void play(String name) {
        if (!HudConfig.interfaceSounds || name == null || name.isBlank()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getSoundManager() == null) {
            return;
        }
        client.getSoundManager().play(PositionedSoundInstance.ui(
            SoundEvent.of(Identifier.of("vexance", name)), 1.0F));
    }

    public static void preview(String name) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getSoundManager() == null || name == null || name.isBlank()) {
            return;
        }
        client.getSoundManager().play(PositionedSoundInstance.ui(
            SoundEvent.of(Identifier.of("vexance", name)), 1.0F));
    }

    public static void moduleToggle(boolean enabled) {
        if (enabled ? !HudConfig.soundModuleEnableEnabled : !HudConfig.soundModuleDisableEnabled) {
            return;
        }
        play(enabled ? HudConfig.soundModuleEnable : HudConfig.soundModuleDisable);
    }

    public static void guiOpen() {
        if (HudConfig.soundGuiOpenEnabled) {
            play(HudConfig.soundGuiOpen);
        }
    }

    public static void guiClose() {
        if (HudConfig.soundGuiCloseEnabled) {
            play(HudConfig.soundGuiClose);
        }
    }

    public static void guiClick() {
        if (HudConfig.soundGuiClickEnabled) {
            play(HudConfig.soundGuiClick);
        }
    }

    public static void guiHover() {
        if (HudConfig.soundGuiHoverEnabled) {
            play(HudConfig.soundGuiHover);
        }
    }

    public static void guiBind() {
        if (HudConfig.soundGuiBindEnabled) {
            play(HudConfig.soundGuiBind);
        }
    }

    public static void guiSlider() {
        if (HudConfig.soundGuiSliderEnabled) {
            play(HudConfig.soundGuiSlider);
        }
    }

    public static void guiSwitch() {
        if (HudConfig.soundGuiSwitchEnabled) {
            play(HudConfig.soundGuiSwitch);
        }
    }

    public static void notification() {
        if (HudConfig.soundNotificationEnabled) {
            play(HudConfig.soundNotification);
        }
    }
}
