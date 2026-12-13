package wtf.vexance.effects.kill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Quaternionf;
import wtf.vexance.config.RemovalsConfig;

public final class CrystalVisual implements KillVisual {
    private static final float freezeEnd = 0.9F;
    private static final float crackStart = 0.85F;
    private static final float shatterStart = 2.15F;
    private static final float fadeEnd = 3.6F;
    private static final long duration = 4_100_000_000L;
    private static final int crackCount = 14;
    private static final int crackPoints = 7;
    private static final Vec3d lightDirection = new Vec3d(0.34, 0.86, 0.28).normalize();

    private final Victim victim;
    private final Vec3d center;
    private final long startNanos;
    private final List<Facet> facets = new ArrayList<>();
    private final List<Crack> cracks = new ArrayList<>();
    private final float radiusX;
    private final float radiusY;
    private final float radiusZ;
    private int crackStage;
    private boolean burst;
    private boolean frozen;

    public CrystalVisual(Victim victim, long startNanos, Random random) {
        this.victim = victim;
        this.startNanos = startNanos;
        this.center = victim.position.add(0.0, victim.height * 0.5, 0.0);
        this.radiusX = Math.max(0.48F, victim.width * 0.92F);
        this.radiusY = Math.max(0.72F, victim.height * 0.52F);
        this.radiusZ = this.radiusX;
        buildShell(random);
        buildCracks(random);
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
        if (!frozen) {
            frozen = true;
            client.world.playSoundClient(center.x, center.y, center.z,
                SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.HOSTILE, 1.5F, 0.55F, false);
            client.world.playSoundClient(center.x, center.y, center.z,
                SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, SoundCategory.HOSTILE, 1.4F, 0.8F,
                false);
        }

        if (age >= crackStart) {
            float progress = KillRender.clamp((age - crackStart) / (shatterStart - crackStart));
            int stage = (int) Math.floor(progress * crackCount);

            if (stage > crackStage) {
                crackStage = stage;
                client.world.playSoundClient(center.x + spread(0.6F), center.y + spread(0.8F),
                    center.z + spread(0.6F), SoundEvents.BLOCK_GLASS_HIT,
                    SoundCategory.HOSTILE, 0.75F, 1.1F + (float) Math.random() * 0.7F, false);
            }
        }

        if (!burst && age >= shatterStart) {
            burst = true;
            shatter(client);
        }
    }

    @Override
    public void dispose(MinecraftClient client) {
    }

    @Override
    public void render(WorldRenderContext context, MinecraftClient client, Vec3d cameraPos,
        Quaternionf cameraRotation, float age) {
        float shatter = KillRender.smoothstep(shatterStart, shatterStart + 0.12F, age);
        float fade = 1.0F - KillRender.smoothstep(fadeEnd - 0.8F, fadeEnd, age);
        float bodyAlpha = KillRender.smoothstep(0.0F, 0.12F, age) * (1.0F - shatter);
        int frozenTint = KillRender.mix(0xFFFFFF, 0xA8D8F5, KillRender.clamp(age * 1.6F));
        victim.body(context, cameraPos, bodyAlpha, frozenTint, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F);

        float mist = KillRender.smoothstep(0.15F, 0.85F, age) * fade;
        BlastVolume.render(client, center, radiusX * 2.4F, (float) victim.position.y, age,
            fadeEnd, mist * 0.85F, 0.65F, 0.05F, 0.0F, 0.35F, 0xC4E4FA,
            radiusX * 1.2F + KillRender.smoothstep(shatterStart, fadeEnd, age) * 6.0F,
            0.7F, (1.0F - KillRender.smoothstep(0.0F, 1.4F, age)) * 0.6F);

        if (age < shatterStart) {
            shell(context, cameraPos, age);
            cracks(context, cameraPos, age);
        } else {
            shards(context, cameraPos, age - shatterStart, fade);
            cracks(context, cameraPos, shatterStart);
        }
    }

