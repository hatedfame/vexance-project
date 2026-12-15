package wtf.vexance.modules.impl.render;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;

public final class Chams extends Module {
    private static final int edgeAlpha = 235;

    public Chams() {
        super(7, "Chams", "Цветная подсветка сущностей сквозь стены", 0xE26B, false,
            Setting.color("Цвет за стеной", 0xFFFF4D6A),
            Setting.color("Цвет в поле зрения", 0xFF57A6FF),
            Setting.check("Заполнение", true),
            Setting.slider("Прозрачность", 0.01F, 0.9F, 0.01F, 0.22F, null),
            Setting.slider("Толщина", 0.5F, 3.0F, 0.1F, 1.2F, null),
            Setting.slider("Дистанция", 16.0F, 128.0F, 1.0F, 64.0F, null));

        settings.get(3).visibleWhen(() -> settings.get(2).checked);
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || client.world == null || client.player == null) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = camera.getCameraPos();
        double zone = setting("Дистанция").number;
        double zoneSquared = zone * zone;
        boolean fill = setting("Заполнение").checked;
        float fillAlpha = setting("Прозрачность").number;
        float thickness = setting("Толщина").number;
        int behindColor = 0xFF000000 | setting("Цвет за стеной").color;
        int visibleColor = 0xFF000000 | setting("Цвет в поле зрения").color;

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof EnderDragonPart || !shouldDraw(entity)) {
                continue;
            }

            if (entity == client.player && !camera.isThirdPerson()) {
                continue;
            }

            Vec3d current = entity.getLerpedPos(partial);

            if (current.squaredDistanceTo(cameraPos) > zoneSquared) {
                continue;
            }

            boolean visible = hasLineOfSight(client.world, client.player, entity);
            drawEntity(entity, current, partial,
                visible ? visibleColor : behindColor, fill, fillAlpha, thickness);
        }
    }

    private boolean shouldDraw(Entity entity) {
        return entity instanceof LivingEntity && Esp.matchesTargets(entity);
    }

    private Setting setting(String name) {
        for (Setting setting : settings) {
            if (setting.name.equals(name)) {
                return setting;
            }
        }

        throw new IllegalArgumentException(name);
    }

    private static boolean hasLineOfSight(net.minecraft.world.World world, ClientPlayerEntity player,
        Entity entity) {
        Vec3d from = player.getEyePos();
        Vec3d to = entity.getBoundingBox().getCenter();
        HitResult hit = world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    private static void drawEntity(Entity entity, Vec3d current, float partial, int color,
        boolean fill, float fillAlpha, float thickness) {
        Vec3d offset = current.subtract(entity.getEntityPos());
        Box box = entity.getBoundingBox().offset(offset);

        GizmoDrawing.box(box, style(color, fill, fillAlpha, thickness)).ignoreOcclusion();

        if (entity instanceof EnderDragonEntity dragon) {
            for (EnderDragonPart part : dragon.getBodyParts()) {
                Vec3d partOffset = part.getLerpedPos(partial).subtract(part.getEntityPos());
                GizmoDrawing.box(part.getBoundingBox().offset(partOffset),
                    style(color, fill, fillAlpha, thickness)).ignoreOcclusion();
            }
        }
    }

    private static DrawStyle style(int color, boolean fill, float fillAlpha, float thickness) {
        int edge = Ui.withAlpha(color, edgeAlpha);

        if (fill && fillAlpha > 0.01F) {
            int fillColor = Ui.withAlpha(color, Math.round(255.0F * fillAlpha));
            return DrawStyle.filledAndStroked(edge, thickness, fillColor);
        }

        return DrawStyle.stroked(edge, thickness);
    }
}
