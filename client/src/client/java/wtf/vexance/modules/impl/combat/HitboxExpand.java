package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.Modules;

public final class HitboxExpand extends Module {
    private static final MinecraftClient client = MinecraftClient.getInstance();

    public HitboxExpand() {
        super(0, "Хитбоксы", "Расширяет хитбоксы целей", 0xE266, false,
            Setting.slider("Расширение", 0.05F, 0.7F, 0.05F, 0.3F, ""),
            Setting.check("Только игроки", false));
    }

    public static Box expanded(Entity entity, Box box) {
        if (!(Modules.hitboxExpand instanceof HitboxExpand module) || !module.enabled || box == null) {
            return null;
        }
        if (client.player == null || client.world == null) {
            return null;
        }
        if (!(entity instanceof LivingEntity) || entity == client.player) {
            return null;
        }
        if (module.settings.get(1).checked && !(entity instanceof PlayerEntity)) {
            return null;
        }
        return box.expand(module.settings.get(0).number);
    }
}
