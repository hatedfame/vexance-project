package wtf.vexance.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;

public final class Setting {
    public enum Type {
        MODES,
        SLIDER,
        RANGE,
        CHECK,
        TEXT,
        COLOR,
        BIND
    }

    public final Type type;
    public final String name;

    public boolean single;
    public boolean soundPicker;
    public String[] options = new String[0];
    public final List<String> selected = new ArrayList<>();
    public String placeholder = "";
    public float min;
    public float max;
    public float step = 1.0F;
    public String unit;
    public String text = "";
    public boolean blockPicker;
    public float number;
    public float low;
    public float high;
    public boolean checked;
    public int color;
    public int code;
    public float anim;
    public Supplier<Boolean> visibleCondition;

    private Setting(Type type, String name) {
        this.type = type;
        this.name = name;
    }

    public static Setting modes(String name, List<String> selected, String... options) {
        Setting setting = new Setting(Type.MODES, name);
        setting.options = options;
        setting.selected.addAll(selected);
        return setting;
    }

    public static Setting choice(String name, String selected, String... options) {
        Setting setting = new Setting(Type.MODES, name);
        setting.options = options;
        setting.selected.add(selected);
        setting.single = true;
        return setting;
    }

    public static Setting sound(String name, String selected, String... options) {
        Setting setting = new Setting(Type.MODES, name);
        setting.options = options;
        setting.selected.add(selected);
        setting.single = true;
        setting.soundPicker = true;
        return setting;
    }

    public static Setting slider(String name, float min, float max, float step, float number,
        String unit) {
        Setting setting = new Setting(Type.SLIDER, name);
        setting.min = min;
        setting.max = max;
        setting.step = step;
        setting.number = number;
        setting.unit = unit;
        return setting;
    }

    public static Setting range(String name, float min, float max, float step, float low,
        float high, String unit) {
        Setting setting = new Setting(Type.RANGE, name);
        setting.min = min;
        setting.max = max;
        setting.step = step;
        setting.low = low;
        setting.high = high;
        setting.unit = unit;
        setting.normalizeRange();
        return setting;
    }

    public void normalizeRange() {
        float minimum = Math.min(min, max);
        float maximum = Math.max(min, max);
        float clampedLow = Math.max(minimum, Math.min(maximum, low));
        float clampedHigh = Math.max(minimum, Math.min(maximum, high));
        low = Math.min(clampedLow, clampedHigh);
        high = Math.max(clampedLow, clampedHigh);
    }

    public static Setting check(String name, boolean checked) {
        Setting setting = new Setting(Type.CHECK, name);
        setting.checked = checked;
        setting.anim = checked ? 1.0F : 0.0F;
        return setting;
    }

    public static Setting text(String name, String placeholder, String value) {
        Setting setting = new Setting(Type.TEXT, name);
        setting.placeholder = placeholder;
        setting.text = value;
        return setting;
    }

    public static Setting block(String name, String value) {
        Setting setting = new Setting(Type.TEXT, name);
        setting.placeholder = "нажмите, чтобы выбрать блоки";
        setting.text = value;
        setting.blockPicker = true;
        return setting;
    }

    public static Setting color(String name, int color) {
        Setting setting = new Setting(Type.COLOR, name);
        setting.color = color & 0xFFFFFF;
        return setting;
    }

    public static Setting bind(String name, int code) {
        Setting setting = new Setting(Type.BIND, name);
        setting.code = code;
        return setting;
    }

    public Setting visibleWhen(Supplier<Boolean> condition) {
        this.visibleCondition = condition;
        return this;
    }

    public boolean isVisible() {
        return visibleCondition == null || Boolean.TRUE.equals(visibleCondition.get());
    }

    public String bindLabel() {
        if (code == 0) {
            return "НЕТ";
        }

        if (code < 0) {
            int button = -1 - code;
            return switch (button) {
                case 0 -> "ЛКМ";
                case 1 -> "ПКМ";
                case 2 -> "СКМ";
                default -> "Мышь " + (button + 1);
            };
        }

        String name = InputUtil.fromKeyCode(new KeyInput(code, 0, 0)).getLocalizedText()
            .getString();
        return name.isEmpty() ? "КЛАВИША" : name;
    }
}
