package wtf.vexance.modules.impl.player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import wtf.vexance.combat.RaycastUtil;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.config.MissDetectorConfig;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.hud.Notifications;

public final class MissDetector extends Module {
    private static final char missIcon = (char) 0xE4F5;
    private static final int missColor = 0xFFDE6B7E;
    private static final double reach = 6.0D;
    private static final int verifyTicks = 18;

    private static final List<PendingAttack> pending = new ArrayList<>();

    private static Entity hitEntity;
    private static float attackYaw;
    private static float attackPitch;
    private static boolean swinging;

    public MissDetector() {
        super(3, "MissDetector", "Показывает причину промаха по цели", 0xE266, false,
            Setting.check("Только игроки", false));
    }

    @Override
    protected void sync() {
        MissDetectorConfig.enabled = enabled;
        MissDetectorConfig.playersOnly = settings.get(0).checked;
    }

    @Override
    public void tick(MinecraftClient client) {
        sync();

        if (!MissDetectorConfig.enabled || client.player == null || client.world == null) {
            pending.clear();
            return;
        }

        Iterator<PendingAttack> iterator = pending.iterator();

        while (iterator.hasNext()) {
            PendingAttack attack = iterator.next();
            LivingEntity target = attack.target;

            if (!target.isAlive() || target.getEntityWorld() != client.world) {
                iterator.remove();
                continue;
            }

            if (target.getHealth() < attack.health - 0.001F) {
                iterator.remove();
                continue;
            }

            if (client.player.age >= attack.deadline) {
                report(client, target, attack.yaw, attack.pitch);
                iterator.remove();
            }
        }
    }

    public static void begin(boolean cooldownReady) {
        hitEntity = null;
        swinging = MissDetectorConfig.enabled && cooldownReady;

        if (swinging) {
            attackYaw = currentYaw();
            attackPitch = currentPitch();
        }
    }

    public static void hit(Entity entity) {
        if (swinging) {
            hitEntity = entity;
        }
    }

    public static void attack(LivingEntity target) {
        if (!MissDetectorConfig.enabled || target == null) {
            return;
        }

        register(target, currentYaw(), currentPitch());
    }

    public static void finish() {
        if (!swinging) {
            return;
        }

        swinging = false;

        if (hitEntity instanceof LivingEntity living) {
            register(living, attackYaw, attackPitch);
        } else if (hitEntity == null) {
            MinecraftClient client = MinecraftClient.getInstance();

            if (client.player != null && client.world != null) {
                LivingEntity intended = findTarget(client);

                if (intended != null) {
                    report(client, intended, attackYaw, attackPitch);
                }
            }
        }

        hitEntity = null;
    }

    private static void register(LivingEntity target, float yaw, float pitch) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        pending.add(new PendingAttack(target, target.getHealth(),
            client.player.age + verifyTicks, yaw, pitch));
    }

    private static void report(MinecraftClient client, LivingEntity intended, float yaw,
        float pitch) {
        if (MissDetectorConfig.playersOnly && !(intended instanceof PlayerEntity)) {
            return;
        }

        String name = intended.getName().getString();
        String reason = reason(client, intended, yaw, pitch);
        Notifications.post(missIcon, missColor, "Missed crit to " + name + " due to " + reason);
    }

    private static String reason(MinecraftClient client, LivingEntity intended, float yaw,
        float pitch) {
        if (RaycastUtil.rayTraceEntity(yaw, pitch, reach, intended, true)) {
            return "anticheat";
        }

        Vec3d from = client.player.getEyePos();
        HitResult ray = client.world.raycast(new RaycastContext(from, intended.getEyePos(),
            RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, intended));

        if (ray.getType() == HitResult.Type.BLOCK) {
            return "occlusion";
        }

        return "rotation";
    }

    private static LivingEntity findTarget(MinecraftClient client) {
        Vec3d eyes = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0F);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == client.player
                || !living.isAlive() || living.isInvisible()) {
                continue;
            }

            if (MissDetectorConfig.playersOnly && !(living instanceof PlayerEntity)) {
                continue;
            }

            Vec3d delta = living.getEyePos().subtract(eyes);
            double distance = delta.length();

            if (distance > reach || distance < 0.1D) {
                continue;
            }

            double dot = delta.multiply(1.0D / distance).dotProduct(look);

            if (dot < -0.3D) {
                continue;
            }

            double score = distance - dot * 2.0D;

            if (score < bestScore) {
                bestScore = score;
                best = living;
            }
        }

        return best;
    }

    private static float currentYaw() {
        RotationManager manager = RotationManager.get();
        Float packetYaw = manager.getPacketYaw();

        if (packetYaw != null) {
            return packetYaw;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null ? 0.0F : client.player.getYaw();
    }

    private static float currentPitch() {
        RotationManager manager = RotationManager.get();

        if (manager.isControlling()) {
            return manager.getPacketPitch();
        }

        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null ? 0.0F : client.player.getPitch();
    }

    private static final class PendingAttack {
        private final LivingEntity target;
        private final float health;
        private final int deadline;
        private final float yaw;
        private final float pitch;

        private PendingAttack(LivingEntity target, float health, int deadline, float yaw,
            float pitch) {
            this.target = target;
            this.health = health;
            this.deadline = deadline;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}
