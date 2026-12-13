package wtf.vexance.effects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Quaternionf;
import wtf.vexance.config.KillEffectConfig;
import wtf.vexance.effects.kill.CrystalVisual;
import wtf.vexance.effects.kill.KillVisual;
import wtf.vexance.effects.kill.ShahedVisual;
import wtf.vexance.effects.kill.SingularityVisual;
import wtf.vexance.effects.kill.Victim;

public final class KillEffect {
    private static final float flightTime = 1.8F;
    private static final float spawnHeight = 12.0F;
    private static final float spawnOffset = 7.0F;
    private static final float diveDrop = 1.0F;
    private static final double range = 64.0;
    private static final String shahedMode = "Шахед";
    private static final String crystalMode = "Кристаллизация";
    private static final String singularityMode = "Сингулярность";

    private static final Map<Integer, Float> health = new HashMap<>();
    private static final Set<Integer> killed = new HashSet<>();
    private static final List<KillVisual> visuals = new ArrayList<>();
    private static final Random random = Random.create();

    private KillEffect() {
    }

    public static void tick(MinecraftClient client) {
        if (!KillEffectConfig.enabled || client.player == null || client.world == null) {
            reset(client);
            return;
        }

        Set<Integer> present = new HashSet<>();
        boolean changed = false;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == client.player) {
                continue;
            }

            int id = living.getId();
            present.add(id);
            float current = living.getHealth();
            Float previous = health.get(id);
            boolean dead = living.isDead() || current <= 0.0F;

            if (dead && (previous == null || previous > 0.0F)) {
                if (matchesTarget(living) && killed.add(id)) {
                    capture(living);
                    changed = true;
                }

                health.remove(id);
            } else if (!dead) {
                health.put(id, current);
            }
        }

        if (health.size() > 512) {
            health.keySet().removeIf(id -> !present.contains(id) && !killed.contains(id));
        }

        if (changed) {
            prune();
        }
    }

    public static void onDeath(LivingEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!KillEffectConfig.enabled || client.player == null || entity == null
            || entity == client.player || entity.getEntityWorld() != client.world
            || !matchesTarget(entity)) {
            return;
        }

        if (killed.add(entity.getId())) {
            capture(entity);
            prune();
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!KillEffectConfig.enabled || visuals.isEmpty()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        Quaternionf cameraRotation = client.gameRenderer.getCamera().getRotation();
        long now = System.nanoTime();

        for (int index = visuals.size() - 1; index >= 0; index--) {
            KillVisual visual = visuals.get(index);
            long elapsed = now - visual.startNanos();

            if (elapsed > visual.durationNanos()) {
                visual.dispose(client);
                visuals.remove(index);
                continue;
            }

            float age = elapsed / 1.0E9F;
            visual.update(client, age);
            visual.render(context, client, cameraPos, cameraRotation, age);
        }
    }

    private static void capture(LivingEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.squaredDistanceTo(entity) > range * range) {
            return;
        }

        EntityRenderManager manager = client.getEntityRenderDispatcher();
        EntityRenderState base;

        try {
            base = manager.getAndUpdateRenderState(entity, 1.0F);
        } catch (Exception exception) {
            return;
        }

        EntityRenderer<?, ?> renderer = manager.getRenderer(base);

        if (!(base instanceof LivingEntityRenderState state)
            || !(renderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer)) {
            return;
        }

        EntityModel model = livingRenderer.getModel();
        ModelPart head = null;
        ModelPart hat = null;

        if (model instanceof BipedEntityModel<?> biped) {
            head = biped.head;
            hat = biped.hat;
        }

        if (head == null && model.getRootPart().hasChild("head")) {
            head = model.getRootPart().getChild("head");
        }

        if (hat == null && model.getRootPart().hasChild("hat")) {
            hat = model.getRootPart().getChild("hat");
        }

        Vec3d position = entity.getLerpedPos(1.0F);
        Victim victim = new Victim(state, model, head, hat, position, entity.getBodyYaw(),
            entity.getHeight(), entity.getWidth());
        long now = System.nanoTime();
        KillVisual visual = create(victim, now, client);
        visuals.add(visual);
    }

    private static KillVisual create(Victim victim, long now, MinecraftClient client) {
        String mode = KillEffectConfig.mode;

        if (crystalMode.equals(mode)) {
            return new CrystalVisual(victim, now, random);
        }

        if (singularityMode.equals(mode)) {
            return new SingularityVisual(victim, now, random);
        }

        Vec3d position = victim.position;
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        Vec3d toward = new Vec3d(position.x - camera.x, 0.0, position.z - camera.z);

        if (toward.lengthSquared() < 0.01) {
            toward = new Vec3d(-Math.sin(victim.bodyYaw), 0.0, Math.cos(victim.bodyYaw));
        }

        toward = toward.normalize();
        Vec3d side = new Vec3d(-toward.z, 0.0, toward.x);
        Vec3d spawn = position.subtract(toward.multiply(spawnOffset))
            .add(0.0, spawnHeight, 0.0)
            .add(side.multiply(rand(-2.0, 2.0)));
        Vec3d impact = position.add(0.0, victim.height * 0.55F + 0.2F, 0.0);
        Vec3d control = spawn.lerp(impact, 0.55).add(0.0, -diveDrop, 0.0);
        Vec3d push = impact.subtract(spawn).normalize();
        ShahedVisual visual = new ShahedVisual(victim, spawn, control, impact, push, now, random);
        visual.startEngine(client);
        return visual;
    }

    private static void prune() {
        while (visuals.size() > 8) {
            KillVisual visual = visuals.remove(0);
            visual.dispose(MinecraftClient.getInstance());
        }
    }

    private static void reset(MinecraftClient client) {
        for (KillVisual visual : visuals) {
            visual.dispose(client);
        }

        health.clear();
        killed.clear();
        visuals.clear();
    }

    private static boolean matchesTarget(LivingEntity entity) {
        List<String> targets = KillEffectConfig.targets;

        if (targets == null || targets.isEmpty()) {
            return false;
        }

        if (entity instanceof PlayerEntity) {
            return targets.contains("Игроки");
        }

        if (entity instanceof PassiveEntity) {
            return targets.contains("Мирные");
        }

        if (entity instanceof Monster || entity instanceof HostileEntity) {
            return targets.contains("Мобы");
        }

        return targets.contains("Мобы");
    }

    private static double rand(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }
}
