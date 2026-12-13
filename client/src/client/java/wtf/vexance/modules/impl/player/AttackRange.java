package wtf.vexance.modules.impl.player;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import wtf.vexance.config.AttackRangeConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.WorldProjection;
import wtf.vexance.render.shape.ShapePipeline;

public final class AttackRange extends Module {

    private static final int danger = 0xFFFF5C5C;

    private static final float ringThickness = 0.075F;
    private static final float skeletonRange = 16.0F;
    private static final float mobRange = 1.6F;
    private static final double keepRange = 80.0;
    private static final long combatTimeout = 6_000_000_000L;
    private static final long appearDuration = 260_000_000L;
    private static final long fadeOut = 380_000_000L;

    private static LivingEntity target;
    private static long startedNanos;
    private static long combatNanos;
    private static long moduleOnNanos;
    private static long lastRenderNanos;

    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static final Matrix4f ringMatrix = new Matrix4f();
    private static final Vector3f myPos = new Vector3f();
    private static final Vector3f smoothEnemy = new Vector3f();
    private static LivingEntity smoothTarget;

    private static Vec3d ghostPos;
    private static float ghostRadius;
    private static long ghostNanos;

    private static float soften;

    public AttackRange() {
        super(3, "AttackRange", "Кольцо дистанции атаки вокруг тебя и цели", 0xE664, true,
            Setting.modes("Цели", List.of("Игроки", "Мобы", "Скелет"),
                "Игроки", "Мобы", "Скелет"),
            Setting.check("Приглушать в прыжке", true));
    }

    @Override
    protected void sync() {
        AttackRangeConfig.enabled = enabled;
        AttackRangeConfig.targets = new ArrayList<>(settings.get(0).selected);
        AttackRangeConfig.softenInAir = settings.get(1).checked;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        long now = System.nanoTime();

        if (!AttackRangeConfig.enabled) {
            moduleOnNanos = 0L;
            target = null;
            ghostPos = null;
            return;
        }

        if (moduleOnNanos == 0L) {

            moduleOnNanos = now;
        }

        if (target != null && (client.player == null || client.world == null
            || target.isDead() || target.isRemoved()
            || target.getEntityWorld() != client.world
            || target.squaredDistanceTo(client.player) > keepRange * keepRange
            || now - combatNanos > combatTimeout)) {
            ghostize(target);
        }
    }

    @Override
    public void onAttack(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!AttackRangeConfig.enabled || !(entity instanceof LivingEntity living)
            || client.player == null || living.getEntityWorld() != client.world
            || !living.isAlive() || !matchesTargets(living)) {
            return;
        }

        long now = System.nanoTime();

        if (living != target) {
            ghostize(target);
            startedNanos = now;
        }

