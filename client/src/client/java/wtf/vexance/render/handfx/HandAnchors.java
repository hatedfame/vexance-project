package wtf.vexance.render.handfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Arm;

public final class HandAnchors {
    private static final int maxAnchors = 3;

    private static final float[] anchorX = new float[maxAnchors];
    private static final float[] anchorY = new float[maxAnchors];
    private static final float[] anchorRadius = new float[maxAnchors];
    private static int anchorCount;

    private HandAnchors() {
    }

    public static void addFallback(MinecraftClient client) {
        boolean leftHanded = client.options.getMainArm().getValue() == Arm.LEFT;
        add(leftHanded ? 0.16F : 0.84F, 0.52F, 0.24F);
    }

    private static void add(float x, float y, float radius) {
        if (anchorCount >= maxAnchors) {
            return;
        }

        anchorX[anchorCount] = x;
        anchorY[anchorCount] = y;
        anchorRadius[anchorCount] = radius;
        anchorCount++;
    }

    public static void reset() {
        anchorCount = 0;
    }

    public static int count() {
        return anchorCount;
    }

    public static float x(int index) {
        return anchorX[index];
    }

    public static float y(int index) {
        return anchorY[index];
    }

    public static float radius(int index) {
        return anchorRadius[index];
    }

}
