package wtf.vexance.render.atmosphere;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import wtf.vexance.config.AtmosphereConfig;

public final class SnowField {
    private static final int chunkSize = 16;
    private static final int margin = 2;
    private static final int leeReach = 10;
    private static final int heightMargin = margin + leeReach + 1;
    private static final int heightWindow = chunkSize + 2 * heightMargin;
    private static final int surveyWindow = chunkSize + 2 * margin;
    private static final int columns = chunkSize * chunkSize;
    private static final int parts = 4;
    private static final int directions = 8;
    private static final float openDepth = 0.14F;
    private static final float maxDeposition = 3.5F;
    private static final float openDeposition = 0.62F;
    private static final float windStrength = 0.8F;
    private static final long windBucketTicks = 320L;
    private static final long windCycleBuckets = 63L;
    private static final float windTurn = 0.1F;
    private static final float growRate = 0.22F;
    private static final float meltRate = 0.1F;
    private static final float seedShare = 0.75F;
    private static final long updateInterval = 250_000_000L;
    private static final long surveyLifetime = 12_000_000_000L;
    private static final int fieldRadius = 20;
    private static final int noiseSeed = 0x6B1A;
    private static final float[] directionX = new float[directions];
    private static final float[] directionZ = new float[directions];
    private static final Map<Long, FieldChunk> chunks = new HashMap<>();
    private static World lastWorld;
    private static long lastUpdate;

    static {
        for (int direction = 0; direction < directions; direction++) {
            double angle = direction * Math.PI * 2.0D / directions;
            directionX[direction] = (float) Math.cos(angle);
            directionZ[direction] = (float) Math.sin(angle);
        }
    }

    private SnowField() {
    }

