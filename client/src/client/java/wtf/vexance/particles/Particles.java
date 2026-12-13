package wtf.vexance.particles;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import wtf.vexance.config.ParticleConfig;
import wtf.vexance.render.Ui;
import wtf.vexance.render.WorldProjection;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfGlyph;

public final class Particles {
    private static final String[] typeNames = {"Снежинка", "Лист", "Сакура", "Светлячки", "Искры"};
    private static final int[] glyphs = {0xE5BC, 0xE3A8, 0xE2C6, 0xE5C4, 0xE2BF};
    private static final float[] baseSize = {0.17F, 0.24F, 0.16F, 0.12F, 0.11F};
    private static final float[] lifeScale = {1.0F, 1.15F, 1.15F, 1.5F, 0.55F};

    private static final List<Flake> flakes = new ArrayList<>();
    private static final List<Flake> ordered = new ArrayList<>();
    private static final Random random = new Random();
    private static final Vector3f forward = new Vector3f();

    private static MsdfFont iconFont;
    private static float time;
    private static long lastFrameNanos;

    private Particles() {
    }

    public static void tick(MinecraftClient client) {
        if (!ParticleConfig.enabled || client.player == null || client.world == null
            || ParticleConfig.types.isEmpty()) {
            flakes.clear();
            ordered.clear();
            lastFrameNanos = 0L;
            return;
        }

        int target = Math.max(0, Math.round(ParticleConfig.count));
        while (flakes.size() > target) {
            flakes.remove(flakes.size() - 1);
        }

        int batch = Math.min(4, target - flakes.size());
        for (int i = 0; i < batch; i++) {
            flakes.add(spawn(client.player));
        }
    }

