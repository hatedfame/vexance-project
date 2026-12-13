package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.TickableSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import wtf.vexance.config.RemovalsConfig;
import wtf.vexance.effects.ShahedModel;

public final class ShahedVisual implements KillVisual {
    private static final float flightTime = 1.8F;
    private static final float fallStart = flightTime + 0.12F;
    private static final float fallEnd = flightTime + 0.85F;
    private static final float fadeStart = flightTime + 1.0F;
    private static final float fadeEnd = flightTime + 2.4F;
    private static final long duration = 5_200_000_000L;

    private final Victim victim;
    private final Vec3d spawn;
    private final Vec3d control;
    private final Vec3d impact;
    private final Vec3d push;
    private final long startNanos;
    private final Blast blast;
    private final Debris[] debris = new Debris[16];
    private DroneEngineSound engine;
    private boolean impacted;
    private long lastTrailNanos;

    public ShahedVisual(Victim victim, Vec3d spawn, Vec3d control, Vec3d impact, Vec3d push,
        long startNanos, Random random) {
        this.victim = victim;
        this.spawn = spawn;
        this.control = control;
        this.impact = impact;
        this.push = push;
        this.startNanos = startNanos;
        this.blast = new Blast(impact, victim.height, random);

        for (int index = 0; index < debris.length; index++) {
            debris[index] = new Debris(random);
        }
    }

    @Override
    public long startNanos() {
        return startNanos;
    }

    @Override
    public long durationNanos() {
        return duration;
    }

    @Override
    public void dispose(MinecraftClient client) {
        if (engine != null) {
            client.getSoundManager().stop(engine);
            engine = null;
        }
    }

    @Override
    public void update(MinecraftClient client, float age) {
        if (age >= flightTime && !impacted) {
            impacted = true;
            dispose(client);
            explode(client);
        }
    }

    @Override
    public void render(WorldRenderContext context, MinecraftClient client, Vec3d cameraPos,
        Quaternionf cameraRotation, float age) {
        if (!impacted) {
            if (System.nanoTime() - lastTrailNanos > 45_000_000L) {
                lastTrailNanos = System.nanoTime();
                trail(client, flightPosition(age));
            }

            drone(context, cameraPos, age);
        }

        body(context, cameraPos, age);

        if (impacted) {
            float blastAge = age - flightTime;
            blast.render(context, cameraPos, cameraRotation, blastAge);
            debris(context, cameraPos, blastAge);
        }
    }

    public void startEngine(MinecraftClient client) {
        engine = new DroneEngineSound(client, this);
        client.getSoundManager().playNextTick(engine);
    }

    private Vec3d flightPosition(float age) {
        float travel = KillRender.clamp(age / flightTime);
        float inverse = 1.0F - travel;
        return spawn.multiply(inverse * inverse)
            .add(control.multiply(2.0F * inverse * travel))
            .add(impact.multiply(travel * travel));
    }

    private Vec3d flightDirection(float age) {
        float travel = KillRender.clamp(age / flightTime);
        Vec3d first = control.subtract(spawn).multiply(2.0F * (1.0F - travel));
        Vec3d second = impact.subtract(control).multiply(2.0F * travel);
        return first.add(second).normalize();
    }

    private void drone(WorldRenderContext context, Vec3d cameraPos, float age) {
        Vec3d position = flightPosition(age);
        Vec3d forward = flightDirection(age);
        Vec3d side = forward.crossProduct(new Vec3d(0.0, 1.0, 0.0));

        if (side.lengthSquared() < 0.0001) {
            side = new Vec3d(1.0, 0.0, 0.0);
        }

        side = side.normalize();
        Vec3d up = side.crossProduct(forward).normalize();
        Matrix4f orientation = new Matrix4f(
            (float) up.x, (float) side.x, (float) forward.x, 0.0F,
            (float) up.y, (float) side.y, (float) forward.y, 0.0F,
            (float) up.z, (float) side.z, (float) forward.z, 0.0F,
            0.0F, 0.0F, 0.0F, 1.0F);
        Quaternionf rotation = new Quaternionf().setFromUnnormalized(orientation);
        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(position.x - cameraPos.x, position.y - cameraPos.y,
            position.z - cameraPos.z);
        matrices.multiply(rotation);
        VertexConsumer consumer = context.consumers().getBuffer(
            RenderLayers.entitySolid(KillRender.textures().white));
        ShahedModel.render(consumer, matrices.peek(), 0xFF9D9F97);
        propeller(consumer, matrices.peek(), age);
        matrices.pop();
    }

    private void propeller(VertexConsumer consumer, MatrixStack.Entry entry, float age) {
        float spin = age * 26.0F;

        for (int blade = 0; blade < 2; blade++) {
            float angle = spin + blade * (float) Math.PI * 0.5F;
            float x = (float) Math.cos(angle) * 0.17F;
            float y = (float) Math.sin(angle) * 0.17F;
            KillRender.box(consumer, entry, x, y, -0.68F, 0.34F, 0.06F, 0.02F,
                KillRender.withAlpha(0x6C7072, 130));
        }

        KillRender.box(consumer, entry, 0.0F, 0.0F, -0.64F, 0.13F, 0.13F, 0.08F,
            KillRender.withAlpha(0xFF8742, 220));
    }

