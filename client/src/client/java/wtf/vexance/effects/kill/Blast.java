package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Quaternionf;

public final class Blast {
    private static final int sparkCount = 54;
    private static final int emberCount = 22;
    private static final float life = 2.7F;
    private static final float heatLife = 0.92F;
    private static final float sparkLife = 1.05F;
    private static final float emberLife = 1.35F;
    private static final float smokeLife = 2.6F;
    private static final int smokeTint = 0x1B1A19;

    private final Vec3d impact;
    private final Vec3d ground;
    private final float height;
    private final Spark[] sparks = new Spark[sparkCount];
    private final Spark[] embers = new Spark[emberCount];

    public Blast(Vec3d impact, float height, Random random) {
        this.impact = impact;
        this.height = height;
        this.ground = impact.add(0.0, -height * 0.48, 0.0);

        for (int index = 0; index < sparks.length; index++) {
            sparks[index] = new Spark(random, 4.5F, 14.0F, 1.4F, 6.5F, 5.2F);
        }

        for (int index = 0; index < embers.length; index++) {
            embers[index] = new Spark(random, 1.2F, 4.5F, 0.9F, 4.0F, 2.6F);
        }
    }

    public void render(WorldRenderContext context, Vec3d cameraPos, Quaternionf cameraRotation,
        float age) {
        if (age < 0.0F || age > life) {
            return;
        }

        float body = KillRender.smoothstep(0.0F, 0.055F, age);
        float fade = 1.0F - KillRender.smoothstep(smokeLife - 0.65F, smokeLife, age);
        float opacity = body * fade;
        float expansion = KillRender.easeOut(KillRender.clamp(age / 0.72F), 2.2F);
        float radius = 1.05F + expansion * 3.35F + age * 0.42F;
        float rise = age * 0.85F + age * age * 0.32F;
        Vec3d center = impact.add(0.0, 0.32 + rise, 0.0);
        float turbulence = 0.52F + KillRender.clamp(age / smokeLife) * 0.55F;
        float wave = KillRender.easeOut(KillRender.clamp(age / 0.85F), 3.0F);

        BlastVolume.render(MinecraftClient.getInstance(), center, radius + 0.55F,
            (float) ground.y, age, smokeLife, opacity, turbulence, heatLife,
            2.35F, 1.15F, smokeTint,
            0.9F + wave * 10.5F, 0.55F + wave * 0.5F,
            (1.0F - KillRender.smoothstep(0.18F, 0.95F, age)) * 0.95F * body);

        renderSparks(context, cameraPos, age);
        renderEmbers(context, cameraPos, cameraRotation, age);
    }

    private void renderSparks(WorldRenderContext context, Vec3d cameraPos, float age) {
        float progress = KillRender.clamp(age / sparkLife);
        float fade = 1.0F - KillRender.smoothstep(0.4F, 1.0F, progress);

        if (fade <= 0.01F) {
            return;
        }

        for (Spark spark : sparks) {
            Vec3d head = spark.position(age).add(impact);
            Vec3d tail = spark.position(Math.max(0.0F, age - 0.055F)).add(impact);
            int color = KillRender.withAlpha(
                KillRender.mix(0xFFF3D2, 0xFF7A1E, KillRender.clamp(progress * 1.3F)),
                fade * 235.0F);
            KillRender.line(context, cameraPos, tail, head, color);
        }
    }

    private void renderEmbers(WorldRenderContext context, Vec3d cameraPos,
        Quaternionf cameraRotation, float age) {
        float progress = KillRender.clamp(age / emberLife);
        float fade = 1.0F - KillRender.smoothstep(0.35F, 1.0F, progress);

        if (fade <= 0.01F) {
            return;
        }

        for (Spark ember : embers) {
            Vec3d position = ember.position(age).add(impact);
            float flicker = 0.55F + 0.45F * (float) Math.sin(age * 42.0F + ember.phase);
            int color = KillRender.withAlpha(KillRender.mix(0xFFB347, 0xE23B0C, progress),
                fade * flicker * 210.0F);
            KillRender.billboard(context, cameraRotation, cameraPos, position,
                0.085F, 0.085F, 0.0F, color, KillRender.glowLayer());
        }
    }

    private static final class Spark {
        final Vec3d velocity;
        final float weight;
        final float phase;

        Spark(Random random, float minSpeed, float maxSpeed, float minLift, float maxLift,
            float minWeight) {
            float theta = random.nextFloat() * (float) Math.PI * 2.0F;
            float speed = minSpeed + random.nextFloat() * (maxSpeed - minSpeed);
            float lift = minLift + random.nextFloat() * (maxLift - minLift);
            velocity = new Vec3d(Math.cos(theta) * speed, lift, Math.sin(theta) * speed);
            weight = minWeight + random.nextFloat() * 3.5F;
            phase = random.nextFloat() * 6.2831855F;
        }

        Vec3d position(float age) {
            return new Vec3d(velocity.x * age, velocity.y * age - weight * age * age,
                velocity.z * age);
        }
    }
}