    public static void render(WorldRenderContext context) {
        if (!ParticleConfig.enabled || flakes.isEmpty()) {
            lastFrameNanos = 0L;
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        if (iconFont == null) {
            iconFont = Msdf.font("icons");
        }
        if (iconFont == null || !iconFont.isLoaded()) {
            return;
        }

        long now = System.nanoTime();
        float delta = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;

        if (!client.isPaused()) {
            time += delta;
            simulate(delta, client.player);
        }

        if (flakes.isEmpty()) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        Quaternionf cameraWorld = new Quaternionf(camera.getRotation());
        Quaternionf cameraRotation = new Quaternionf(cameraWorld).conjugate();
        forward.set(0.0F, 0.0F, -1.0F).rotate(cameraWorld);
        Matrix4f view = new Matrix4f()
            .rotation(cameraRotation)
            .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        Matrix4f viewProjection = new Matrix4f(WorldProjection.get()).mul(view);

        double cx = cameraPos.x;
        double cy = cameraPos.y;
        double cz = cameraPos.z;

        ordered.clear();
        ordered.addAll(flakes);
        ordered.sort((a, b) -> Double.compare(distanceSq(b, cx, cy, cz), distanceSq(a, cx, cy, cz)));

        for (Flake flake : ordered) {
            float alpha = alpha(flake, cx, cy, cz);
            if (alpha <= 0.02F || behind(flake, cx, cy, cz)) {
                continue;
            }

            MsdfGlyph glyph = iconFont.getGlyph(glyphs[flake.index]);
            if (glyph == null) {
                continue;
            }

            float ratio = flake.size / iconFont.getEmSize();
            float drawX = -(glyph.bearingX + glyph.width * 0.5F) * ratio;
            float drawY = -(iconFont.getAscender() - glyph.bearingY + glyph.height * 0.5F) * ratio;

            Matrix4f matrix = new Matrix4f(viewProjection);
            matrix.translate((float) flake.x, (float) flake.y, (float) flake.z);
            matrix.rotate(cameraWorld);
            matrix.rotateX((float) Math.sin(flake.age * 1.1F + flake.seed) * 0.45F);
            matrix.rotateY((float) Math.cos(flake.age * 0.9F + flake.seed * 1.7F) * 0.35F);
            if (flake.angle != 0.0F) {
                matrix.rotateZ(flake.angle);
            }
            matrix.scale(1.0F, -1.0F, 1.0F);

            int color = Ui.withAlpha(flakeColor(flake), Math.round(255.0F * alpha));
            Msdf.text(matrix, iconFont, String.valueOf((char) glyphs[flake.index]), drawX, drawY,
                flake.size, color, true);
        }
    }

    private static Flake spawn(ClientPlayerEntity player) {
        String type = ParticleConfig.types.get(random.nextInt(ParticleConfig.types.size()));
        int index = indexOf(type);
        double angle = random.nextDouble() * Math.PI * 2.0;
        double radius = 4.0 + random.nextDouble() * 8.0;
        double x = player.getX() + Math.cos(angle) * radius;
        double z = player.getZ() + Math.sin(angle) * radius;
        double y = switch (index) {
            case 3 -> player.getY() - 1.0 + random.nextDouble() * 5.0;
            case 4 -> player.getY() - 5.0 + random.nextDouble() * 4.0;
            default -> player.getY() + 6.0 + random.nextDouble() * 4.0;
        };

        Flake flake = new Flake(index);
        flake.x = x;
        flake.y = y;
        flake.z = z;
        flake.seed = random.nextFloat() * 6.2831855F;
        flake.tint = random.nextFloat();
        flake.dir = random.nextBoolean() ? 1.0F : -1.0F;
        flake.life = ParticleConfig.lifetime * lifeScale[index] * (0.75F + random.nextFloat() * 0.5F);
        flake.size = baseSize[index] * ParticleConfig.size * (0.8F + random.nextFloat() * 0.4F);
        flake.angle = random.nextFloat() * 6.2831855F;
        return flake;
    }

    private static void simulate(float delta, ClientPlayerEntity player) {
        float gust = ParticleConfig.wind * (0.6F + 0.4F * (float) Math.sin(time * 0.35F));

        for (int i = flakes.size() - 1; i >= 0; i--) {
            Flake flake = flakes.get(i);
            behave(flake, gust, delta);

            double dx = flake.x - player.getX();
            double dz = flake.z - player.getZ();
            if (flake.age >= flake.life || flake.y < player.getY() - 14.0
                || dx * dx + dz * dz > 1024.0) {
                flakes.remove(i);
            }
        }
    }

    private static void behave(Flake flake, float gust, float delta) {
        float speed = ParticleConfig.speed;

        switch (flake.index) {
            case 0 -> {
                flake.vy = -(0.55F + flake.tint * 0.35F) * speed;
                flake.vx = (float) Math.sin(flake.age * 2.2F + flake.seed) * 0.5F + gust * 0.5F;
                flake.vz = (float) Math.cos(flake.age * 1.8F + flake.seed * 1.9F) * 0.42F;
                flake.spin = flake.dir * 0.5F;
            }
            case 1 -> {
                flake.vy = -(0.38F + flake.tint * 0.22F) * speed;
                flake.vx = (float) Math.sin(flake.age * 0.9F + flake.seed) * 0.6F + gust;
                flake.vz = (float) Math.cos(flake.age * 0.7F + flake.seed) * 0.45F;
                flake.spin = flake.dir * 1.5F;
            }
            case 2 -> {
                flake.vy = -(0.3F + flake.tint * 0.18F) * speed;
                flake.vx = (float) Math.sin(flake.age * 2.2F + flake.seed) * 0.45F + gust * 0.8F;
                flake.vz = (float) Math.cos(flake.age * 1.9F + flake.seed) * 0.4F;
                flake.spin = flake.dir * 1.1F;
            }
            case 3 -> {
                flake.vy = (float) Math.sin(flake.age * 1.2F + flake.seed) * 0.3F;
                flake.vx = (float) Math.sin(flake.age * 0.8F + flake.seed * 2.0F) * 0.35F
                    + gust * 0.15F;
                flake.vz = (float) Math.cos(flake.age * 0.7F + flake.seed) * 0.35F;
                flake.spin = 0.0F;
            }
            default -> {
                flake.vy = (0.5F + flake.tint * 0.5F) * speed;
                flake.vx = (float) Math.sin(flake.age * 3.0F + flake.seed) * 0.2F + gust * 0.3F;
                flake.vz = (float) Math.cos(flake.age * 2.6F + flake.seed) * 0.2F;
                flake.spin = flake.dir * 2.0F;
            }
        }

        flake.x += flake.vx * delta;
        flake.y += flake.vy * delta;
        flake.z += flake.vz * delta;
        flake.age += delta;
        flake.angle += flake.spin * delta;
    }

    private static float alpha(Flake flake, double x, double y, double z) {
        float distance = (float) Math.sqrt(distanceSq(flake, x, y, z));
        float fadeIn = clamp(flake.age / 0.4F);
        float fadeOut = clamp((flake.life - flake.age) / 0.7F);
        float near = clamp((distance - 1.0F) / 1.6F);
        float far = clamp((42.0F - distance) / 10.0F);
        float pulse = flake.index == 3
            ? 0.55F + 0.45F * (float) Math.sin(flake.age * 3.2F + flake.seed * 5.0F)
            : 1.0F;
        return clamp(fadeIn * fadeOut * near * far * pulse);
    }

    private static int flakeColor(Flake flake) {
        return switch (flake.index) {
            case 0 -> flake.tint > 0.5F ? 0xFFF2F8FF : 0xFFD8ECFF;
            case 1 -> flake.tint > 0.5F ? 0xFFE39A3B : 0xFFC46A2A;
            case 2 -> flake.tint > 0.5F ? 0xFFFFC2DE : 0xFFFFE4EE;
            case 3 -> 0xFFE4FF8F;
            default -> flake.tint > 0.5F ? 0xFFFFA34F : 0xFFFFD08A;
        };
    }

    private static int indexOf(String type) {
        for (int i = 0; i < typeNames.length; i++) {
            if (typeNames[i].equals(type)) {
                return i;
            }
        }
        return 0;
    }

    private static boolean behind(Flake flake, double camX, double camY, double camZ) {
        float dx = (float) (flake.x - camX);
        float dy = (float) (flake.y - camY);
        float dz = (float) (flake.z - camZ);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < 0.001F) {
            return false;
        }

        return forward.dot(dx / length, dy / length, dz / length) < 0.05F;
    }

    private static double distanceSq(Flake flake, double x, double y, double z) {
        double dx = flake.x - x;
        double dy = flake.y - y;
        double dz = flake.z - z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static final class Flake {
        private final int index;
        private double x;
        private double y;
        private double z;
        private float vx;
        private float vy;
        private float vz;
        private float age;
        private float life;
        private float size;
        private float angle;
        private float spin;
        private float seed;
        private float tint;
        private float dir;

        private Flake(int index) {
            this.index = index;
        }
    }
}
