package wtf.vexance.helpers.tracers;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.config.EspConfig;
import wtf.vexance.render.Ui;

public final class SkeletonTracer {
    private static final float skeletonLineThickness = 1.4F;

    private SkeletonTracer() {
    }

    public static void draw(LivingEntity entity, float partial) {
        draw(entity, entity.getLerpedPos(partial), partial, EspConfig.color);
    }

    public static void draw(LivingEntity entity, Vec3d current, float partial, int color) {
        float height = entity.getHeight();
        float width = entity.getWidth();
        float yaw = (float) Math.toRadians(entity.getLerpedYaw(partial));
        Vec3d side = new Vec3d(Math.cos(yaw), 0.0D, Math.sin(yaw));

        Vec3d head = current.add(0.0D, height * 0.93D, 0.0D);
        Vec3d neck = current.add(0.0D, height * 0.76D, 0.0D);
        Vec3d pelvis = current.add(0.0D, height * 0.5D, 0.0D);
        Vec3d leftShoulder = neck.add(side.multiply(width * 0.34D));
        Vec3d rightShoulder = neck.subtract(side.multiply(width * 0.34D));
        Vec3d leftHip = pelvis.add(side.multiply(width * 0.2D));
        Vec3d rightHip = pelvis.subtract(side.multiply(width * 0.2D));
        Vec3d leftHand = leftShoulder.add(0.0D, -height * 0.32D, 0.0D);
        Vec3d rightHand = rightShoulder.add(0.0D, -height * 0.32D, 0.0D);
        Vec3d leftFoot = leftHip.add(0.0D, -height * 0.5D, 0.0D);
        Vec3d rightFoot = rightHip.add(0.0D, -height * 0.5D, 0.0D);

        int lineColor = Ui.withAlpha(color, 235);
        Lines.shadowedLine(head, neck, lineColor, skeletonLineThickness);
        Lines.shadowedLine(neck, pelvis, lineColor, skeletonLineThickness);
        Lines.shadowedLine(leftShoulder, rightShoulder, lineColor, skeletonLineThickness);
        Lines.shadowedLine(leftHip, rightHip, lineColor, skeletonLineThickness);
        Lines.shadowedLine(leftShoulder, leftHand, lineColor, skeletonLineThickness);
        Lines.shadowedLine(rightShoulder, rightHand, lineColor, skeletonLineThickness);
        Lines.shadowedLine(leftHip, leftFoot, lineColor, skeletonLineThickness);
        Lines.shadowedLine(rightHip, rightFoot, lineColor, skeletonLineThickness);
    }
}
