package wtf.vexance.modules.impl.world;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import wtf.vexance.config.HitboxesConfig;
import wtf.vexance.modules.impl.render.Esp;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Ui;


public final class Hitboxes extends Module {
    private static final double zone = 64.0;
    private static final double zoneSquared = zone * zone;
    private static final float lookLength = 2.2F;

    public Hitboxes() {
        super(4, "Hitboxes", "Рамки и заливка хитбоксов сущностей", 0xE55B, true,
            Setting.check("Заполнение", true),
            Setting.slider("Прозрачность", 0.01F, 0.9F, 0.01F, 0.18F, null),
            Setting.slider("Толщина", 0.5F, 3.0F, 0.1F, 1.2F, null),
            Setting.check("Линии глаз", false),
            Setting.color("Цвет", 0xFF57A6FF));

        settings.get(1).visibleWhen(() -> settings.get(0).checked);
    }

    @Override
    protected void sync() {
        HitboxesConfig.enabled = enabled;
        HitboxesConfig.fill = setting("Заполнение").checked;
        HitboxesConfig.fillAlpha = setting("Прозрачность").number;
        HitboxesConfig.thickness = setting("Толщина").number;
        HitboxesConfig.eyeLines = setting("Линии глаз").checked;
        HitboxesConfig.color = setting("Цвет").color;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!HitboxesConfig.enabled || client.player == null || client.world == null) {
            return;
        }

        try {
            client.debugHudEntryList.setEntryVisibility(
                DebugHudEntries.ENTITY_HITBOXES, DebugHudEntryVisibility.NEVER);
        } catch (Throwable throwable) {
        }
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HitboxesConfig.enabled || client.world == null || client.player == null) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = camera.getCameraPos();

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

            drawEntity(entity, current, partial);
        }
    }

    private static boolean shouldDraw(Entity entity) {
        return Esp.matchesTargets(entity);
    }

    private Setting setting(String name) {
        for (Setting setting : settings) {
            if (setting.name.equals(name)) {
                return setting;
            }
        }

        throw new IllegalArgumentException(name);
    }

    private static void drawEntity(Entity entity, Vec3d current, float partial) {
        DrawStyle style = style();
        Vec3d offset = current.subtract(entity.getEntityPos());

        GizmoDrawing.box(entity.getBoundingBox().offset(offset), style);

        if (entity instanceof EnderDragonEntity dragon) {
            for (EnderDragonPart part : dragon.getBodyParts()) {
                Vec3d partOffset = part.getLerpedPos(partial).subtract(part.getEntityPos());

                GizmoDrawing.box(part.getBoundingBox().offset(partOffset), style);
            }
        }

        if (HitboxesConfig.eyeLines && entity instanceof LivingEntity) {
            drawEye(entity, entity.getBoundingBox().offset(offset), current, partial);
        }
    }

    private static DrawStyle style() {
        int edge = Ui.withAlpha(HitboxesConfig.color, 230);

        if (HitboxesConfig.fill && HitboxesConfig.fillAlpha > 0.01F) {
            int fill = Ui.withAlpha(HitboxesConfig.color,
                Math.round(255.0F * HitboxesConfig.fillAlpha));

            return DrawStyle.filledAndStroked(edge, HitboxesConfig.thickness, fill);
        }

        return DrawStyle.stroked(edge, HitboxesConfig.thickness);
    }

    private static void drawEye(Entity entity, Box box, Vec3d current, float partial) {
        float eye = entity.getStandingEyeHeight();
        Box eyeBox = new Box(box.minX, box.minY + eye - 0.01, box.minZ,
            box.maxX, box.minY + eye + 0.01, box.maxZ);

        GizmoDrawing.box(eyeBox,
            DrawStyle.stroked(Ui.withAlpha(HitboxesConfig.color, 160), 1.0F));

        Vec3d eyes = current.add(0.0, eye, 0.0);
        Vec3d look = entity.getRotationVec(partial);
        Vec3d end = eyes.add(look.x * lookLength, look.y * lookLength,
            look.z * lookLength);

        GizmoDrawing.arrow(eyes, end, Ui.withAlpha(HitboxesConfig.color, 190));
    }
}