    private void shell(WorldRenderContext context, Vec3d cameraPos, float age) {
        VertexConsumer consumer = context.consumers().getBuffer(KillRender.darkLayer());
        MatrixStack matrices = context.matrices();
        matrices.push();
        matrices.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
        MatrixStack.Entry entry = matrices.peek();

        for (Facet facet : facets) {
            float grow = KillRender.smoothstep(facet.appearAt, facet.appearAt + 0.2F, age);

            if (grow <= 0.01F) {
                continue;
            }

            float scale = 0.62F + 0.38F * grow;
            Vec3d world0 = facet.a.multiply(scale).add(center);
            Vec3d world1 = facet.b.multiply(scale).add(center);
            Vec3d world2 = facet.c.multiply(scale).add(center);
            Vec3d centroid = world0.add(world1).add(world2).multiply(1.0 / 3.0);
            Vec3d view = cameraPos.subtract(centroid).normalize();
            int color = facetColor(facet, view, grow);
            triangle(consumer, entry, facet.a.multiply(scale), facet.b.multiply(scale),
                facet.c.multiply(scale), Vec3d.ZERO, facet.normal, color);
        }

        matrices.pop();
    }

    private int facetColor(Facet facet, Vec3d view, float grow) {
        float diffuse = (float) Math.max(0.0, facet.normal.dotProduct(lightDirection));
        float rim = (float) Math.pow(1.0 - Math.abs(facet.normal.dotProduct(view)), 2.4);
        float depth = KillRender.clamp((float) ((facet.center.y / radiusY + 1.0) * 0.5));
        float light = 0.34F + 0.52F * diffuse + 0.34F * rim;
        int base = KillRender.mix(0x2E6C9C, 0xE9FAFF, KillRender.clamp(light));
        base = KillRender.mix(0x8FC4E4, base, 0.55F + depth * 0.45F);
        return KillRender.withAlpha(base, (188.0F + diffuse * 46.0F) * grow);
    }

