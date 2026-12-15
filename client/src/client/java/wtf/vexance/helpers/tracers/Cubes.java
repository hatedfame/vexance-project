package wtf.vexance.helpers.tracers;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Box;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

public final class Cubes {
    private Cubes() {
    }

    public static void stroked(Box box, int edgeColor, float thickness) {
        GizmoDrawing.box(box, DrawStyle.stroked(edgeColor, thickness)).ignoreOcclusion();
    }

    public static void occludedStroked(Box box, int edgeColor, float thickness) {
        GizmoDrawing.box(box, DrawStyle.stroked(edgeColor, thickness));
    }

    public static void filled(Box box, int edgeColor, float thickness, int fillColor) {
        GizmoDrawing.box(box, DrawStyle.filledAndStroked(edgeColor, thickness, fillColor))
            .ignoreOcclusion();
    }
}
