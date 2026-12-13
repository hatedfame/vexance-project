package wtf.vexance.render.atmosphere;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.config.AtmosphereConfig;

public final class SnowPrank {
    public record Pose(float yaw, float lean, float armRaise, float armForward) {
    }

    private static final long digNanos = 1_000_000_000L;
    private static final long packNanos = 1_000_000_000L;
    private static final long rollNanos = 1_400_000_000L;
    private static final long liftNanos = 900_000_000L;
    private static final long throwNanos = 1_000_000_000L;
    private static final long cycleNanos =
        digNanos + packNanos + rollNanos + liftNanos + throwNanos;
    private static final long aimNanos = digNanos + packNanos + rollNanos;
    private static final long restMinNanos = 700_000_000L;
    private static final long restExtraNanos = 1_300_000_000L;
    private static final long stillNanos = 800_000_000L;
    private static final double stillEpsilon = 0.12D;
    private static final double pileRange = 1.5D;
    private static final double throwRange = 24.0D;
    private static final double snowballSpeed = 16.0D;
    private static final double gravity = 5.0D;
    private static final double degToRad = Math.PI / 180.0D;
    private static final float snowballRadius = 0.30F;
    private static final float fingerDrop = 0.12F;
    private static final float shakeDecay = 0.8F;
    private static final float shakeTrigger = 22.0F;
    private static final float shakeClear = 0.6F;

    private static final Map<Long, Work> work = new HashMap<>();
    private static final Map<Long, Long> restUntil = new HashMap<>();
    private static final List<ThrownSnowball> snowballs = new ArrayList<>();

    private static Vec3d lastPlayerPos;
    private static long stillSince;
    private static long lastTick;
    private static float lastYaw;
    private static float lastPitch;
    private static float shakeEnergy;
    private static float screenSnow;
    private static boolean shakeInitialized;

    private SnowPrank() {
    }

    public static float screenIntensity() {
        return screenSnow;
    }

    public static Pose pose(long key, long now, float fallbackYaw) {
        Work current = work.get(key);

        if (current == null) {
            return new Pose(fallbackYaw, 0.0F, 0.0F, 0.0F);
        }

        return pose(current, now - current.startedAt);
    }

    public static void tick(MinecraftClient client) {
        if (!active(client)) {
            reset();
            return;
        }

        long now = System.nanoTime();
        float delta = lastTick == 0L ? 0.016F : Math.min(0.05F, (now - lastTick) / 1.0E9F);
        lastTick = now;

        updateStill(client, now);
        updateShake(client);
        updateWork(client, now);
        updateSnowballs(client, delta, now);
    }

    public static void render(WorldRenderContext context, MinecraftClient client) {
        if (!active(client) || client.world == null || client.player == null) {
            return;
        }

        RenderLayer layer = SnowRenderLayer.layer();
        VertexConsumer consumer = context.consumers().getBuffer(layer);
        MatrixStack.Entry entry = context.matrices().peek();
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        long now = System.nanoTime();

        for (Map.Entry<Long, SnowmanPlacement> placed
            : AtmosphereSnowmanRenderer.placements().entrySet()) {
            SnowmanPlacement snowman = placed.getValue();
            Vec3d snowmanPos = new Vec3d(snowman.x(), snowman.y(), snowman.z());

            if (cameraPos.distanceTo(snowmanPos) > 30.0D) {
                continue;
            }

            Work current = work.get(placed.getKey());

            if (current == null) {
                continue;
            }

            long elapsed = now - current.startedAt;

            if (elapsed < 0L || elapsed > cycleNanos) {
                continue;
            }

            Pose pose = pose(current, elapsed);
            Vec3d ball = ballPosition(current, snowman, pose, elapsed).subtract(cameraPos);
            AtmosphereSnowmanRenderer.emitSnowball(consumer, entry, ball, workRadius(elapsed));
        }

        for (ThrownSnowball snowball : snowballs) {
            if (cameraPos.distanceTo(snowball.position) > 36.0D) {
                continue;
            }

            AtmosphereSnowmanRenderer.emitSnowball(consumer, entry,
                snowball.position.subtract(cameraPos), snowballRadius);
        }
    }