    private void shards(WorldRenderContext context, Vec3d cameraPos, float time, float fade) {
        if (fade <= 0.01F) {
            return;
        }

        VertexConsumer consumer = context.consumers().getBuffer(KillRender.darkLayer());
        MatrixStack matrices = context.matrices();
        MatrixStack.Entry entry = matrices.peek();

        for (Facet facet : facets) {
            Vec3d velocity = facet.center.normalize().multiply(2.4F + facet.spin * 1.6F);
            float x = (float) (center.x + facet.center.x + velocity.x * time);
            float y = (float) (center.y + facet.center.y + velocity.y * time
                + 1.6F * time - 4.6F * time * time);
            float z = (float) (center.z + facet.center.z + velocity.z * time);
            matrices.push();
            matrices.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(time * facet.turnX));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * facet.turnY));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * facet.turnZ));
            int color = KillRender.withAlpha(KillRender.mix(0x9FD0EE, 0xEAFBFF, 0.55F),
                215.0F * fade);
            triangle(consumer, matrices.peek(), facet.a.subtract(facet.center),
                facet.b.subtract(facet.center), facet.c.subtract(facet.center), Vec3d.ZERO,
                facet.normal, color);
            matrices.pop();
        }
    }

    private void triangle(VertexConsumer consumer, MatrixStack.Entry entry, Vec3d a, Vec3d b,
        Vec3d c, Vec3d offset, Vec3d normal, int color) {
        float nx = (float) normal.x;
        float ny = (float) normal.y;
        float nz = (float) normal.z;
        float ax = (float) (a.x + offset.x);
        float ay = (float) (a.y + offset.y);
        float az = (float) (a.z + offset.z);
        float bx = (float) (b.x + offset.x);
        float by = (float) (b.y + offset.y);
        float bz = (float) (b.z + offset.z);
        float cx = (float) (c.x + offset.x);
        float cy = (float) (c.y + offset.y);
        float cz = (float) (c.z + offset.z);
        KillRender.vertex(consumer, entry, ax, ay, az, 0.5F, 0.5F, nx, ny, nz, color);
        KillRender.vertex(consumer, entry, bx, by, bz, 0.5F, 0.5F, nx, ny, nz, color);
        KillRender.vertex(consumer, entry, cx, cy, cz, 0.5F, 0.5F, nx, ny, nz, color);
        KillRender.vertex(consumer, entry, cx, cy, cz, 0.5F, 0.5F, -nx, -ny, -nz, color);
        KillRender.vertex(consumer, entry, bx, by, bz, 0.5F, 0.5F, -nx, -ny, -nz, color);
        KillRender.vertex(consumer, entry, ax, ay, az, 0.5F, 0.5F, -nx, -ny, -nz, color);
    }

    private void cracks(WorldRenderContext context, Vec3d cameraPos, float age) {
        float progress = KillRender.clamp((age - crackStart) / (shatterStart - crackStart));

        if (progress <= 0.0F) {
            return;
        }

        for (int index = 0; index < cracks.size(); index++) {
            if (index > progress * cracks.size()) {
                break;
            }

            Crack crack = cracks.get(index);
            int shown = Math.max(2, (int) Math.ceil(crack.points.size()
                * KillRender.clamp(progress * cracks.size() - index)));
            int color = KillRender.withAlpha(0xF4FEFF, 225.0F);

            for (int point = 1; point < shown; point++) {
                Vec3d from = center.add(crack.points.get(point - 1));
                Vec3d to = center.add(crack.points.get(point));
                KillRender.line(context, cameraPos, from, to, color);
            }
        }
    }

    private void shatter(MinecraftClient client) {
        if (client.world == null) {
            return;
        }

        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 2.5F, 1.05F, false);
        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.HOSTILE, 2.0F, 0.7F, false);
        client.world.playSoundClient(center.x, center.y, center.z,
            SoundEvents.BLOCK_POWDER_SNOW_BREAK, SoundCategory.HOSTILE, 2.2F, 0.85F, false);

        try {
            RemovalsConfig.bypass = true;
            BlockStateParticleEffect ice = new BlockStateParticleEffect(ParticleTypes.BLOCK,
                Blocks.BLUE_ICE.getDefaultState());
            BlockStateParticleEffect packedIce = new BlockStateParticleEffect(ParticleTypes.BLOCK,
                Blocks.PACKED_ICE.getDefaultState());

            for (int index = 0; index < 46; index++) {
                double x = center.x + spread(0.75);
                double y = center.y + spread(1.0);
                double z = center.z + spread(0.75);
                client.world.addParticleClient(index % 2 == 0 ? ice : packedIce, x, y, z,
                    spread(1.5), 0.6 + Math.random() * 2.2, spread(1.5));
                client.world.addParticleClient(ParticleTypes.SNOWFLAKE, x, y, z,
                    spread(0.5), 0.1 + Math.random() * 0.4, spread(0.5));
                client.world.addParticleClient(new DustParticleEffect(0xCBE9FF, 1.0F), x, y, z,
                    spread(0.7), 0.12 + Math.random() * 0.5, spread(0.7));
            }
        } finally {
            RemovalsConfig.bypass = false;
        }
    }

    private void buildShell(Random random) {
        List<Vec3d> points = icosphere(2);

        for (int index = 0; index < points.size(); index += 3) {
            Vec3d a = deform(points.get(index));
            Vec3d b = deform(points.get(index + 1));
            Vec3d c = deform(points.get(index + 2));
            Vec3d centerFace = a.add(b).add(c).multiply(1.0 / 3.0);
            Vec3d normal = b.subtract(a).crossProduct(c.subtract(a)).normalize();
            float appearAt = 0.08F + 0.66F
                * KillRender.clamp((float) ((centerFace.y / radiusY + 1.0F) * 0.5F));
            facets.add(new Facet(a, b, c, centerFace, normal, appearAt,
                random.nextFloat() * 320.0F - 160.0F, random.nextFloat() * 320.0F - 160.0F,
                random.nextFloat() * 320.0F - 160.0F, random.nextFloat()));
        }
    }

    private Vec3d deform(Vec3d direction) {
        float hash = (float) (Math.abs(Math.sin(direction.x * 12.9898 + direction.y * 78.233
            + direction.z * 37.719) * 43758.5453) % 1.0);
        float spike = (float) (Math.abs(Math.sin(direction.x * 39.346 + direction.y * 11.135
            + direction.z * 83.155) * 24634.6345) % 1.0);
        float stretch = 0.88F + hash * 0.22F;

        if (spike > 0.9F) {
            stretch += 0.38F;
        }

        return new Vec3d(direction.x * radiusX * stretch, direction.y * radiusY * stretch,
            direction.z * radiusZ * stretch);
    }

    private void buildCracks(Random random) {
        for (int index = 0; index < crackCount; index++) {
            Vec3d direction = randomDirection(random);
            Vec3d point = surface(direction);
            List<Vec3d> path = new ArrayList<>();
            path.add(point);

            for (int step = 0; step < crackPoints - 1; step++) {
                direction = direction.add(new Vec3d(random.nextFloat() - 0.5F,
                    random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).multiply(0.9F))
                    .normalize();
                point = surface(direction);
                path.add(point);
            }

            cracks.add(new Crack(path));
        }
    }

    private Vec3d surface(Vec3d direction) {
        return new Vec3d(direction.x * radiusX * 1.02F, direction.y * radiusY * 1.02F,
            direction.z * radiusZ * 1.02F);
    }

    private static Vec3d randomDirection(Random random) {
        float cos = random.nextFloat() * 2.0F - 1.0F;
        float theta = random.nextFloat() * (float) Math.PI * 2.0F;
        float sin = (float) Math.sqrt(Math.max(0.0F, 1.0F - cos * cos));
        return new Vec3d(Math.cos(theta) * sin, cos, Math.sin(theta) * sin);
    }

    private static double spread(double span) {
        return (Math.random() * 2.0 - 1.0) * span;
    }

    private static List<Vec3d> icosphere(int level) {
        float golden = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
        List<Vec3d> vertices = new ArrayList<>(List.of(
            new Vec3d(-1, golden, 0), new Vec3d(1, golden, 0), new Vec3d(-1, -golden, 0),
            new Vec3d(1, -golden, 0), new Vec3d(0, -1, golden), new Vec3d(0, 1, golden),
            new Vec3d(0, -1, -golden), new Vec3d(0, 1, -golden), new Vec3d(golden, 0, -1),
            new Vec3d(golden, 0, 1), new Vec3d(-golden, 0, -1), new Vec3d(-golden, 0, 1)));
        int[][] faces = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2},
            {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7},
            {9, 8, 1}};
        List<int[]> triangles = new ArrayList<>();

        for (int[] face : faces) {
            triangles.add(face);
        }

        for (int pass = 0; pass < level; pass++) {
            Map<String, Integer> cache = new HashMap<>();
            List<int[]> next = new ArrayList<>();

            for (int[] face : triangles) {
                int a = middle(vertices, cache, face[0], face[1]);
                int b = middle(vertices, cache, face[1], face[2]);
                int c = middle(vertices, cache, face[2], face[0]);
                next.add(new int[]{face[0], a, c});
                next.add(new int[]{face[1], b, a});
                next.add(new int[]{face[2], c, b});
                next.add(new int[]{a, b, c});
            }

            triangles = next;
        }

        List<Vec3d> points = new ArrayList<>(triangles.size() * 3);

        for (int[] face : triangles) {
            points.add(vertices.get(face[0]));
            points.add(vertices.get(face[1]));
            points.add(vertices.get(face[2]));
        }

        return points;
    }

    private static int middle(List<Vec3d> vertices, Map<String, Integer> cache, int first,
        int second) {
        String key = Math.min(first, second) + ":" + Math.max(first, second);
        Integer existing = cache.get(key);

        if (existing != null) {
            return existing;
        }

        Vec3d sum = vertices.get(first).add(vertices.get(second)).normalize();
        vertices.add(sum);
        cache.put(key, vertices.size() - 1);
        return vertices.size() - 1;
    }

    private static final class Facet {
        final Vec3d a;
        final Vec3d b;
        final Vec3d c;
        final Vec3d center;
        final Vec3d normal;
        final float appearAt;
        final float turnX;
        final float turnY;
        final float turnZ;
        final float spin;

        Facet(Vec3d a, Vec3d b, Vec3d c, Vec3d center, Vec3d normal, float appearAt,
            float turnX, float turnY, float turnZ, float spin) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.center = center;
            this.normal = normal;
            this.appearAt = appearAt;
            this.turnX = turnX;
            this.turnY = turnY;
            this.turnZ = turnZ;
            this.spin = spin;
        }
    }

    private static final class Crack {
        final List<Vec3d> points;

        Crack(List<Vec3d> points) {
            this.points = points;
        }
    }
}
