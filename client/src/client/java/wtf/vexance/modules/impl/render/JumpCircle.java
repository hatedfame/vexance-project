package wtf.vexance.modules.impl.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.Gizmo;
import net.minecraft.world.debug.gizmo.GizmoDrawer;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;

public final class JumpCircle extends Module {
    private static final int sides = 56;

    private final List<Ring> rings = new ArrayList<>();
    private boolean wasOnGround = true;
    private long lastNanos;

    public JumpCircle() {
        super(5, "JumpCircle", "Кольцо под ногами при прыжке и приземлении", 0xE188, false,
            Setting.check("Взлёт", true),
            Setting.check("Посадка", false),
            Setting.slider("Радиус", 0.4F, 3.0F, 0.1F, 1.6F, null),
            Setting.slider("Время", 0.3F, 2.0F, 0.1F, 0.8F, "с"),
            Setting.slider("Прозрачность", 0.05F, 1.0F, 0.05F, 0.8F, null),
            Setting.color("Цвет", 0xFF4EA6FF));

        settings.get(2).visibleWhen(() -> settings.get(0).checked || settings.get(1).checked);
        settings.get(3).visibleWhen(() -> settings.get(0).checked || settings.get(1).checked);
        settings.get(4).visibleWhen(() -> settings.get(0).checked || settings.get(1).checked);
        settings.get(5).visibleWhen(() -> settings.get(0).checked || settings.get(1).checked);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        ClientPlayerEntity player = client.player;

        if (player == null) {
            wasOnGround = true;

            if (!rings.isEmpty()) {
                rings.clear();
            }

            return;
        }

        boolean onGround = player.isOnGround();
        Vec3d feet = player.getEntityPos().add(0.0, 0.03, 0.0);

        if (onGround && !wasOnGround && settings.get(1).checked) {
            rings.add(new Ring(feet, 1.0F));
            rings.add(new Ring(feet, duration() * 0.22F, 0.55F));
        } else if (!onGround && wasOnGround && player.getVelocity().y > 0.08
            && settings.get(0).checked) {
            rings.add(new Ring(feet, 0.6F));
        }

        wasOnGround = onGround;
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (rings.isEmpty() || client.player == null) {
            lastNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;

        float duration = duration();
        float radiusMax = settings.get(2).number;
        float alphaScale = settings.get(3 + 1).number;
        int color = settings.get(5).color;
        Iterator<Ring> iterator = rings.iterator();

        while (iterator.hasNext()) {
            Ring ring = iterator.next();

            ring.age += delta;

            float progress = ring.age / duration;

            if (progress >= 1.0F) {
                iterator.remove();
                continue;
            }

            if (progress < 0.0F) {
                continue;
            }

            float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
            float radius = radiusMax * ring.scale * (0.3F + 0.7F * eased);
            float fade = (1.0F - eased) * (1.0F - eased);
            float fillAlpha = alphaScale * fade * (ring.scale < 1.0F ? 0.10F : 0.15F);

            if (fillAlpha > 0.004F) {
                GizmoDrawing.collect(new Disc(ring.pos, radius,
                    Ui.withAlpha(color, Math.round(255.0F * fillAlpha))));
            }

            float ringAlpha = alphaScale * fade;

            if (ringAlpha > 0.004F) {
                GizmoDrawing.circle(ring.pos, radius,
                    DrawStyle.stroked(Ui.withAlpha(color, Math.round(255.0F * ringAlpha)),
                        1.6F));
            }
        }
    }

    private float duration() {
        return settings.get(3).number;
    }

    private static final class Ring {
        private final Vec3d pos;
        private final float scale;
        private float age;

        private Ring(Vec3d pos, float age, float scale) {
            this.pos = pos;
            this.age = age;
            this.scale = scale;
        }

        private Ring(Vec3d pos, float scale) {
            this(pos, 0.0F, scale);
        }
    }

    private record Disc(Vec3d center, float radius, int color) implements Gizmo {
        @Override
        public void draw(GizmoDrawer drawer, float opacity) {
            for (int i = 0; i < sides; i++) {
                double firstAngle = Math.PI * 2.0 * i / sides;
                double secondAngle = Math.PI * 2.0 * (i + 1) / sides;

                drawer.addPolygon(new Vec3d[] {center, point(firstAngle), point(secondAngle)},
                    color);
            }
        }

        private Vec3d point(double angle) {
            return new Vec3d(center.x + Math.cos(angle) * radius, center.y,
                center.z + Math.sin(angle) * radius);
        }
    }
}