    private static Pose pose(Work current, long elapsed) {
        float yaw = yawAt(current, elapsed);
        float lean;
        float armRaise;
        float armForward;

        if (elapsed < digNanos) {
            float progress = smoothstep(elapsed / (float) digNanos);
            lean = 40.0F * progress;
            armRaise = -0.30F * progress;
            armForward = 0.95F * progress;
        } else if (elapsed < digNanos + packNanos) {
            float progress = smoothstep((elapsed - digNanos) / (float) packNanos);
            lean = 40.0F - 2.0F * progress;
            armRaise = -0.30F - 0.05F * progress;
            armForward = 0.95F - 0.10F * progress;
        } else if (elapsed < aimNanos) {
            float progress = (elapsed - digNanos - packNanos) / (float) rollNanos;
            lean = 38.0F + 2.0F * MathHelper.sin(progress * (float) Math.PI * 4.0F);
            armRaise = -0.35F;
            armForward = 0.85F;
        } else if (elapsed < aimNanos + liftNanos) {
            float progress = smoothstep((elapsed - aimNanos) / (float) liftNanos);
            lean = 38.0F - 32.0F * progress;
            armRaise = -0.35F + 0.45F * progress;
            armForward = 0.85F - 0.30F * progress;
        } else if (elapsed < cycleNanos) {
            float progress = (elapsed - aimNanos - liftNanos) / (float) throwNanos;

            if (progress < 0.45F) {
                float windup = smoothstep(progress / 0.45F);
                lean = 6.0F - 22.0F * windup;
                armRaise = 0.10F + 0.35F * windup;
                armForward = 0.55F + 0.20F * windup;
            } else {
                float release = smoothstep((progress - 0.45F) / 0.55F);
                lean = -16.0F + 36.0F * release;
                armRaise = 0.45F - 0.15F * release;
                armForward = 0.75F - 0.20F * release;
            }
        } else {
            lean = 0.0F;
            armRaise = 0.0F;
            armForward = 0.0F;
        }

        return new Pose(yaw, lean, armRaise, armForward);
    }

    private static float yawAt(Work current, long elapsed) {
        if (elapsed < aimNanos) {
            return current.pileYaw;
        }

        float progress = MathHelper.clamp(
            (elapsed - aimNanos) / (float) (liftNanos + throwNanos * 0.75F), 0.0F, 1.0F);
        return blendYaw(current.pileYaw, current.aimYaw, smoothstep(progress));
    }

    private static boolean active(MinecraftClient client) {
        return AtmosphereConfig.enabled && AtmosphereConfig.snowmen
            && "Снег".equals(AtmosphereConfig.precipitation)
            && client.world != null && client.player != null && client.currentScreen == null;
    }

    private static void reset() {
        work.clear();
        restUntil.clear();
        snowballs.clear();
        lastPlayerPos = null;
        stillSince = 0L;
        lastTick = 0L;
        shakeEnergy = 0.0F;
        shakeInitialized = false;
        screenSnow = 0.0F;
    }

    private static void updateStill(MinecraftClient client, long now) {
        Vec3d position = client.player.getLerpedPos(1.0F);

        if (lastPlayerPos == null) {
            lastPlayerPos = position;
            stillSince = now;
            return;
        }

        double dx = position.x - lastPlayerPos.x;
        double dz = position.z - lastPlayerPos.z;

        if (dx * dx + dz * dz > stillEpsilon * stillEpsilon) {
            stillSince = now;
        }

        lastPlayerPos = position;
    }

    private static void updateShake(MinecraftClient client) {
        float yaw = client.player.getYaw();
        float pitch = client.player.getPitch();

        if (!shakeInitialized) {
            shakeInitialized = true;
            lastYaw = yaw;
            lastPitch = pitch;
            return;
        }

        float deltaYaw = Math.abs(MathHelper.wrapDegrees(yaw - lastYaw));
        float deltaPitch = Math.abs(pitch - lastPitch);
        lastYaw = yaw;
        lastPitch = pitch;
        shakeEnergy = shakeEnergy * shakeDecay + (deltaYaw + deltaPitch) * 0.7F;

        if (shakeEnergy > shakeTrigger && screenSnow > 0.0F) {
            screenSnow = Math.max(0.0F, screenSnow - shakeClear);
            shakeEnergy = 0.0F;
        }
    }

