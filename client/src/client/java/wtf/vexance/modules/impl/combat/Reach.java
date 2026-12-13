package wtf.vexance.modules.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Reach extends Module {
    public static final Reach instance = new Reach();

    public Reach() {
        super(0, "Reach", "Увеличивает дальность атаки и взаимодействия", 0xE64C, false,
            Setting.slider("Дальность", 3.0F, 6.0F, 0.1F, 4.5F, "блоков"),
            Setting.check("Взаимодействие с блоками", true));
    }

    public static boolean entityInRange(Vec3d eye, Entity entity) {
        return entity != null && entityInRange(eye, entity.getBoundingBox());
    }

    public static boolean entityInRange(Vec3d eye, Box box) {
        return active() && eye != null && box != null
            && distanceToBox(eye, box) <= instance.settings.get(0).number;
    }

    public static boolean blockInRange(Vec3d eye, BlockPos position) {
        return active() && instance.settings.get(1).checked && eye != null && position != null
            && distanceToBox(eye, new Box(position)) <= instance.settings.get(0).number;
    }

    private static boolean active() {
        return instance.enabled;
    }

    private static double distanceToBox(Vec3d point, Box box) {
        double dx = Math.max(Math.max(box.minX - point.x, 0.0D), point.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - point.y, 0.0D), point.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - point.z, 0.0D), point.z - box.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
