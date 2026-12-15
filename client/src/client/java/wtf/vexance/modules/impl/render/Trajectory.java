package wtf.vexance.modules.impl.render;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.EggItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.ExperienceBottleItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SnowballItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import wtf.vexance.helpers.tracers.Circles;
import wtf.vexance.helpers.tracers.Lines;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Motion;
import wtf.vexance.render.Ui;

public final class Trajectory extends Module {
    private static final int animationSetting = 0;
    private static final int outlineSetting = 1;
    private static final int colorSetting = 2;
    private static final int distanceSetting = 3;
    private static final String smoothMode = "Плавный";
    private static final float thrownSpeed = 1.5F;
    private static final float thrownGravity = 0.03F;
    private static final float arrowGravity = 0.05F;
    private static final float airDrag = 0.99F;
    private static final float minBowPull = 0.05F;
    private static final float lineThickness = 2.0F;
    private static final float coreThickness = 0.7F;
    private static final float plainThickness = 1.2F;
    private static final float landingRadius = 0.25F;
    private static final float jointPointSize = 0.07F;
    private static final float followSpeed = 9.0F;
    private static final float startOffset = 0.35F;

    private final List<Vec3d> smoothedPoints = new ArrayList<>();
    private long lastNanos;

    public Trajectory() {
        super(5, "Trajectory", "Траектория броска и выстрела", 0xE542, false,
            Setting.choice("Анимация", "Резкий", "Резкий", "Плавный"),
            Setting.check("Обводка", true),
            Setting.color("Цвет", 0x57A6FF),
            Setting.slider("Дальность", 20.0F, 200.0F, 5.0F, 100.0F, null));
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || client.player == null || client.world == null) {
            smoothedPoints.clear();
            lastNanos = 0L;
            return;
        }

        List<Vec3d> points = simulate(client);
        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        boolean smooth = smoothMode.equals(settings.get(animationSetting).selected.get(0));
        List<Vec3d> display;

        if (!smooth || smoothedPoints.size() != points.size()) {
            smoothedPoints.clear();
            smoothedPoints.addAll(points);
            display = points;
        } else {
            for (int index = 0; index < points.size(); index++) {
                Vec3d current = smoothedPoints.get(index);
                Vec3d target = points.get(index);
                smoothedPoints.set(index, new Vec3d(
                    Motion.damp((float) current.x, (float) target.x, followSpeed, delta),
                    Motion.damp((float) current.y, (float) target.y, followSpeed, delta),
                    Motion.damp((float) current.z, (float) target.z, followSpeed, delta)));
            }

            display = smoothedPoints;
        }

        if (display.size() < 2) {
            return;
        }

        int color = 0xFF000000 | settings.get(colorSetting).color;
        int lineColor = Ui.withAlpha(color, 235);
        boolean outline = settings.get(outlineSetting).checked;

        for (int index = 0; index < display.size() - 1; index++) {
            Vec3d from = display.get(index);
            Vec3d to = display.get(index + 1);

            if (outline) {
                Lines.shadowedLine(from, to, lineColor, lineThickness);
                Lines.line(from, to, 0xFFFFFFFF, coreThickness);
            } else {
                Lines.line(from, to, lineColor, plainThickness);
            }
        }

        if (outline) {
            for (int index = 1; index < display.size() - 1; index++) {
                Lines.point(display.get(index), lineColor, jointPointSize);
            }

            Circles.circle(display.getLast(), landingRadius, lineColor, plainThickness);
        }
    }

    private List<Vec3d> simulate(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ItemStack stack = player.getMainHandStack();
        Item item = stack.getItem();
        float speed;
        float gravity;

        if (item instanceof BowItem) {
            if (!player.isUsingItem()) {
                return List.of();
            }

            float pull = BowItem.getPullProgress(player.getItemUseTime());

            if (pull < minBowPull) {
                return List.of();
            }

            speed = pull * 3.0F;
            gravity = arrowGravity;
        } else if (item instanceof TridentItem) {
            speed = 2.5F;
            gravity = arrowGravity;
        } else if (item instanceof EnderPearlItem || item instanceof SnowballItem
            || item instanceof EggItem || item instanceof ExperienceBottleItem) {
            speed = thrownSpeed;
            gravity = thrownGravity;
        } else {
            return List.of();
        }

        int maxSteps = (int) settings.get(distanceSetting).number;
        Vec3d position = player.getEyePos();
        Vec3d velocity = player.getRotationVec(1.0F).multiply(speed).add(player.getVelocity());
        List<Vec3d> points = new ArrayList<>();

        if (velocity.lengthSquared() > 0.0) {
            position = position.add(velocity.normalize().multiply(startOffset));
        }

        points.add(position);

        for (int step = 0; step < maxSteps; step++) {
            Vec3d next = position.add(velocity);
            BlockHitResult hit = client.world.raycast(new RaycastContext(position, next,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));

            if (hit.getType() == HitResult.Type.BLOCK) {
                points.add(hit.getPos());
                break;
            }

            points.add(next);
            velocity = velocity.multiply(airDrag);
            velocity = new Vec3d(velocity.x, velocity.y - gravity, velocity.z);
            position = next;
        }

        return points;
    }
}