    private void body(WorldRenderContext context, Vec3d cameraPos, float age) {
        float fall = KillRender.smoothstep(fallStart, fallEnd, age);
        float alpha = (1.0F - KillRender.smoothstep(fadeStart, fadeEnd, age))
            * KillRender.smoothstep(0.0F, 0.18F, age);
        float tiltX = 82.0F * fall * (float) -push.z;
        float tiltZ = 82.0F * fall * (float) push.x;
        victim.body(context, cameraPos, alpha, 0xFFFFFF, 0.0F, 1.0F, tiltX, tiltZ, 0.0F);
    }

    private void debris(WorldRenderContext context, Vec3d cameraPos, float age) {
        if (age < 0.0F || age > 1.8F) {
            return;
        }

        VertexConsumer consumer = context.consumers().getBuffer(KillRender.darkLayer());
        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(impact.x - cameraPos.x, impact.y - cameraPos.y,
            impact.z - cameraPos.z);
        float fade = 1.0F - KillRender.smoothstep(1.0F, 1.7F, age);

        for (Debris piece : debris) {
            float x = piece.x + piece.velocityX * age;
            float y = piece.y + piece.velocityY * age - 4.2F * age * age;
            float z = piece.z + piece.velocityZ * age;

            if (y < -1.8F) {
                continue;
            }

            matrices.push();
            matrices.translate(x, y, z);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(piece.spinX * age));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(piece.spinY * age));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(piece.spinZ * age));
            KillRender.box(consumer, matrices.peek(), 0.0F, 0.0F, 0.0F, piece.size,
                piece.size * piece.flat, piece.size * piece.length,
                KillRender.withAlpha(KillRender.mix(0x3B3A37, 0x8A8880, piece.tone),
                    fade * 255.0F));
            matrices.pop();
        }

        matrices.pop();
    }

    private void explode(MinecraftClient client) {
        if (client.world == null) {
            return;
        }

        client.world.playSoundClient(impact.x, impact.y, impact.z,
            SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 3.2F, 0.46F,
            false);
        client.world.playSoundClient(impact.x, impact.y, impact.z,
            SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.HOSTILE, 2.0F, 0.55F,
            false);
        client.world.playSoundClient(impact.x, impact.y, impact.z,
            SoundEvents.ITEM_TRIDENT_THUNDER.value(), SoundCategory.HOSTILE, 1.3F, 0.42F, false);
    }

    private void trail(MinecraftClient client, Vec3d position) {
        if (client.world == null) {
            return;
        }

        try {
            RemovalsConfig.bypass = true;
            client.world.addParticleClient(ParticleTypes.FLAME,
                position.x, position.y, position.z,
                -push.x * 0.09, -push.y * 0.09 + 0.02, -push.z * 0.09);
            client.world.addParticleClient(ParticleTypes.SMOKE,
                position.x - push.x * 0.75, position.y - push.y * 0.75,
                position.z - push.z * 0.75,
                randomRange(0.03F), randomRange(0.08F), randomRange(0.03F));
            client.world.addParticleClient(new DustParticleEffect(0x6B6B68, 0.6F),
                position.x, position.y - 0.1, position.z, 0.0, 0.0, 0.0);
        } finally {
            RemovalsConfig.bypass = false;
        }
    }

    private static double randomRange(float span) {
        return (Math.random() * 2.0 - 1.0) * span;
    }

    private static final class Debris {
        final float x;
        final float y;
        final float z;
        final float velocityX;
        final float velocityY;
        final float velocityZ;
        final float size;
        final float flat;
        final float length;
        final float tone;
        final float spinX;
        final float spinY;
        final float spinZ;

        Debris(Random random) {
            x = random.nextFloat() * 1.0F - 0.5F;
            y = random.nextFloat() * 1.1F - 0.4F;
            z = random.nextFloat() * 1.0F - 0.5F;
            velocityX = random.nextFloat() * 9.0F - 4.5F;
            velocityY = 1.5F + random.nextFloat() * 4.5F;
            velocityZ = random.nextFloat() * 9.0F - 4.5F;
            size = 0.05F + random.nextFloat() * 0.14F;
            flat = 0.2F + random.nextFloat() * 0.7F;
            length = 0.7F + random.nextFloat() * 1.7F;
            tone = random.nextFloat();
            spinX = random.nextFloat() * 720.0F - 360.0F;
            spinY = random.nextFloat() * 720.0F - 360.0F;
            spinZ = random.nextFloat() * 720.0F - 360.0F;
        }
    }

    private static final class DroneEngineSound extends PositionedSoundInstance
        implements TickableSoundInstance {
        private final MinecraftClient client;
        private final ShahedVisual visual;
        private boolean done;

        DroneEngineSound(MinecraftClient client, ShahedVisual visual) {
            super(SoundEvents.ENTITY_BEE_LOOP_AGGRESSIVE.id(), SoundCategory.HOSTILE,
                0.85F, 0.52F, Random.create(), true, 0, SoundInstance.AttenuationType.LINEAR,
                visual.spawn.x, visual.spawn.y, visual.spawn.z, false);
            this.client = client;
            this.visual = visual;
        }

        @Override
        public void tick() {
            if (client.player == null || visual.impacted) {
                done = true;
                return;
            }

            float age = (System.nanoTime() - visual.startNanos) / 1.0E9F;

            if (age >= flightTime) {
                done = true;
                return;
            }

            Vec3d position = visual.flightPosition(age);
            x = position.x;
            y = position.y;
            z = position.z;
            pitch = 0.52F + 0.16F * KillRender.clamp(age / flightTime);
        }

        @Override
        public boolean isDone() {
            return done;
        }
    }
}