    private static void updateWork(MinecraftClient client, long now) {
        Set<Long> keys = AtmosphereSnowmanRenderer.placements().keySet();
        work.keySet().removeIf(key -> !keys.contains(key));
        restUntil.keySet().removeIf(key -> !keys.contains(key));

        boolean playerStill = now - stillSince >= stillNanos;
        Vec3d target = client.player.getLerpedPos(1.0F).add(0.0D, 0.9D, 0.0D);

        for (Long key : keys) {
            SnowmanPlacement snowman = AtmosphereSnowmanRenderer.placements().get(key);
            Vec3d origin = new Vec3d(snowman.x(), snowman.y() + 0.8D * snowman.scale(),
                snowman.z());
            Work current = work.get(key);

            if (current == null) {
                if (!playerStill || now < restUntil.getOrDefault(key, 0L)
                    || origin.distanceTo(target) > throwRange) {
                    continue;
                }

                AccumulatedSnow.SnowPile pile = AccumulatedSnow.nearestPile(client,
                    snowman.x(), snowman.y(), snowman.z(), pileRange);

                if (pile == null) {
                    pile = AccumulatedSnow.snowmanPile(client, snowman);
                }

                if (pile == null) {
                    continue;
                }

                float pileYaw = yawToward(snowman.x(), snowman.z(), pile.x(), pile.z());
                work.put(key, new Work(now, pile, pileYaw));
                AccumulatedSnow.consume(pile);
                continue;
            }

            long elapsed = now - current.startedAt;

            if (elapsed < cycleNanos) {
                if (elapsed >= aimNanos) {
                    current.aimYaw = yawToward(snowman.x(), snowman.z(), target.x, target.z);
                }
                continue;
            }

            if (playerStill && origin.distanceTo(target) <= throwRange) {
                Pose releasePose = pose(current, cycleNanos - 1L);
                Vec3d release = ballPosition(current, snowman, releasePose, cycleNanos - 1L);
                throwAt(release, target, client, now);
            }

            work.remove(key);
            restUntil.put(key, now + restMinNanos
                + (long) (Math.random() * restExtraNanos));
        }
    }

    private static void throwAt(Vec3d spawn, Vec3d target, MinecraftClient client, long now) {
        Vec3d aim = target.add((Math.random() - 0.5D) * 0.7D,
            (Math.random() - 0.5D) * 0.35D, (Math.random() - 0.5D) * 0.7D).subtract(spawn);
        double horizontal = Math.hypot(aim.x, aim.z);
        double flight = Math.max(0.25D, horizontal / snowballSpeed);
        Vec3d velocity = new Vec3d(aim.x / flight,
            aim.y / flight + 0.5D * gravity * flight, aim.z / flight);
        snowballs.add(new ThrownSnowball(spawn, velocity, now));
        client.world.playSound(client.player, spawn.x, spawn.y, spawn.z,
            SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F,
            0.9F + (float) Math.random() * 0.25F);
    }

    private static void updateSnowballs(MinecraftClient client, float delta, long now) {
        Vec3d target = client.player.getLerpedPos(1.0F).add(0.0D, 0.9D, 0.0D);
        Iterator<ThrownSnowball> iterator = snowballs.iterator();

        while (iterator.hasNext()) {
            ThrownSnowball snowball = iterator.next();
            snowball.position = snowball.position.add(snowball.velocity.multiply(delta));
            snowball.velocity = snowball.velocity.multiply(1.0F - 0.05F * delta)
                .add(0.0D, -gravity * delta, 0.0D);

            if (snowball.position.distanceTo(target) < 0.8D) {
                screenSnow = 1.0F;
                client.world.playSound(client.player, snowball.position.x, snowball.position.y,
                    snowball.position.z, SoundEvents.BLOCK_SNOW_HIT, SoundCategory.NEUTRAL,
                    0.85F, 0.85F + (float) Math.random() * 0.2F);
                iterator.remove();
                continue;
            }

            if (now - snowball.bornAt > 6_000_000_000L
                || snowball.position.y < target.y - 12.0D) {
                iterator.remove();
            }
        }
    }

