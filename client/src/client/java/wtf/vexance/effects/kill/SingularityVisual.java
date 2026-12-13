package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Quaternionf;
import wtf.vexance.config.RemovalsConfig;

public final class SingularityVisual implements KillVisual {
    private static final float pullEnd = 1.6F;
    private static final float implosion = 1.65F;
    private static final float fadeEnd = 2.9F;
    private static final long duration = 3_100_000_000L;
    private static final int moteCount = 46;

    private final Victim victim;
    private final Vec3d center;
    private final long startNanos;
    private final Mote[] motes = new Mote[moteCount];
    private final Vec3d[] streaks = new Vec3d[28];
    private boolean started;
    private boolean exploded;
    private long lastParticleMillis;

    public SingularityVisual(Victim victim, long startNanos, Random random) {
        this.victim = victim;
        this.startNanos = startNanos;
        this.center = victim.position.add(0.0, victim.height * 0.5, 0.0);

        for (int index = 0; index < motes.length; index++) {
            motes[index] = new Mote(random);
        }

        for (int index = 0; index < streaks.length; index++) {
            float theta = random.nextFloat() * (float) Math.PI * 2.0F;
            float cos = random.nextFloat() * 2.0F - 1.0F;
            float sin = (float) Math.sqrt(Math.max(0.0F, 1.0F - cos * cos));
            streaks[index] = new Vec3d(Math.cos(theta) * sin, cos, Math.sin(theta) * sin);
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
    public void update(MinecraftClient client, float age) {
        if (!started) {
            started = true;
            playStart(client);
        }

        if (!exploded && age >= implosion) {
            exploded = true;
            explode(client);
        }

        if (age < pullEnd && System.currentTimeMillis() - lastParticleMillis > 45L) {
            lastParticleMillis = System.currentTimeMillis();
            swirl(client, age);
        }
    }

    @Override
    public void dispose(MinecraftClient client) {
    }

    @Override
    public void render(WorldRenderContext context, MinecraftClient client, Vec3d cameraPos,
        Quaternionf cameraRotation, float age) {
        float bodyAlpha = 1.0F - KillRender.smoothstep(pullEnd - 0.2F, pullEnd, age);
        float scale = 1.0F - KillRender.smoothstep(0.1F, pullEnd, age) * 0.94F;
        float spin = age * (220.0F + age * 180.0F);
        int tint = KillRender.mix(0xFFFFFF, 0x8FE8FF, KillRender.smoothstep(0.0F, pullEnd, age));
        victim.body(context, cameraPos, bodyAlpha, tint, spin, scale, 0.0F, 0.0F, 0.0F);

        if (age < pullEnd) {
            core(context, cameraPos, cameraRotation, age);
            motes(context, cameraPos, cameraRotation, age);
            rings(context, cameraPos, age);
        }

        if (age >= implosion) {
            burst(context, cameraPos, cameraRotation, age - implosion);
        }
    }

    private void core(WorldRenderContext context, Vec3d cameraPos, Quaternionf cameraRotation,
        float age) {
        float progress = KillRender.clamp(age / pullEnd);
        float size = 0.35F + progress * 0.75F;
        float alpha = (0.55F + progress * 0.35F) * 255.0F;
        KillRender.billboard(context, cameraRotation, cameraPos, center, size, size,
            age * 30.0F, KillRender.withAlpha(0x05060A, alpha), KillRender.darkLayer());
        KillRender.billboard(context, cameraRotation, cameraPos, center, size * 2.4F,
            size * 2.4F, -age * 55.0F,
            KillRender.withAlpha(0x35D8FF, 28.0F + progress * 42.0F), KillRender.glowLayer());
    }

    private void motes(WorldRenderContext context, Vec3d cameraPos, Quaternionf cameraRotation,
        float age) {
        float progress = KillRender.clamp(age / pullEnd);
        float fade = KillRender.smoothstep(0.0F, 0.12F, progress) * (1.0F - progress * 0.4F);

        for (Mote mote : motes) {
            float radius = mote.radius * (1.0F - KillRender.easeOut(progress, 2.1F) * 0.86F);
            float angle = mote.angle + age * mote.speed;
            float x = (float) Math.cos(angle) * radius;
            float z = (float) Math.sin(angle) * radius;
            float cos = (float) Math.cos(mote.tilt);
            float sin = (float) Math.sin(mote.tilt);
            float y = -z * sin;
            float zz = z * cos;
            Vec3d position = center.add(x, y * 0.55F, zz);
            int color = KillRender.withAlpha(KillRender.mix(0xAFF6FF, 0xFFFFFF, progress * 0.7F),
                fade * (150.0F + mote.brightness * 105.0F));
            KillRender.billboard(context, cameraRotation, cameraPos, position, mote.size,
                mote.size, age * 90.0F + mote.angle, color, KillRender.glowLayer());
        }
    }

    private void rings(WorldRenderContext context, Vec3d cameraPos, float age) {
        float progress = KillRender.clamp(age / pullEnd);
        float fade = KillRender.smoothstep(0.0F, 0.16F, progress) * (1.0F - progress * 0.3F);

        for (int ring = 0; ring < 2; ring++) {
            float radius = (1.65F - ring * 0.45F) * (1.0F - KillRender.easeOut(progress, 2.0F)
                * 0.85F);
            float tilt = ring == 0 ? 0.35F : -0.65F;
            int color = KillRender.withAlpha(ring == 0 ? 0x7FE8FF : 0x3FB8FF, fade * 190.0F);
            Vec3d previous = null;

            for (int segment = 0; segment <= 48; segment++) {
                float angle = segment / 48.0F * (float) Math.PI * 2.0F
                    + age * (ring == 0 ? 1.2F : -1.8F);
                float x = (float) Math.cos(angle) * radius;
                float z = (float) Math.sin(angle) * radius;
                float cos = (float) Math.cos(tilt);
                float sin = (float) Math.sin(tilt);
                Vec3d point = center.add(x, -z * sin * 0.55F, z * cos);

                if (previous != null) {
                    KillRender.line(context, cameraPos, previous, point, color);
                }

                previous = point;
            }
        }
    }

    private void burst(WorldRenderContext context, Vec3d cameraPos, Quaternionf cameraRotation,
        float age) {
        float flash = 1.0F - KillRender.smoothstep(0.0F, 0.24F, age);

        if (flash > 0.01F) {
            float radius = 3.0F + KillRender.easeOut(age / 0.24F, 2.4F) * 7.0F;
            KillRender.billboard(context, cameraRotation, cameraPos, center, radius, radius,
                age * 70.0F, KillRender.withAlpha(0xEAFEFF, flash * 255.0F),
                KillRender.glowLayer());
            KillRender.billboard(context, cameraRotation, cameraPos, center, radius * 0.5F,
                radius * 0.5F, -age * 90.0F, KillRender.withAlpha(0xFFFFFF, flash * 255.0F),
                KillRender.glowLayer());
        }

        float fade = 1.0F - KillRender.smoothstep(0.05F, fadeEnd - implosion, age);

        if (fade <= 0.01F) {
            return;
        }

        for (Vec3d direction : streaks) {
            float length = 1.5F + KillRender.easeOut(age / 0.7F, 2.0F) * 8.0F;
            Vec3d from = center.add(direction.multiply(0.4F));
            Vec3d to = center.add(direction.multiply(length));
            KillRender.line(context, cameraPos, from, to,
                KillRender.withAlpha(0xBFF6FF, fade * 220.0F));
        }

        Vec3d ground = center.add(0.0, -victim.height * 0.5, 0.0);
        float wave = KillRender.easeOut(age / 0.8F, 3.0F);
        KillRender.flatRing(context, cameraPos, ground.add(0.0, 0.05, 0.0),
            1.5F + wave * 10.0F, 0.8F, 0x9FEEFF, fade * 0.6F, 0.0F, 48);
    }

    private void playStart(MinecraftClient client) {
        if (client.world == null) {
            return;
        }

        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.HOSTILE, 1.6F, 0.42F, false);
    }

    private void explode(MinecraftClient client) {
        if (client.world == null) {
            return;
        }

        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.4F, 1.35F,
            false);
        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 2.0F, 0.55F, false);
    }

    private void swirl(MinecraftClient client, float age) {
        if (client.world == null) {
            return;
        }

        try {
            RemovalsConfig.bypass = true;
            float progress = KillRender.clamp(age / pullEnd);
            float radius = 2.4F * (1.0F - progress) + 0.4F;
            double angle = Math.random() * Math.PI * 2.0;
            double x = center.x + Math.cos(angle) * radius;
            double y = center.y + Math.sin(angle) * radius * 0.6;
            double z = center.z + Math.sin(angle * 1.7) * radius;
            client.world.addParticleClient(ParticleTypes.END_ROD, x, y, z,
                (center.x - x) * 0.14, (center.y - y) * 0.14, (center.z - z) * 0.14);
            client.world.addParticleClient(new DustParticleEffect(0x6FE4FF, 0.9F), x, y, z,
                (center.x - x) * 0.2, (center.y - y) * 0.2, (center.z - z) * 0.2);
        } finally {
            RemovalsConfig.bypass = false;
        }
    }

    private static final class Mote {
        final float radius;
        final float angle;
        final float tilt;
        final float speed;
        final float size;
        final float brightness;

        Mote(Random random) {
            radius = 1.0F + random.nextFloat() * 1.8F;
            angle = random.nextFloat() * (float) Math.PI * 2.0F;
            tilt = (random.nextFloat() * 2.0F - 1.0F) * 1.1F;
            speed = (0.7F + random.nextFloat() * 2.4F) * (random.nextBoolean() ? 1.0F : -1.0F);
            size = 0.06F + random.nextFloat() * 0.13F;
            brightness = random.nextFloat();
        }
    }
}
