package wtf.vexance.render.atmosphere;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import wtf.vexance.config.AtmosphereConfig;

public final class Precipitation {
    private static final String rainLabel = "Дождь";
    private static final String snowLabel = "Снег";

    private static final Identifier rainTexture = Identifier.of("vexance",
        "textures/environment/atmosphere_rain.png");
    private static final Identifier snowTexture = Identifier.of("vexance",
        "textures/environment/atmosphere_snow.png");

    private static final int maxRain = 2000;
    private static final int maxSnow = 1800;
    private static final double spawnRadius = 18.0D;
    private static final float rainSpeedMin = 12.0F;
    private static final float rainSpeedMax = 18.0F;
    private static final float snowSpeedMin = 0.9F;
    private static final float snowSpeedMax = 2.2F;
    private static final float rainLengthBase = 0.32F;
    private static final float rainLengthScale = 0.014F;
    private static final float rainWidth = 0.032F;
    private static final float snowSizeBase = 0.075F;
    private static final float snowSizeScale = 0.075F;
    private static final int rainColor = 0xFFB9D4EE;
    private static final int snowColor = 0xFFFFFFFF;
    private static final float rainNear = 2.6F;
    private static final float snowNear = 1.6F;
    private static final float nearFadeDistance = 3.0F;
    private static final int surfaceCacheLimit = 4096;

    private static final float[] rainX = new float[maxRain];
    private static final float[] rainY = new float[maxRain];
    private static final float[] rainZ = new float[maxRain];
    private static final float[] rainVelocityX = new float[maxRain];
    private static final float[] rainVelocityY = new float[maxRain];
    private static final float[] rainVelocityZ = new float[maxRain];
    private static final float[] rainPhase = new float[maxRain];
    private static final float[] rainSize = new float[maxRain];
    private static final float[] rainFloor = new float[maxRain];
    private static final float[] rainSpeed = new float[maxRain];

    private static final float[] snowX = new float[maxSnow];
    private static final float[] snowY = new float[maxSnow];
    private static final float[] snowZ = new float[maxSnow];
    private static final float[] snowVelocityX = new float[maxSnow];
    private static final float[] snowVelocityY = new float[maxSnow];
    private static final float[] snowVelocityZ = new float[maxSnow];
    private static final float[] snowPhase = new float[maxSnow];
    private static final float[] snowSize = new float[maxSnow];
    private static final float[] snowFloor = new float[maxSnow];

    private static final Map<Long, Integer> surfaceHeights = new HashMap<>();
    private static final Random random = new Random();
    private static final Vector3f cameraRight = new Vector3f();
    private static final Vector3f cameraUp = new Vector3f();
    private static final Vector3f cameraForward = new Vector3f();
    private static final Vector3f streakUp = new Vector3f();
    private static final Vector3f streakRight = new Vector3f();
    private static final Quaternionf cameraRotation = new Quaternionf();

    private static ClientWorld lastWorld;
    private static long lastFrameNanos;
    private static float time;
    private static int rainCount;
    private static int snowCount;

    private Precipitation() {
    }

