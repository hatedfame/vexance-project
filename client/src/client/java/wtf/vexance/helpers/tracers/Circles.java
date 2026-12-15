package wtf.vexance.helpers.tracers;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

public final class Circles {
    private Circles() {
    }

    public static void circle(Vec3d center, float radius, int color, float thickness) {
        GizmoDrawing.circle(center, radius, DrawStyle.stroked(color, thickness)).ignoreOcclusion();
    }
}
