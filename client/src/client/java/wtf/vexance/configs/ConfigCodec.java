package wtf.vexance.configs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.EspConfig;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Theme;
import wtf.vexance.render.fonts.Fonts;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.ui.Modules;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class ConfigCodec {
    private static final String[] hudSlots =
        {"watermark", "keybinds", "effects", "stafflist", "media",
            "cooldowns", "notifications", "target", "scoreboard"};

    private ConfigCodec() {
    }

    public static String dump() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);

        JsonArray modules = new JsonArray();

        for (Module module : Modules.all) {
            JsonObject node = new JsonObject();
            node.addProperty("name", module.name);
            node.addProperty("enabled", module.enabled);
            node.addProperty("bind", module.bind);
            JsonArray settings = new JsonArray();

            for (Setting setting : module.settings) {
                JsonObject spec = new JsonObject();
                spec.addProperty("name", setting.name);
                spec.addProperty("type", setting.type.name());

                if (setting.type == Setting.Type.SLIDER) {
                    spec.addProperty("number", setting.number);
                } else if (setting.type == Setting.Type.RANGE) {
                    spec.addProperty("low", setting.low);
                    spec.addProperty("high", setting.high);
                } else if (setting.type == Setting.Type.CHECK) {
                    spec.addProperty("checked", setting.checked);
                } else if (setting.type == Setting.Type.TEXT) {
                    spec.addProperty("text", setting.text);
                } else if (setting.type == Setting.Type.COLOR) {
                    spec.addProperty("color", setting.color);
                } else if (setting.type == Setting.Type.BIND) {
                    spec.addProperty("code", setting.code);
                } else {
                    JsonArray picked = new JsonArray();

                    for (String pick : setting.selected) {
                        picked.add(pick);
                    }

                    spec.add("selected", picked);
                }

                settings.add(spec);
            }

            node.add("settings", settings);

            if (module.name.equals("Esp")) {
                JsonObject offsets = new JsonObject();
                offsets.addProperty("tagX", EspConfig.tagOffsetX);
                offsets.addProperty("tagY", EspConfig.tagOffsetY);
                offsets.addProperty("hpX", EspConfig.hpOffsetX);
                offsets.addProperty("hpY", EspConfig.hpOffsetY);
                offsets.addProperty("gearX", EspConfig.gearOffsetX);
                offsets.addProperty("gearY", EspConfig.gearOffsetY);
                offsets.addProperty("effectsX", EspConfig.effectsOffsetX);
                offsets.addProperty("effectsY", EspConfig.effectsOffsetY);
                offsets.addProperty("distanceX", EspConfig.distanceOffsetX);
                offsets.addProperty("distanceY", EspConfig.distanceOffsetY);
                JsonArray order = new JsonArray();

                for (int part : EspConfig.tagOrder) {
                    order.add(part);
                }

                offsets.add("tagOrder", order);
                JsonArray targets = new JsonArray();

                for (String target : EspConfig.targets) {
                    targets.add(target);
                }

                offsets.add("targets", targets);
                node.add("offsets", offsets);
            }
            modules.add(node);
        }

        root.add("modules", modules);

        JsonObject blur = new JsonObject();
        blur.addProperty("strength", HudConfig.blurStrength);
        blur.addProperty("saturation", HudConfig.blurSaturation);
        blur.addProperty("darken", HudConfig.blurDarken);
        root.add("blur", blur);
        root.addProperty("theme", HudConfig.uiTheme);
        root.addProperty("wallpaper", HudConfig.menuWallpaper);
        root.addProperty("guistyle", HudConfig.guiStyle);
        root.addProperty("hudstyle", HudConfig.hudStyle);
        root.addProperty("font", HudConfig.uiFont);

        JsonObject hud = new JsonObject();

        for (String id : hudSlots) {
            float[] position = HudLayout.savedPosition(id);

            if (position == null) {
                continue;
            }

            JsonObject spec = new JsonObject();
            spec.addProperty("x", position[0]);
            spec.addProperty("y", position[1]);
            hud.add(id, spec);
        }

        root.add("hud", hud);
        return root.toString();
    }

    public static void apply(String payload) {
        try {
            JsonObject root = com.google.gson.JsonParser.parseString(payload)
                .getAsJsonObject();

            Map<String, JsonObject> wanted = new LinkedHashMap<>();

            for (JsonElement element : root.getAsJsonArray("modules")) {
                JsonObject node = element.getAsJsonObject();
                wanted.put(node.get("name").getAsString(), node);
            }

            for (Module module : Modules.all) {
                JsonObject node = wanted.get(module.name);

                if (node != null) {
                    module.enabled = node.get("enabled").getAsBoolean();
                    module.toggle = module.enabled ? 1.0F : 0.0F;
                    module.bind = node.has("bind") ? normalizeBind(node.get("bind").getAsInt())
                        : module.bind;

                    Map<String, JsonElement> specs = new LinkedHashMap<>();

                    for (JsonElement item : node.getAsJsonArray("settings")) {
                        JsonObject spec = item.getAsJsonObject();
                        specs.put(spec.get("name").getAsString(), spec);
                    }

                    for (Setting setting : module.settings) {
                        JsonElement found = specs.get(setting.name);

                        if (found == null) {
                            continue;
                        }

                        JsonObject spec = found.getAsJsonObject();
                        applySetting(setting, spec);
                    }

                    if (module.name.equals("Esp") && node.has("offsets")) {
                        JsonObject offsets = node.getAsJsonObject("offsets");
                        EspConfig.tagOffsetX = offsets.get("tagX").getAsFloat();
                        EspConfig.tagOffsetY = offsets.get("tagY").getAsFloat();
                        EspConfig.hpOffsetX = offsets.get("hpX").getAsFloat();
                        EspConfig.hpOffsetY = offsets.get("hpY").getAsFloat();
                        EspConfig.gearOffsetX = offsets.has("gearX")
                            ? offsets.get("gearX").getAsFloat() : 0.0F;
                        EspConfig.gearOffsetY = offsets.has("gearY")
                            ? offsets.get("gearY").getAsFloat() : 0.0F;
                        EspConfig.effectsOffsetX = offsets.has("effectsX")
                            ? offsets.get("effectsX").getAsFloat() : 0.0F;
                        EspConfig.effectsOffsetY = offsets.has("effectsY")
                            ? offsets.get("effectsY").getAsFloat() : 0.0F;
                        EspConfig.distanceOffsetX = offsets.has("distanceX")
                            ? offsets.get("distanceX").getAsFloat() : 0.0F;
                        EspConfig.distanceOffsetY = offsets.has("distanceY")
                            ? offsets.get("distanceY").getAsFloat() : 0.0F;

                        if (offsets.has("tagOrder")) {
                            JsonArray order = offsets.getAsJsonArray("tagOrder");
                            int[] parts = {0, 1, 2};

                            for (int index = 0; index < Math.min(parts.length, order.size());
                                index++) {
                                parts[index] = order.get(index).getAsInt();
                            }

                            EspConfig.tagOrder = parts;
                        }

                        if (offsets.has("targets")) {
                            List<String> targets = new ArrayList<>();

                            for (JsonElement target : offsets.getAsJsonArray("targets")) {
                                targets.add(target.getAsString());
                            }

                            EspConfig.targets = targets;
                        }
                    }
                }
            }

            if (root.has("blur")) {
                JsonObject blur = root.getAsJsonObject("blur");

                if (blur.has("strength")) {
                    HudConfig.blurStrength = blur.get("strength").getAsFloat();
                }

                if (blur.has("saturation")) {
                    HudConfig.blurSaturation = blur.get("saturation").getAsFloat();
                }

                if (blur.has("darken")) {
                    HudConfig.blurDarken = blur.get("darken").getAsFloat();
                }
            }

            if (root.has("theme")) {
                Theme.select(root.get("theme").getAsInt());
            }

            if (root.has("wallpaper")) {
                int wallpaper = root.get("wallpaper").getAsInt();
                wallpaper = wallpaper <= 1 ? 0 : Math.min(3, wallpaper - 2);
                HudConfig.menuWallpaper = Math.max(0, Math.min(3, wallpaper));
            }

            if (root.has("hudstyle")) {
                HudConfig.hudStyle = Math.max(0, Math.min(HudConfig.hudStyleNames.length - 1,
                    root.get("hudstyle").getAsInt()));
            }

            if (root.has("font")) {
                Fonts.select(root.get("font").getAsString());
            }

            if (root.has("guistyle")) {
                HudConfig.guiStyle = root.get("guistyle").getAsInt() == 1 ? 1 : 0;
            }

            if (root.has("hud")) {
                JsonObject hud = root.getAsJsonObject("hud");
                HudLayout.reset();

                for (String id : hudSlots) {
                    if (!hud.has(id)) {
                        continue;
                    }

                    JsonObject spec = hud.getAsJsonObject(id);

                    if (!spec.has("x") || !spec.has("y")) {
                        continue;
                    }

                    HudLayout.moveTo(id, spec.get("x").getAsFloat(), spec.get("y").getAsFloat());
                }
            }

            Modules.tick(MinecraftClient.getInstance());
        } catch (Exception exception) {
            System.out.println("[Vexance] конфиг не накатился: " + exception);
        }
    }

    private static int normalizeBind(int bind) {
        return bind > 0 ? bind : GLFW.GLFW_KEY_UNKNOWN;
    }

    private static void applySetting(Setting setting, JsonObject spec) {
        switch (setting.type) {
            case SLIDER -> {
                float number = spec.get("number").getAsFloat();
                setting.number = Math.max(setting.min, Math.min(setting.max, number));
            }
            case RANGE -> {
                setting.low = spec.has("low") ? spec.get("low").getAsFloat() : setting.low;
                setting.high = spec.has("high") ? spec.get("high").getAsFloat() : setting.high;
                setting.normalizeRange();
            }
            case CHECK -> {
                setting.checked = spec.get("checked").getAsBoolean();
                setting.anim = setting.checked ? 1.0F : 0.0F;
            }
            case TEXT -> setting.text = spec.has("text")
                ? spec.get("text").getAsString() : "";
            case COLOR -> setting.color = spec.has("color")
                ? spec.get("color").getAsInt() : 0;
            case BIND -> setting.code = spec.has("code") ? spec.get("code").getAsInt() : 0;
            case MODES -> {
                setting.selected.clear();

                if (spec.has("selected")) {
                    for (JsonElement pick : spec.getAsJsonArray("selected")) {
                        String value = pick.getAsString();

                        for (String option : setting.options) {
                            if (option.equals(value)) {
                                setting.selected.add(value);
                                break;
                            }
                        }
                    }
                }

                if (setting.single && setting.selected.isEmpty()
                    && setting.options.length > 0) {
                    setting.selected.add(setting.options[0]);
                }
            }
        }
    }
}
