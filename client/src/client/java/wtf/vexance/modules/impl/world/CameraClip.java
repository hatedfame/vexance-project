package wtf.vexance.modules.impl.world;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class CameraClip extends Module {
    public static final CameraClip instance = new CameraClip();

    public CameraClip() {
        super(4, "CameraClip", "Камера без столкновений с блоками", 0xE31F, false,
            Setting.slider("Расстояние", 2.0F, 12.0F, 0.5F, 5.0F, "блоков"));
    }

    public static float extraDistance(Entity focusedEntity, Vec3d cameraPosition,
        float tickProgress) {
        double desired = instance.settings.get(0).number;
        double current = focusedEntity.getCameraPosVec(tickProgress)
            .distanceTo(cameraPosition);
        return (float) (desired - current);
    }
}
