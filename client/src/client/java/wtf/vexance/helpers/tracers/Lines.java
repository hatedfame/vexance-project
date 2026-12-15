package wtf.vexance.helpers.tracers;

import java.util.List;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.render.Ui;

public final class Lines {
    private static final float shadowThicknessScale = 1.85F;
    private static final int shadowAlpha = 140;

    private Lines() {
    }

    public static void line(Vec3d from, Vec3d to, int color, float thickness) {
        GizmoDrawing.line(from, to, color, thickness).ignoreOcclusion();
    }

    public static void occludedLine(Vec3d from, Vec3d to, int color, float thickness) {
        GizmoDrawing.line(from, to, color, thickness);
    }

    public static void shadowedLine(Vec3d from, Vec3d to, int color, float thickness) {
        GizmoDrawing.line(from, to, Ui.withAlpha(0x000000, shadowAlpha),
            thickness * shadowThicknessScale).ignoreOcclusion();
        GizmoDrawing.line(from, to, color, thickness).ignoreOcclusion();
    }

    public static void point(Vec3d position, int color, float size) {
        GizmoDrawing.point(position, color, size).ignoreOcclusion();
    }

    public static void arrow(Vec3d from, Vec3d to, int color, float thickness) {
        GizmoDrawing.arrow(from, to, color, thickness).ignoreOcclusion();
    }

    public static void chain(List<Vec3d> points, int color, float thickness) {
        for (int index = 1; index < points.size(); index++) {
            line(points.get(index - 1), points.get(index), color, thickness);
        }
    }
}