    public static void tick(MinecraftClient client) {
        if (!AtmosphereConfig.customPrecipitation() || client.world == null
            || client.player == null) {
            reset();
            return;
        }

        if (client.world != lastWorld) {
            lastWorld = client.world;
            surfaceHeights.clear();
            rainCount = 0;
            snowCount = 0;
            lastFrameNanos = 0L;
        }

        long now = System.nanoTime();
        float delta = lastFrameNanos == 0L ? 0.016F
            : Math.min(0.05F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;
        time += delta;
        boolean rain = rainLabel.equals(AtmosphereConfig.precipitation);
        boolean snow = snowLabel.equals(AtmosphereConfig.precipitation);

        if (rain) {
            simulateRain(client, delta);
        } else {
            rainCount = 0;
        }

        if (snow) {
            simulateSnow(client, delta);
        } else {
            snowCount = 0;
        }
    }

    public static void render(WorldRenderContext context, MinecraftClient client, boolean snow) {
        int count = snow ? snowCount : rainCount;

        if (count <= 0) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        cameraRotation.set(camera.getRotation());
        cameraRight.set(1.0F, 0.0F, 0.0F).rotate(cameraRotation);
        cameraUp.set(0.0F, 1.0F, 0.0F).rotate(cameraRotation);
        cameraForward.set(0.0F, 0.0F, -1.0F).rotate(cameraRotation);

        RenderLayer layer = SnowRenderLayer.translucent(snow ? snowTexture : rainTexture);
        VertexConsumer consumer = context.consumers().getBuffer(layer);
        MatrixStack.Entry entry = context.matrices().peek();
        float nearLimit = snow ? snowNear : rainNear;
        float farLimit = (float) spawnRadius * 1.45F;
        float farLimitSquared = farLimit * farLimit;
        float spin = time * 0.45F;

        for (int index = 0; index < count; index++) {
            float x = snow ? snowX[index] : rainX[index];
            float y = snow ? snowY[index] : rainY[index];
            float z = snow ? snowZ[index] : rainZ[index];
            float dx = x - (float) cameraPos.x;
            float dy = y - (float) cameraPos.y;
            float dz = z - (float) cameraPos.z;
            float distanceSquared = dx * dx + dy * dy + dz * dz;

            if (distanceSquared > farLimitSquared) {
                continue;
            }

            float distance = MathHelper.sqrt(distanceSquared);

            if (distance < nearLimit) {
                continue;
            }

            float nearFade = MathHelper.clamp((distance - nearLimit) / nearFadeDistance, 0.0F, 1.0F);
            float farFade = MathHelper.clamp((farLimit - distance) / (farLimit * 0.35F), 0.0F,
                1.0F);
            float fade = nearFade * farFade;

            if (fade <= 0.01F) {
                continue;
            }

            if (snow) {
                renderSnowflake(consumer, entry, index, spin, dx, dy, dz, fade);
            } else {
                renderRainStreak(consumer, entry, index, distance, dx, dy, dz, fade);
            }
        }
    }

    private static void renderRainStreak(VertexConsumer consumer, MatrixStack.Entry entry,
        int index, float viewLength, float dx, float dy, float dz, float fade) {
        float velocityX = rainVelocityX[index];
        float velocityY = rainVelocityY[index];
        float velocityZ = rainVelocityZ[index];

        if (viewLength < 0.0001F) {
            return;
        }

        float viewX = dx / viewLength;
        float viewY = dy / viewLength;
        float viewZ = dz / viewLength;
        float projection = velocityX * viewX + velocityY * viewY + velocityZ * viewZ;
        streakUp.set(velocityX - viewX * projection, velocityY - viewY * projection,
            velocityZ - viewZ * projection);

        if (streakUp.lengthSquared() < 0.0001F) {
            streakUp.set(cameraUp);
        }

        streakUp.normalize();
        streakRight.set(cameraForward).cross(streakUp).normalize();
        streakUp.set(streakRight).cross(cameraForward).normalize();

        float speed = rainSpeed[index];
        float length = rainLengthBase + speed * rainLengthScale;
        float width = rainWidth * (0.7F + rainSize[index] * 0.7F);
        float alpha = (0.30F + rainSize[index] * 0.24F) * fade;
        int color = withAlpha(rainColor, alpha);
        emitBillboard(consumer, entry, dx, dy, dz, streakRight, streakUp, width, length, color);
    }

    private static void renderSnowflake(VertexConsumer consumer, MatrixStack.Entry entry,
        int index, float spin, float dx, float dy, float dz, float fade) {
        float angle = snowPhase[index] + spin;
        float sin = MathHelper.sin(angle);
        float cos = MathHelper.cos(angle);
        streakUp.set(cameraUp.x * cos + cameraRight.x * sin,
            cameraUp.y * cos + cameraRight.y * sin, cameraUp.z * cos + cameraRight.z * sin);
        streakRight.set(cameraRight.x * cos - cameraUp.x * sin,
            cameraRight.y * cos - cameraUp.y * sin, cameraRight.z * cos - cameraUp.z * sin);
        float size = snowSizeBase + snowSize[index] * snowSizeScale;
        float alpha = MathHelper.clamp((0.62F + snowSize[index] * 0.36F) * fade, 0.0F, 1.0F);
        int color = withAlpha(snowColor, alpha);
        emitBillboard(consumer, entry, dx, dy, dz, streakRight, streakUp, size, size, color);
    }

    private static void emitBillboard(VertexConsumer consumer, MatrixStack.Entry entry,
        float centerX, float centerY, float centerZ, Vector3f right, Vector3f up, float width,
        float height, int color) {
        float halfWidth = width * 0.5F;
        float halfHeight = height * 0.5F;
        float bottomLeftX = centerX - right.x * halfWidth - up.x * halfHeight;
        float bottomLeftY = centerY - right.y * halfWidth - up.y * halfHeight;
        float bottomLeftZ = centerZ - right.z * halfWidth - up.z * halfHeight;
        float bottomRightX = centerX + right.x * halfWidth - up.x * halfHeight;
        float bottomRightY = centerY + right.y * halfWidth - up.y * halfHeight;
        float bottomRightZ = centerZ + right.z * halfWidth - up.z * halfHeight;
        float topRightX = centerX + right.x * halfWidth + up.x * halfHeight;
        float topRightY = centerY + right.y * halfWidth + up.y * halfHeight;
        float topRightZ = centerZ + right.z * halfWidth + up.z * halfHeight;
        float topLeftX = centerX - right.x * halfWidth + up.x * halfHeight;
        float topLeftY = centerY - right.y * halfWidth + up.y * halfHeight;
        float topLeftZ = centerZ - right.z * halfWidth + up.z * halfHeight;

        vertex(consumer, entry, bottomLeftX, bottomLeftY, bottomLeftZ, 0.0F, 1.0F, color);
        vertex(consumer, entry, bottomRightX, bottomRightY, bottomRightZ, 1.0F, 1.0F, color);
        vertex(consumer, entry, topRightX, topRightY, topRightZ, 1.0F, 0.0F, color);
        vertex(consumer, entry, topLeftX, topLeftY, topLeftZ, 0.0F, 0.0F, color);
    }

    private static void vertex(VertexConsumer consumer, MatrixStack.Entry entry, float x, float y,
        float z, float u, float v, int color) {
        consumer.vertex(entry, x, y, z)
            .texture(u, v)
            .color(color);
    }

    private static void simulateRain(MinecraftClient client, float delta) {
        int target = MathHelper.clamp(Math.round(720.0F * AtmosphereConfig.density), 180,
            maxRain);

        if (rainCount > target) {
            rainCount = target;
        }

        while (rainCount < target) {
            spawnRain(client, rainCount);
            rainCount++;
        }

        ClientPlayerEntity player = client.player;

        for (int index = 0; index < rainCount; index++) {
            float wind = 1.5F + MathHelper.sin(time * 0.24F + rainPhase[index]) * 0.6F;
            rainVelocityX[index] = wind;
            rainVelocityZ[index] = MathHelper.cos(time * 0.18F + rainPhase[index] * 1.3F) * 0.4F;
            rainSpeed[index] = MathHelper.sqrt(rainVelocityX[index] * rainVelocityX[index]
                + rainVelocityY[index] * rainVelocityY[index]
                + rainVelocityZ[index] * rainVelocityZ[index]);
            rainX[index] += rainVelocityX[index] * delta;
            rainY[index] += rainVelocityY[index] * delta;
            rainZ[index] += rainVelocityZ[index] * delta;

            if (shouldRespawn(rainX[index], rainY[index], rainZ[index], rainFloor[index],
                player)) {
                spawnRain(client, index);
            }
        }
    }

    private static void simulateSnow(MinecraftClient client, float delta) {
        int target = MathHelper.clamp(Math.round(620.0F * AtmosphereConfig.density), 160,
            maxSnow);

        if (snowCount > target) {
            snowCount = target;
        }

        while (snowCount < target) {
            spawnSnow(client, snowCount);
            snowCount++;
        }

        ClientPlayerEntity player = client.player;

        for (int index = 0; index < snowCount; index++) {
            float sway = MathHelper.sin(time * 1.4F + snowPhase[index]) * 0.5F;
            snowVelocityX[index] = sway;
            snowVelocityZ[index] = MathHelper.cos(time * 1.1F + snowPhase[index] * 1.7F) * 0.38F;
            snowX[index] += snowVelocityX[index] * delta;
            snowY[index] += snowVelocityY[index] * delta;
            snowZ[index] += snowVelocityZ[index] * delta;

            if (shouldRespawn(snowX[index], snowY[index], snowZ[index], snowFloor[index],
                player)) {
                spawnSnow(client, index);
            }
        }
    }

    private static void spawnRain(MinecraftClient client, int index) {
        ClientWorld world = client.world;
        ClientPlayerEntity player = client.player;
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double radius = Math.sqrt(random.nextDouble()) * spawnRadius;
        double x = player.getX() + Math.cos(angle) * radius;
        double z = player.getZ() + Math.sin(angle) * radius;
        float surface = surfaceHeight(world, x, z);
        float floor = Math.max(surface - 1.5F, (float) player.getY() - 8.0F);
        float top = Math.max(surface, (float) player.getY()) + 18.0F;
        rainX[index] = (float) x;
        rainZ[index] = (float) z;
        rainY[index] = floor + random.nextFloat() * (top - floor);
        rainVelocityY[index] = -(rainSpeedMin
            + random.nextFloat() * (rainSpeedMax - rainSpeedMin));
        rainPhase[index] = random.nextFloat() * 6.2831855F;
        rainSize[index] = random.nextFloat();
        rainFloor[index] = floor;
    }

    private static void spawnSnow(MinecraftClient client, int index) {
        ClientWorld world = client.world;
        ClientPlayerEntity player = client.player;
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double radius = Math.sqrt(random.nextDouble()) * spawnRadius;
        double x = player.getX() + Math.cos(angle) * radius;
        double z = player.getZ() + Math.sin(angle) * radius;
        float surface = surfaceHeight(world, x, z);
        float floor = Math.max(surface - 1.0F, (float) player.getY() - 8.0F);
        float top = Math.max(surface, (float) player.getY()) + 16.0F;
        snowX[index] = (float) x;
        snowZ[index] = (float) z;
        snowY[index] = floor + random.nextFloat() * (top - floor);
        snowVelocityY[index] = -(snowSpeedMin
            + random.nextFloat() * (snowSpeedMax - snowSpeedMin));
        snowPhase[index] = random.nextFloat() * 6.2831855F;
        snowSize[index] = random.nextFloat();
        snowFloor[index] = floor;
    }

    private static boolean shouldRespawn(float x, float y, float z, float floor,
        ClientPlayerEntity player) {
        if (y < floor || y < player.getY() - 18.0F || y > player.getY() + 34.0F) {
            return true;
        }

        float dx = x - (float) player.getX();
        float dz = z - (float) player.getZ();
        return dx * dx + dz * dz > (float) (spawnRadius * spawnRadius * 1.7D);
    }

    private static float surfaceHeight(ClientWorld world, double x, double z) {
        int blockX = MathHelper.floor(x);
        int blockZ = MathHelper.floor(z);
        long key = ((long) blockX << 32) ^ (blockZ & 0xFFFFFFFFL);
        Integer cached = surfaceHeights.get(key);

        if (cached != null) {
            return cached;
        }

        int height = world.getTopY(Heightmap.Type.WORLD_SURFACE, blockX, blockZ);

        if (surfaceHeights.size() >= surfaceCacheLimit) {
            surfaceHeights.clear();
        }

        surfaceHeights.put(key, height);
        return height;
    }

    private static void reset() {
        rainCount = 0;
        snowCount = 0;
        lastFrameNanos = 0L;
        lastWorld = null;
        surfaceHeights.clear();
    }

    private static int withAlpha(int color, float alpha) {
        int value = Math.round(MathHelper.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        return value << 24 | color & 0xFFFFFF;
    }
}
