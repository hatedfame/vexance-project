package wtf.vexance.render.atmosphere;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import wtf.vexance.config.AtmosphereConfig;

public final class AccumulatedSnow {
    public record SnowPile(BlockPos block, double x, double y, double z, float height,
        boolean artificial) {
    }

    private static final int radius = 18;
    private static final float minDepth = 0.02F;
    private static final float fullCover = 0.15F;
    private static final float maxAlpha = 0.55F;
    private static final float lift = 0.015F;
    private static final float minLight = 0.18F;
    private static final float nightLight = 0.28F;
    private static final int textureBlocks = 4;
    private static final BlockPos.Mutable probe = new BlockPos.Mutable();

    private AccumulatedSnow() {
    }

    public static void render(WorldRenderContext context, MinecraftClient client) {
        if (!snowing() || client.world == null || client.player == null) {
            return;
        }

        World world = client.world;
        int centerX = client.player.getBlockX();
        int centerZ = client.player.getBlockZ();
        float dayLight = dayLight(world);
        RenderLayer layer = SnowRenderLayer.coverLayer();
        VertexConsumer consumer = context.consumers().getBuffer(layer);
        MatrixStack.Entry entry = context.matrices().peek();
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();

        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int x = centerX + dx;
                int z = centerZ + dz;
                float base = SnowField.baseAt(x, z);

                if (Float.isNaN(base)) {
                    continue;
                }

                float depth = SnowField.depthAt(x, z);

                if (depth < minDepth) {
                    continue;
                }

                float cover = MathHelper.clamp(depth / fullCover, 0.0F, 1.0F);
                float alpha = cover * cover * (3.0F - 2.0F * cover) * maxAlpha;
                float frost = 0.6F + 0.4F * SnowField.noiseAt(x * 0.65D, z * 0.65D);
                alpha *= frost;
                float light = columnLight(world, x, z, base, dayLight);
                int color = withAlpha(white(light), alpha);

                for (int part = 0; part < 4; part++) {
                    float surface = SnowField.surfaceAt(x, z, part);

                    if (Float.isNaN(surface)) {
                        continue;
                    }

                    float minX = x + (part & 1) * 0.5F;
                    float minZ = z + (part >> 1 & 1) * 0.5F;
                    float y = surface + lift;

                    topVertex(consumer, entry, minX, minZ, y, color, cameraPos);
                    topVertex(consumer, entry, minX, minZ + 0.5F, y, color, cameraPos);
                    topVertex(consumer, entry, minX + 0.5F, minZ + 0.5F, y, color, cameraPos);
                    topVertex(consumer, entry, minX + 0.5F, minZ, y, color, cameraPos);
                }
            }
        }
    }

    public static SnowPile nearestPile(MinecraftClient client, double x, double y, double z,
        double maxDistance) {
        if (!snowing() || client.world == null) {
            return null;
        }

        int centerX = MathHelper.floor(x);
        int centerZ = MathHelper.floor(z);
        int range = MathHelper.ceil(maxDistance);
        SnowPile best = null;
        double bestDistance = Double.MAX_VALUE;

        for (int dz = -range; dz <= range; dz++) {
            for (int dx = -range; dx <= range; dx++) {
                int blockX = centerX + dx;
                int blockZ = centerZ + dz;
                float depth = SnowField.depthAt(blockX, blockZ);
                float base = SnowField.baseAt(blockX, blockZ);

                if (depth < minDepth || Float.isNaN(base) || Math.abs(base - y) > 1.2D) {
                    continue;
                }

                double distance = Math.hypot(blockX + 0.5D - x, blockZ + 0.5D - z);

                if (distance > maxDistance || distance >= bestDistance) {
                    continue;
                }

                bestDistance = distance;
                best = new SnowPile(new BlockPos(blockX, MathHelper.floor(base) - 1, blockZ),
                    blockX + 0.5D, base + depth, blockZ + 0.5D, depth, false);
            }
        }

        return best;
    }

    public static SnowPile snowmanPile(MinecraftClient client, SnowmanPlacement snowman) {
        if (client.world == null) {
            return null;
        }

        double yaw = snowman.yaw() * Math.PI / 180.0D;
        int blockX = MathHelper.floor(snowman.x() + Math.sin(yaw) * 0.8D);
        int blockZ = MathHelper.floor(snowman.z() + Math.cos(yaw) * 0.8D);
        float base = SnowField.baseAt(blockX, blockZ);

        if (Float.isNaN(base)) {
            World world = client.world;
            int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, blockX, blockZ);
            base = top + 1.0F;
        }

        return new SnowPile(new BlockPos(blockX, MathHelper.floor(base) - 1, blockZ),
            blockX + 0.5D, base + 0.22F, blockZ + 0.5D, 0.22F, true);
    }

    public static void consume(SnowPile pile) {
        if (pile.artificial()) {
            return;
        }

        SnowField.consume(pile.block().getX(), pile.block().getZ(), pile.height() * 0.85F);
    }

    private static boolean snowing() {
        return AtmosphereConfig.enabled && "Снег".equals(AtmosphereConfig.precipitation);
    }

    private static void topVertex(VertexConsumer consumer, MatrixStack.Entry entry, float worldX,
        float worldZ, float y, int color, Vec3d cameraPos) {
        consumer.vertex(entry, (float) (worldX - cameraPos.x), (float) (y - cameraPos.y),
            (float) (worldZ - cameraPos.z))
            .texture(textureU(worldX), textureU(worldZ))
            .color(color);
    }

    private static float textureU(float world) {
        int block = MathHelper.floor(world);
        return (Math.floorMod(block, textureBlocks) + world - block) / textureBlocks;
    }

    private static int withAlpha(int color, float alpha) {
        return (int) (alpha * 255.0F) << 24 | color & 0xFFFFFF;
    }

    private static int white(float factor) {
        int value = Math.min(255, Math.round(255.0F * factor));
        return 0xFF000000 | value << 16 | value << 8 | value;
    }

    private static float columnLight(World world, int x, int z, float base, float dayLight) {
        probe.set(x, MathHelper.floor(base + 0.02F), z);
        int sky = world.getLightingProvider().get(LightType.SKY).getLightLevel(probe);
        int blockLight = world.getLightingProvider().get(LightType.BLOCK).getLightLevel(probe);

        if (sky == 0 && blockLight == 0) {
            sky = 15;
        }

        float darkness = world.getAmbientDarkness() / 16.0F;
        float skyLit = sky / 15.0F * dayLight * (1.0F - 0.75F * darkness);
        float blockLit = blockLight / 15.0F;
        return minLight + (1.0F - minLight) * Math.max(skyLit, blockLit);
    }

    private static float dayLight(World world) {
        float time = Math.floorMod(world.getTimeOfDay(), 24000L);
        float night = smoothstep(11500.0F, 13500.0F, time)
            - smoothstep(22500.0F, 24000.0F, time);
        return 1.0F - (1.0F - nightLight) * night;
    }

    private static float smoothstep(float min, float max, float value) {
        float clamped = MathHelper.clamp((value - min) / (max - min), 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }
}