    private static Vec3d handPosition(SnowmanPlacement snowman, Pose pose) {
        float armY = 1.43F + pose.armRaise() - fingerDrop;
        float armZ = 0.02F + pose.armForward() * 0.78F;
        double lean = pose.lean() * degToRad;
        double forward = (armY * Math.sin(lean) + armZ * Math.cos(lean)) * snowman.scale();
        double height = (armY * Math.cos(lean) - armZ * Math.sin(lean)) * snowman.scale();
        double yaw = pose.yaw() * degToRad;
        return new Vec3d(snowman.x() + Math.sin(yaw) * forward,
            snowman.y() + height,
            snowman.z() + Math.cos(yaw) * forward);
    }

    private static Vec3d ballPosition(Work current, SnowmanPlacement snowman, Pose pose,
        long elapsed) {
        Vec3d hand = handPosition(snowman, pose);
        Vec3d pile = new Vec3d(current.pile.x(),
            current.pile.y() + workRadius(elapsed) * 0.5D, current.pile.z());

        if (elapsed < digNanos) {
            return pile;
        }

        if (elapsed < digNanos + packNanos) {
            float progress = (elapsed - digNanos) / (float) packNanos;
            double press = MathHelper.sin(progress * (float) Math.PI * 6.0F)
                * 0.05D * snowman.scale();
            Vec3d lifted = hand.add(0.0D, press, 0.0D);

            if (progress < 0.25F) {
                return pile.lerp(lifted, smoothstep(progress / 0.25F));
            }

            return lifted;
        }

        if (elapsed < aimNanos) {
            float progress = (elapsed - digNanos - packNanos) / (float) rollNanos;
            double forward = Math.hypot(hand.x - snowman.x(), hand.z - snowman.z());
            double yaw = pose.yaw() * degToRad;
            double side = MathHelper.sin(progress * (float) Math.PI * 8.0F)
                * 0.12D * snowman.scale();
            return new Vec3d(
                snowman.x() + Math.sin(yaw) * forward - Math.cos(yaw) * side,
                snowman.y() + snowballRadius + Math.abs(side) * 0.15D,
                snowman.z() + Math.cos(yaw) * forward + Math.sin(yaw) * side);
        }

        if (elapsed < aimNanos + liftNanos) {
            float progress = smoothstep((elapsed - aimNanos) / (float) liftNanos);
            Vec3d ground = new Vec3d(hand.x, snowman.y() + snowballRadius, hand.z);
            return ground.lerp(hand, progress);
        }

        return hand;
    }

    private static float workRadius(long elapsed) {
        if (elapsed < digNanos) {
            return 0.08F + 0.12F * elapsed / (float) digNanos;
        }

        if (elapsed < digNanos + packNanos) {
            float progress = (elapsed - digNanos) / (float) packNanos;
            return 0.20F + 0.10F * progress;
        }

        return snowballRadius;
    }

    private static float yawToward(double fromX, double fromZ, double toX, double toZ) {
        return (float) Math.toDegrees(Math.atan2(toX - fromX, toZ - fromZ));
    }

    private static float blendYaw(float from, float to, float progress) {
        return from + MathHelper.wrapDegrees(to - from) * progress;
    }

    private static float smoothstep(float value) {
        float clamped = MathHelper.clamp(value, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static final class Work {
        private final long startedAt;
        private final AccumulatedSnow.SnowPile pile;
        private final float pileYaw;
        private float aimYaw;

        private Work(long startedAt, AccumulatedSnow.SnowPile pile, float pileYaw) {
            this.startedAt = startedAt;
            this.pile = pile;
            this.pileYaw = pileYaw;
            this.aimYaw = pileYaw;
        }
    }

    private static final class ThrownSnowball {
        private Vec3d position;
        private Vec3d velocity;
        private final long bornAt;

        private ThrownSnowball(Vec3d position, Vec3d velocity, long bornAt) {
            this.position = position;
            this.velocity = velocity;
            this.bornAt = bornAt;
        }
    }
}
