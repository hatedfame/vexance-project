package wtf.vexance.render;

import org.joml.Matrix4f;

public final class WorldProjection {
    private static final Matrix4f matrix = new Matrix4f();

    private WorldProjection() {
    }

    public static Matrix4f get() {
        return matrix;
    }

    public static void update(Matrix4f projection) {
        matrix.set(projection);
    }
}
