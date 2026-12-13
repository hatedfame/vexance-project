package wtf.vexance.modules.impl.player;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.Gizmo;
import net.minecraft.world.debug.gizmo.GizmoDrawer;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.config.ChinaHatConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;

public final class ChinaHat extends Module {
    private static final int sides = 96;
    private static final float pixel = 0.0625F;
    private static final float ringDrop = 0.04F;
    private static final float coneHeight = 0.42F;
    private static final float ringLift = 0.12F;
    private static final float nimbusScale = 0.6F;

    private static final float[] angles = new float[sides + 1];

    static {
        for (int i = 0; i <= sides; i++) {
            angles[i] = (float) (Math.PI * 2.0 * i / sides);
        }
    }

    public ChinaHat() {
        super(3, "ChinaHat", "Конус-шляпа над головой", 0xE2C3, false,
            Setting.choice("Вид", "Обычный", "Обычный", "Нимб"),
            Setting.slider("Размер", 0.6F, 1.5F, 0.05F, 1.0F, null),
            Setting.color("Цвет", 0xFF57A6FF));
    }

    @Override
    protected void sync() {
        ChinaHatConfig.enabled = enabled;
        ChinaHatConfig.mode = index(settings.get(0));
        ChinaHatConfig.scale = settings.get(1).number;
        ChinaHatConfig.color = settings.get(2).color;
    }

    private static int index(Setting setting) {
        if (setting.selected.isEmpty()) {
            return 0;
        }

        for (int i = 0; i < setting.options.length; i++) {
            if (setting.options[i].equals(setting.selected.get(0))) {
                return i;
            }
        }

        return 0;
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!ChinaHatConfig.enabled || client.world == null || client.player == null) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();

        if (!camera.isThirdPerson()) {
            return;
        }

        PlayerEntity player = client.player;
        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d current = player.getLerpedPos(partial);
        Vec3d offset = current.subtract(player.getEntityPos());
        Box box = player.getBoundingBox().offset(offset);
        float radius = (float) (player.getWidth() * 1.1F * ChinaHatConfig.scale);
        float centerX = (float) ((box.minX + box.maxX) / 2.0F);
        float centerZ = (float) ((box.minZ + box.maxZ) / 2.0F);
        float wave = waveAngle();

        if (ChinaHatConfig.mode == 1) {
            drawNimbus(centerX, (float) (box.maxY + pixel + ringLift), centerZ,
                radius * nimbusScale, wave);
        } else {
            drawCone(centerX, (float) (box.maxY + pixel - ringDrop), centerZ, radius, wave);
        }
    }

    private static void drawCone(float centerX, float ringY, float centerZ, float radius,
        float wave) {
        int baseColor = ChinaHatConfig.color;
        Vec3d apex = new Vec3d(centerX, ringY + coneHeight, centerZ);

        for (int i = 0; i < sides; i++) {
            Vec3d first = ringPoint(centerX, ringY, centerZ, radius, angles[i]);
            Vec3d second = ringPoint(centerX, ringY, centerZ, radius, angles[i + 1]);

            GizmoDrawing.collect(new ConeGizmo(apex, first, second,
                sideColor(baseColor, angles[i], wave, 0.4F, 120)));
            GizmoDrawing.line(first, second,
                sideColor(baseColor, angles[i], wave, 0.6F, 200));
        }
    }

    private static void drawNimbus(float centerX, float ringY, float centerZ, float radius,
        float wave) {
        int baseColor = ChinaHatConfig.color;

        GizmoDrawing.circle(new Vec3d(centerX, ringY, centerZ), radius,
            DrawStyle.stroked(sideColor(baseColor, 0.0F, wave, 0.8F, 230), 1.5F));
    }

    private static Vec3d ringPoint(float centerX, float ringY, float centerZ, float radius,
        float angle) {
        return new Vec3d(centerX + Math.cos(angle) * radius, ringY,
            centerZ + Math.sin(angle) * radius);
    }

    private static int sideColor(int baseColor, float angle, float wave, float brightness,
        int alpha) {
        float fade = 0.75F + 0.25F * (float) Math.sin(angle + wave);

        return Ui.withAlpha(
            (int) ((baseColor >> 16 & 0xFF) * fade * brightness) << 16
                | (int) ((baseColor >> 8 & 0xFF) * fade * brightness) << 8
                | (int) ((baseColor & 0xFF) * fade * brightness),
            (int) (alpha * fade));
    }

    private static float waveAngle() {
        return (System.currentTimeMillis() % 4000L) / 4000.0F
            * (float) (Math.PI * 8.0);
    }

    private record ConeGizmo(Vec3d apex, Vec3d first, Vec3d second, int color)
        implements Gizmo {
        @Override
        public void draw(GizmoDrawer drawer, float opacity) {
            drawer.addPolygon(new Vec3d[] {apex, first, second}, color);
        }
    }
}