    public static void update(MinecraftClient client) {
        if (!active(client)) {
            chunks.clear();
            lastWorld = null;
            return;
        }

        long now = System.nanoTime();
        World world = client.world;

        if (world != lastWorld) {
            chunks.clear();
            lastWorld = world;
            lastUpdate = 0L;
        }

        if (now - lastUpdate < updateInterval) {
            return;
        }

        float delta = lastUpdate == 0L ? 0.25F
            : Math.min(1.0F, (now - lastUpdate) / 1.0E9F);
        lastUpdate = now;
        int centerX = client.player.getBlockX() >> 4;
        int centerZ = client.player.getBlockZ() >> 4;
        int reach = (fieldRadius >> 4) + 1;
        long windBucket = world.getTime() / windBucketTicks;
        float angle = Math.floorMod(windBucket, windCycleBuckets) * windTurn;
        float windiness = windStrength;

        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int chunkX = centerX + dx;
                int chunkZ = centerZ + dz;
                long key = pack(chunkX, chunkZ);
                FieldChunk chunk = chunks.get(key);

                if (chunk == null) {
                    chunk = new FieldChunk(chunkX, chunkZ);
                    survey(world, chunk);
                    chunks.put(key, chunk);
                    seed(chunk);
                } else if (now - chunk.surveyedAt > surveyLifetime) {
                    survey(world, chunk);
                    chunk.surveyedAt = now;
                }

                grow(chunk, angle, windiness, delta);
            }
        }

        Iterator<Map.Entry<Long, FieldChunk>> iterator = chunks.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Long, FieldChunk> entry = iterator.next();
            FieldChunk chunk = entry.getValue();

            if (Math.abs(chunk.x - centerX) > reach + 1
                || Math.abs(chunk.z - centerZ) > reach + 1) {
                iterator.remove();
            }
        }
    }

    public static float baseAt(int x, int z) {
        FieldChunk chunk = chunks.get(pack(x >> 4, z >> 4));

        if (chunk == null) {
            return Float.NaN;
        }

        return chunk.base[(z & 15) << 4 | x & 15];
    }

    public static float surfaceAt(int x, int z, int part) {
        FieldChunk chunk = chunks.get(pack(x >> 4, z >> 4));

        if (chunk == null) {
            return Float.NaN;
        }

        float height = chunk.surface[((z & 15) << 4 | x & 15) * parts + part];
        return Float.isFinite(height) ? height : Float.NaN;
    }

    public static float depthAt(int x, int z) {
        FieldChunk chunk = chunks.get(pack(x >> 4, z >> 4));

        if (chunk == null) {
            return 0.0F;
        }

        return chunk.depth[(z & 15) << 4 | x & 15];
    }

    public static float noiseAt(double x, double z) {
        return valueNoise(x, z);
    }

    public static void consume(int x, int z, float amount) {
        FieldChunk chunk = chunks.get(pack(x >> 4, z >> 4));

        if (chunk == null) {
            return;
        }

        int index = (z & 15) << 4 | x & 15;
        chunk.depth[index] = Math.max(0.0F, chunk.depth[index] - amount);
    }

    public static float capacity(float deposition) {
        float clamped = MathHelper.clamp(deposition, 0.0F, maxDeposition);
        return openDepth * (float) Math.pow(clamped, 0.85);
    }

    private static boolean active(MinecraftClient client) {
        return AtmosphereConfig.enabled && "Снег".equals(AtmosphereConfig.precipitation)
            && client.world != null && client.player != null;
    }

    private static void seed(FieldChunk chunk) {
        for (int index = 0; index < columns; index++) {
            if (Float.isNaN(chunk.base[index])) {
                continue;
            }

            chunk.depth[index] = capacity(chunk.calm[index]) * seedShare;
        }
    }

    private static void grow(FieldChunk chunk, float angle, float windiness, float delta) {
        for (int index = 0; index < columns; index++) {
            if (Float.isNaN(chunk.base[index])) {
                continue;
            }

            float target = capacity(deposition(chunk, index, angle, windiness));
            float before = chunk.depth[index];
            float rate = target > before ? growRate : meltRate;
            float step = (float) -Math.expm1(-rate * delta);
            chunk.depth[index] = before + (target - before) * step;
        }
    }

    private static float deposition(FieldChunk chunk, int index, float angle, float windiness) {
        float calm = chunk.calm[index];

        if (windiness <= 0.001F) {
            return calm;
        }

        float sector = angle / ((float) Math.PI * 2.0F) * directions;
        sector -= Math.floor(sector / directions) * directions;
        int first = (int) sector;
        float blend = sector - first;
        int second = (first + 1) % directions;
        float windy = MathHelper.lerp(blend, chunk.windy[index * directions + first],
            chunk.windy[index * directions + second]);
        return calm + (windy - calm) * windiness;
    }

    private static void survey(World world, FieldChunk chunk) {
        int[] heightBlocking = new int[heightWindow * heightWindow];
        int[] heightGround = new int[heightWindow * heightWindow];
        float[] base = new float[surveyWindow * surveyWindow];
        float[] surface = new float[surveyWindow * surveyWindow * parts];
        float[] calm = new float[surveyWindow * surveyWindow];
        float[] windy = new float[surveyWindow * surveyWindow * directions];
        int originX = chunk.x * chunkSize - margin;
        int originZ = chunk.z * chunkSize - margin;
        int heightOriginX = chunk.x * chunkSize - heightMargin;
        int heightOriginZ = chunk.z * chunkSize - heightMargin;

        for (int hz = 0; hz < heightWindow; hz++) {
            for (int hx = 0; hx < heightWindow; hx++) {
                int x = heightOriginX + hx;
                int z = heightOriginZ + hz;
                heightBlocking[hz * heightWindow + hx] =
                    world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                heightGround[hz * heightWindow + hx] =
                    world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            }
        }

        for (int wz = 0; wz < surveyWindow; wz++) {
            for (int wx = 0; wx < surveyWindow; wx++) {
                int x = originX + wx;
                int z = originZ + wz;
                int window = wz * surveyWindow + wx;
                int top = heightAt(heightGround, x, z, heightOriginX, heightOriginZ) - 1;
                BlockPos immutable = new BlockPos(x, top, z);
                BlockState ground = world.getBlockState(immutable);
                BlockState above = world.getBlockState(immutable.up());
                VoxelShape shape = ground.getOutlineShape(world, immutable);

                if (top <= 0 || shape.isEmpty()
                    || !(above.isAir() || above.isReplaceable())) {
                    base[window] = Float.NaN;
                    fill(surface, window, Float.NEGATIVE_INFINITY);
                    continue;
                }

                float maxY = Math.min(1.0F, (float) shape.getMax(Direction.Axis.Y));
                base[window] = top + maxY;
                fill(surface, window, Float.NEGATIVE_INFINITY);

                for (Box box : shape.getBoundingBoxes()) {
                    float height = top + Math.min(1.0F, (float) box.maxY);

                    for (int part = 0; part < parts; part++) {
                        float partX = (part & 1) * 0.5F;
                        float partZ = (part >> 1 & 1) * 0.5F;

                        if (box.maxX > partX && box.minX < partX + 0.5F
                            && box.maxZ > partZ && box.minZ < partZ + 0.5F
                            && height > surface[window * parts + part]) {
                            surface[window * parts + part] = height;
                        }
                    }
                }
                float relief = 0.0F;

                for (int dz = -3; dz <= 3; dz++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        relief += heightAt(heightGround, x + dx, z + dz,
                            heightOriginX, heightOriginZ);
                    }
                }

                relief = base[window] - relief / 49.0F;
                float ridge = MathHelper.clamp((relief - 0.4F) / 3.0F, 0.0F, 1.0F);
                float hollow = MathHelper.clamp((-relief - 0.3F) / 2.0F, 0.0F, 1.0F);
                calm[window] = MathHelper.clamp(
                    1.0F + 0.18F * hollow - 0.1F * ridge, 0.3F, 1.3F);

                for (int direction = 0; direction < directions; direction++) {
                    float lee = 0.0F;
                    float bank = 0.0F;

                    for (int step = 1; step <= leeReach; step++) {
                        int upwindX = Math.round(x - directionX[direction] * step);
                        int upwindZ = Math.round(z - directionZ[direction] * step);
                        float height = obstacle(heightBlocking, heightGround, upwindX, upwindZ,
                            heightOriginX, heightOriginZ) - base[window];

                        if (height > 0.4F) {
                            lee = Math.max(lee, leeStrength(height, step));
                        }
                    }

                    for (int step = 1; step <= 2; step++) {
                        int downwindX = Math.round(x + directionX[direction] * step);
                        int downwindZ = Math.round(z + directionZ[direction] * step);
                        float height = obstacle(heightBlocking, heightGround, downwindX,
                            downwindZ, heightOriginX, heightOriginZ) - base[window];

                        if (height > 0.6F) {
                            bank = Math.max(bank, step == 1 ? 0.7F : 0.3F);
                        }
                    }

                    windy[window * directions + direction] = MathHelper.clamp(
                        openDeposition + 2.3F * lee + 0.7F * bank + 0.6F * hollow
                            - 0.55F * ridge,
                        0.06F, 3.9F);
                }
            }
        }

        for (int lz = 0; lz < chunkSize; lz++) {
            for (int lx = 0; lx < chunkSize; lx++) {
                int index = lz << 4 | lx;
                int window = (lz + margin) * surveyWindow + lx + margin;
                chunk.base[index] = base[window];
                System.arraycopy(surface, window * parts, chunk.surface, index * parts, parts);

                if (Float.isNaN(base[window])) {
                    continue;
                }

                chunk.calm[index] = calm[window];

                for (int direction = 0; direction < directions; direction++) {
                    chunk.windy[index * directions + direction] =
                        windy[window * directions + direction];
                }
            }
        }

        chunk.surveyedAt = System.nanoTime();
    }

    private static float obstacle(int[] blocking, int[] ground, int x, int z, int originX,
        int originZ) {
        return heightAt(ground, x, z, originX, originZ)
            + (heightAt(blocking, x, z, originX, originZ)
                - heightAt(ground, x, z, originX, originZ)) * 0.55F;
    }

    private static int heightAt(int[] heights, int x, int z, int originX, int originZ) {
        int localX = x - originX;
        int localZ = z - originZ;

        if (localX < 0 || localZ < 0 || localX >= heightWindow || localZ >= heightWindow) {
            return 0;
        }

        return heights[localZ * heightWindow + localX];
    }

    private static void fill(float[] target, int window, float value) {
        int start = window * parts;

        for (int part = 0; part < parts; part++) {
            target[start + part] = value;
        }
    }

    private static float leeStrength(float height, float distance) {
        float ratio = distance / Math.max(height, 0.8F);
        float profile = ratio < 1.0F ? 0.5F + 0.5F * ratio
            : (float) Math.exp(-(ratio - 1.0F) / 2.2F);
        return Math.min(1.0F, height / 2.2F) * profile;
    }

    private static float valueNoise(double x, double z) {
        int x0 = MathHelper.floor(x);
        int z0 = MathHelper.floor(z);
        float fx = smooth((float) (x - x0));
        float fz = smooth((float) (z - z0));
        float a = unit(x0, z0);
        float b = unit(x0 + 1, z0);
        float c = unit(x0, z0 + 1);
        float d = unit(x0 + 1, z0 + 1);
        return MathHelper.lerp(fz, MathHelper.lerp(fx, a, b), MathHelper.lerp(fx, c, d));
    }

    private static float unit(int x, int z) {
        int hash = x * 0x27D4EB2D ^ z * 0x165667B1 ^ noiseSeed * 0x9E3779B9;
        hash ^= hash >>> 15;
        hash *= 0x85EBCA6B;
        hash ^= hash >>> 13;
        hash *= 0xC2B2AE35;
        hash ^= hash >>> 16;
        return (hash >>> 8) * 0x1.0p-24F;
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static long pack(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static final class FieldChunk {
        private final int x;
        private final int z;
        private final float[] base = new float[columns];
        private final float[] surface = new float[columns * parts];
        private final float[] depth = new float[columns];
        private final float[] calm = new float[columns];
        private final float[] windy = new float[columns * directions];
        private long surveyedAt;

        private FieldChunk(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }
}
