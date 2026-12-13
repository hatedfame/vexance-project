package wtf.vexance.modules.impl.hud;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.hud.HitMarker;

public final class HitMarkerModule extends Module {
    public static final HitMarkerModule instance = new HitMarkerModule();

    public HitMarkerModule() {
        super(2, "HitMarker", "Показывает попадания по цели", 0xE3A1, false,
            Setting.color("Цвет", 0xFFFFFFFF),
            Setting.check("Метка убийства", true));
    }

    public static boolean enabled() {
        return instance.enabled;
    }

    public static int color() {
        return instance.settings.get(0).color;
    }

    @Override
    public void onAttack(Entity entity) {
        boolean kill = instance.settings.get(1).checked && entity instanceof LivingEntity
            && ((LivingEntity) entity).getHealth() <= 0.0F;
        HitMarker.trigger(kill);
    }
}