        target = living;
        combatNanos = now;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null || (!AttackRangeConfig.enabled
            && ghostPos == null)) {
            lastRenderNanos = 0L;
            return;
        }

        long now = System.nanoTime();
        float delta = lastRenderNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastRenderNanos) / 1.0E9F);
        lastRenderNanos = now;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        Quaternionf rotation = new Quaternionf(camera.getRotation()).conjugate();
        view.rotation(rotation)
            .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        projection.set(WorldProjection.get()).mul(view);
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();

        if (ghostPos != null) {
            float fade = 1.0F - (now - ghostNanos) / (float) fadeOut;

            if (fade <= 0.012F) {
                ghostPos = null;
            } else {
                drawRing(projection, ghostPos.x, ghostPos.y, ghostPos.z, ghostRadius,
                    Theme.accent(), fade * fade * 0.8F, false);
            }
        }

        if (!AttackRangeConfig.enabled || client.player == null) {
            return;
        }

        Vec3d ticked = client.player.getLerpedPos(1.0F);
        smoothPoint(myPos, ticked.x, ticked.y, ticked.z, delta);
        boolean inAir = !client.player.isOnGround();

        float appear = easeOut((now - moduleOnNanos) / (float) appearDuration);
        float pulse = 1.0F + 0.012F * (float) Math.sin(now / 1.0E9 * 3.4);
        float myRadius = reach(client.player) * (0.82F + 0.18F * appear) * pulse;
        float targetSoften = inAir && AttackRangeConfig.softenInAir ? 1.0F : 0.0F;
        soften += (targetSoften - soften) * Math.min(1.0F, delta * 9.0F);
        float myAlpha = appear * 0.9F * (1.0F - 0.62F * soften);
        float myThickness = 1.0F - 0.35F * soften;

        if (target == null) {
            if (myAlpha > 0.012F) {
                drawRing(projection, myPos.x, myPos.y, myPos.z, myRadius,
                    Theme.accent(), myAlpha, false, myThickness);
            }

            return;
        }

        LivingEntity enemy = target;
        float enemyEase = easeOut((now - startedNanos) / (float) appearDuration);
        float enemyRadius = enemyRadius(enemy) * (0.82F + 0.18F * enemyEase) * pulse;
        Vec3d tickedEnemy = enemy.getLerpedPos(1.0F);

        if (enemy != smoothTarget) {

            smoothTarget = enemy;
            smoothEnemy.set(tickedEnemy.x, tickedEnemy.y, tickedEnemy.z);
        } else {
            smoothPoint(smoothEnemy, tickedEnemy.x, tickedEnemy.y, tickedEnemy.z, delta);
        }

        double distance = horizontalDistance(myPos, smoothEnemy);

        drawRing(projection, smoothEnemy.x, smoothEnemy.y, smoothEnemy.z, enemyRadius,
            distance <= enemyRadius ? danger : Theme.accent(),
            appear * enemyEase, distance <= enemyRadius);

        if (myAlpha > 0.012F) {
            drawRing(projection, myPos.x, myPos.y, myPos.z, myRadius,
                distance <= myRadius ? danger : Theme.accent(),
                myAlpha, distance <= myRadius, myThickness);
        }
    }

    private static void smoothPoint(Vector3f point, double x, double y, double z, float delta) {
        float step = Math.min(1.0F, delta * 18.0F);
        point.set((float) (point.x + ((x - point.x) * step)),
            (float) (point.y + ((y - point.y) * step)),
            (float) (point.z + ((z - point.z) * step)));
    }

    private static void drawRing(Matrix4f projection, double px, double py, double pz,
        float radius, int color, float alpha, boolean danger) {
        drawRing(projection, px, py, pz, radius, color, alpha, danger, 1.0F);
    }

    private static void drawRing(Matrix4f projection, double px, double py, double pz,
        float radius, int color, float alpha, boolean danger, float thicknessScale) {
        if (alpha <= 0.012F || radius <= 0.01F) {
            return;
        }

        Matrix4f matrix = ringMatrix.set(projection)
            .translate((float) px, (float) (py + 0.06), (float) pz)
            .rotateX((float) (Math.PI * 0.5));

        if (thicknessScale > 0.85F) {
            ShapePipeline.circle(matrix, 0.0F, 0.0F, radius,
                Ui.withAlpha(color, Math.round(15.0F * alpha)));
        }

        ShapePipeline.ring(matrix, 0.0F, 0.0F, radius, ringThickness * thicknessScale,
            Ui.withAlpha(color, Math.round(215.0F * alpha)));

        if (danger && thicknessScale > 0.85F) {
            ShapePipeline.glow(matrix, 0.0F, 0.0F, radius, 0.45F,
                Ui.withAlpha(color, Math.round(30.0F * alpha)));
        }
    }

    private static boolean matchesTargets(LivingEntity living) {
        List<String> targets = AttackRangeConfig.targets;

        if (targets == null || targets.isEmpty()) {
            return false;
        }

        if (living instanceof PlayerEntity) {
            return targets.contains("Игроки");
        }

        if (living instanceof SkeletonEntity) {

            return targets.contains("Скелет");
        }

        if (living instanceof PassiveEntity) {
            return false;
        }

        return living instanceof MobEntity && targets.contains("Мобы");
    }

    private static float enemyRadius(LivingEntity enemy) {
        if (enemy instanceof SkeletonEntity) {
            return skeletonRange;
        }

        if (enemy instanceof PlayerEntity) {
            return reach(enemy);
        }

        return mobRange;
    }

    private static float reach(LivingEntity living) {
        return Math.max(1.0F, Math.min(6.0F,
            (float) living.getAttributeValue(EntityAttributes.ENTITY_INTERACTION_RANGE)));
    }

    private static void ghostize(LivingEntity living) {
        target = null;

        if (living == null) {
            return;
        }

        ghostPos = living.getLerpedPos(1.0F);
        ghostRadius = enemyRadius(living);
        ghostNanos = System.nanoTime();
    }

    private static double horizontalDistance(Vector3f a, Vector3f b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static float easeOut(float value) {
        float t = Math.max(0.0F, Math.min(1.0F, value));
        return 1.0F - (1.0F - t) * (1.0F - t);
    }
}
