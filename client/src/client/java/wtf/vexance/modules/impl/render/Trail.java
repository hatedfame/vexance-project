package wtf.vexance.modules.impl.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;

public final class Trail extends Module {
    private static final float stepLife = 0.7F;
    private static final float sparkLife = 1.2F;
    private static final float ribbonLife = 1.4F;
    private static final float gravity = 0.05F;

    private final Random random = new Random();
    private final List<Step> steps = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final List<Node> path = new ArrayList<>();
    private Vec3d lastPos;
    private double distancePool;
    private long lastNanos;

    public Trail() {
        super(5, "Trail", "След за игроком: шаги, искры или лента пути", 0xE542, false,
            Setting.choice("Режим", "Шаги", "Шаги", "Искры", "Лента"),
            Setting.slider("Размер", 0.3F, 2.0F, 0.1F, 1.0F, null),
            Setting.slider("Плотность", 0.2F, 3.0F, 0.1F, 1.0F, null),
            Setting.color("Цвет", 0xFF4EA6FF));

        settings.get(2).visibleWhen(() -> settings.get(0).selected.contains("Шаги")
            || settings.get(0).selected.contains("Искры"));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        ClientPlayerEntity player = client.player;

        if (player == null) {
            lastPos = null;
            steps.clear();
            sparks.clear();
            path.clear();
            return;
        }

        String mode = settings.get(0).selected.get(0);
        Vec3d pos = player.getEntityPos();

        if (lastPos == null) {
            lastPos = pos;
            return;
        }

        double step = pos.subtract(lastPos).horizontalLength();
        float density = settings.get(2).number;

        if (step > 0.02) {
            if (mode.equals("Шаги") && player.isOnGround()) {
                distancePool += step;
                double stride = 1.15 / density;

                while (distancePool >= stride) {
                    distancePool -= stride;
                    Vec3d point = pos.add((random.nextDouble() - 0.5) * 0.16, 0.03,
                        (random.nextDouble() - 0.5) * 0.16);

                    steps.add(new Step(point));
                }
            } else if (mode.equals("Искры") && step > 0.05) {
                Vec3d velocity = player.getVelocity();
                int count = 1 + (int) (density * (step > 0.18 ? 1.5F : 0.5F));

                for (int i = 0; i < count; i++) {
                    sparks.add(new Spark(
                        pos.add((random.nextDouble() - 0.5) * 0.4, 0.06,
                            (random.nextDouble() - 0.5) * 0.4),
                        velocity.x * 0.25 + (random.nextDouble() - 0.5) * 0.02,
                        0.02 + random.nextDouble() * 0.045,
                        velocity.z * 0.25 + (random.nextDouble() - 0.5) * 0.02));
                }
            } else if (mode.equals("Лента")) {
                path.add(new Node(pos.add(0.0, 0.1, 0)));

                if (path.size() > 240) {
                    path.remove(0);
                }
            }
        }

        lastPos = pos;
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if ((steps.isEmpty() && sparks.isEmpty() && path.isEmpty()) || client.player == null) {
            lastNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        String mode = settings.get(0).selected.get(0);
        float size = settings.get(1).number;
        int color = settings.get(3).color;

        if (mode.equals("Шаги")) {
            drawSteps(delta, size, color);
        } else if (mode.equals("Искры")) {
            drawSparks(delta, size, color);
        } else {
            drawRibbon(delta, size, color);
        }
    }

    private void drawSteps(float delta, float size, int color) {
        Iterator<Step> iterator = steps.iterator();

        while (iterator.hasNext()) {
            Step step = iterator.next();

            step.age += delta;

            float progress = step.age / stepLife;

            if (progress >= 1.0F) {
                iterator.remove();
                continue;
            }

            float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
            float alpha = (1.0F - eased) * (1.0F - eased);

            GizmoDrawing.circle(step.pos, 0.05F + 0.24F * size * (0.4F + 0.6F * eased),
                DrawStyle.stroked(Ui.withAlpha(color, Math.round(215.0F * alpha)),
                    1.1F + size));
        }
    }

    private void drawSparks(float delta, float size, int color) {
        Iterator<Spark> iterator = sparks.iterator();

        while (iterator.hasNext()) {
            Spark spark = iterator.next();

            spark.age += delta;
            spark.pos = spark.pos.add(spark.vx * delta, spark.vy * delta, spark.vz * delta);
            spark.vy -= gravity * delta;

            float progress = spark.age / sparkLife;

            if (progress >= 1.0F || spark.vy < -0.1F) {
                iterator.remove();
                continue;
            }

            float alpha = (1.0F - progress) * (1.0F - progress);
            float twinkle = 0.75F + 0.25F * (float) Math.sin(spark.seed
                + spark.age * 14.0F);

            GizmoDrawing.point(spark.pos,
                Ui.withAlpha(color, Math.round(255.0F * alpha * twinkle)), 0.09F * size);
        }
    }

    private void drawRibbon(float delta, float size, int color) {
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);

            node.age += delta;

            if (node.age >= ribbonLife) {
                path.remove(i);
            }
        }

        for (int i = 1; i < path.size(); i++) {
            Node from = path.get(i - 1);
            Node to = path.get(i);
            float young = Math.min(from.age, to.age) / ribbonLife;
            float alpha = (1.0F - young) * (1.0F - young);

            if (alpha < 0.01F) {
                continue;
            }

            GizmoDrawing.line(from.pos, to.pos,
                Ui.withAlpha(color, Math.round(200.0F * alpha)), 1.3F + size);
        }
    }

    private static final class Step {
        private final Vec3d pos;
        private float age;

        private Step(Vec3d pos) {
            this.pos = pos;
        }
    }

    private static final class Spark {
        private Vec3d pos;
        private final float vx;
        private float vy;
        private final float vz;
        private final float seed = (float) (Math.random() * Math.PI * 2.0);
        private float age;

        private Spark(Vec3d pos, double vx, double vy, double vz) {
            this.pos = pos;
            this.vx = (float) vx;
            this.vy = (float) vy;
            this.vz = (float) vz;
        }
    }

    private static final class Node {
        private final Vec3d pos;
        private float age;

        private Node(Vec3d pos) {
            this.pos = pos;
        }
    }
}
