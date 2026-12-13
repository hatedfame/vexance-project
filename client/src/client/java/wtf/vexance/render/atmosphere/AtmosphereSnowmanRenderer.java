package wtf.vexance.render.atmosphere;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.joml.Vector3f;
import wtf.vexance.config.AtmosphereConfig;

public final class AtmosphereSnowmanRenderer {
    private static final int cellSize = 7;
    private static final int cellRange = 3;
    private static final int maxSnowmen = 20;
    private static final long refreshNanos = 350_000_000L;
    private static final double minDistance = 3.4D;
    private static final double maxDistance = cellSize * cellRange + 1.5D;
    private static final float renderDistance = 28.0F;
    private static final float detailDistance = 12.0F;
    private static final float simplifyDistance = 20.0F;
    private static final float baseScale = 0.92F;

    private static final int snowColor = 0xFFFFFAF0;
    private static final int snowBase = 0xFFDCE7F2;
    private static final int coal = 0xFF17171C;
    private static final int carrot = 0xFFFF8A2A;
    private static final int scarf = 0xFFD33A3A;
    private static final int twig = 0xFF5C4128;
    private static final int hat = 0xFF101014;

    private static final Vector3f lightDirection =
        new Vector3f(0.35F, 0.86F, 0.37F).normalize();
    private static final Vector3f cylinderAxis = new Vector3f();
    private static final Vector3f cylinderHelper = new Vector3f();
    private static final Vector3f cylinderRight = new Vector3f();
    private static final Vector3f cylinderUp = new Vector3f();
    private static final float[] sinPhi = new float[33];
    private static final float[] cosPhi = new float[33];

    private static final Map<Long, SnowmanPlacement> placements = new HashMap<>();
    private static final Map<Long, SnowmanPlacement> desired = new HashMap<>();
    private static final Map<Long, Long> scares = new HashMap<>();

    private static final long scareNanos = 1_000_000_000L;
    private static final long jumpNanos = 450_000_000L;
    private static final float jumpHeight = 0.55F;
    private static final float hatLiftScale = 1.35F;

    private static World lastWorld;
    private static long lastRefresh;
    private static int lastAmount;
    private static boolean attackWasDown;

    private AtmosphereSnowmanRenderer() {
    }

    public static Map<Long, SnowmanPlacement> placements() {
        return placements;
    }

    public static void emitSnowball(VertexConsumer consumer, MatrixStack.Entry entry,
        Vec3d position, float radius) {
        emitSnowball(consumer, entry, position, radius, snowColor);
    }

    public static void emitSnowball(VertexConsumer consumer, MatrixStack.Entry entry,
        Vec3d position, float radius, int color) {
        emitSphere(consumer, entry, (float) position.x, (float) position.y, (float) position.z,
            radius, radius, radius, color, 8, 6);
    }

    public static void render(WorldRenderContext context, MinecraftClient client) {
        if (!AtmosphereConfig.snowmen || client.world == null || client.player == null) {
            placements.clear();
            scares.clear();
            lastWorld = null;
            return;
        }

        refresh(client.world, client.player);

        if (placements.isEmpty()) {
            return;
        }

        handleScareClick(client);

        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        RenderLayer layer = SnowRenderLayer.layer();
        VertexConsumer consumer = context.consumers().getBuffer(layer);
        MatrixStack matrices = context.matrices();
        long now = System.nanoTime();

        for (Map.Entry<Long, SnowmanPlacement> entry : placements.entrySet()) {
            SnowmanPlacement snowman = entry.getValue();
            float dx = (float) (snowman.x() - cameraPos.x);
            float dy = (float) (snowman.y() - cameraPos.y);
            float dz = (float) (snowman.z() - cameraPos.z);

            float distance = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);

            if (distance > renderDistance) {
                continue;
            }

            float bodyLift = 0.0F;
            float hatLift = 0.0F;
            float squash = 1.0F;
            float trembleX = 0.0F;
            SnowPrank.Pose pose = SnowPrank.pose(entry.getKey(), now, snowman.yaw());
            float lean = pose.lean();
            float armRaise = pose.armRaise();
            float armForward = pose.armForward();
            float yaw = pose.yaw();
            Long scareStart = scares.get(entry.getKey());

            if (scareStart != null) {
                float t = (now - scareStart) / (float) scareNanos;
                float landing = (float) Math.exp(-Math.pow((t - 0.45F) / 0.06F, 2.0D));

                if (t < 0.45F) {
                    float h = t / 0.45F;
                    float arc = 4.0F * h * (1.0F - h);
                    bodyLift = jumpHeight * arc;
                    hatLift = bodyLift * hatLiftScale;
                    lean += -11.0F * arc;
                } else {
                    float fade = 1.0F - (t - 0.45F) / 0.55F;
                    trembleX = 0.03F * fade * MathHelper.sin(t * 60.0F);
                }

                squash = 1.0F - 0.16F * landing;
            }

            emitGroundPile(consumer, matrices.peek(), snowman, cameraPos, distance);
            matrices.push();
            matrices.translate(dx, dy, dz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
            matrices.translate(trembleX, bodyLift, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(lean));
            matrices.scale(snowman.scale() * (1.0F + (1.0F - squash) * 0.35F), snowman.scale()
                * squash, snowman.scale() * (1.0F + (1.0F - squash) * 0.35F));
            emitSnowman(consumer, matrices.peek(), hatLift, armRaise, armForward, distance);
            matrices.pop();
        }
    }

    private static void handleScareClick(MinecraftClient client) {
        long now = System.nanoTime();
        scares.values().removeIf(start -> now - start > scareNanos);

        boolean down = client.options.attackKey.isPressed();
        boolean press = down && !attackWasDown;
        attackWasDown = down;

        if (!press || client.currentScreen != null) {
            return;
        }

        Vec3d eye = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0F);
        long bestKey = 0L;
        double bestAlong = 0.0D;

        for (Map.Entry<Long, SnowmanPlacement> entry : placements.entrySet()) {
            SnowmanPlacement snowman = entry.getValue();
            Vec3d offset = new Vec3d(snowman.x(), snowman.y() + 0.9D * snowman.scale(),
                snowman.z()).subtract(eye);
            double along = offset.dotProduct(look);

            if (along <= 0.0D || along > 4.6D
                || Math.sqrt(Math.max(0.0D, offset.lengthSquared() - along * along))
                    > 0.85D * snowman.scale()) {
                continue;
            }

            if (bestAlong == 0.0D || along < bestAlong) {
                bestAlong = along;
                bestKey = entry.getKey();
            }
        }

        if (bestAlong > 0.0D && !scares.containsKey(bestKey)) {
            scares.put(bestKey, now);
        }
    }

    private static void refresh(World world, ClientPlayerEntity player) {
        int amount = MathHelper.clamp(Math.round(AtmosphereConfig.snowmanAmount), 1, 8);
        long now = System.nanoTime();

        if (world == lastWorld && amount == lastAmount && now - lastRefresh < refreshNanos) {
            return;
        }

        lastWorld = world;
        lastAmount = amount;
        lastRefresh = now;
        desired.clear();

        Vec3d playerPos = player.getEntityPos();
        int baseX = Math.floorDiv(MathHelper.floor(playerPos.x), cellSize);
        int baseZ = Math.floorDiv(MathHelper.floor(playerPos.z), cellSize);
        float chance = MathHelper.clamp(amount / 9.0F, 0.12F, 0.8F);
        int limit = Math.min(maxSnowmen, amount * 4 + 4);

        for (int gridX = baseX - cellRange; gridX <= baseX + cellRange; gridX++) {
            for (int gridZ = baseZ - cellRange; gridZ <= baseZ + cellRange; gridZ++) {
                long key = packCell(gridX, gridZ);
                SnowmanPlacement existing = placements.get(key);

                if (existing != null) {
                    desired.put(key, existing);
                    continue;
                }

                if (desired.size() >= limit) {
                    continue;
                }

                int hash = hash(gridX, gridZ);

                if ((hash & 0xFF) / 255.0F > chance) {
                    continue;
                }

                double x = gridX * cellSize + 1.5D
                    + ((hash >>> 8 & 0xFF) / 255.0D) * (cellSize - 3.0D);
                double z = gridZ * cellSize + 1.5D
                    + ((hash >>> 16 & 0xFF) / 255.0D) * (cellSize - 3.0D);
                double distance = horizontalDistance(playerPos, x, z);

                if (distance < minDistance || distance > maxDistance) {
                    continue;
                }

                int top = world.getTopY(Heightmap.Type.WORLD_SURFACE,
                    MathHelper.floor(x), MathHelper.floor(z));

                if (Math.abs(top - playerPos.y) > 22.0D) {
                    continue;
                }

                BlockPos ground = new BlockPos(MathHelper.floor(x), top - 1,
                    MathHelper.floor(z));

                if (!world.getBlockState(ground).isSolidBlock(world, ground)
                    || !world.getBlockState(ground.up()).isAir()) {
                    continue;
                }

                float yaw = (hash >>> 24 & 0xFF) / 255.0F * 360.0F;
                float scale = baseScale * (0.9F + ((hash >>> 5 & 0x3F) / 63.0F) * 0.22F);
                desired.put(key, new SnowmanPlacement(x, top, z, yaw, scale));
            }
        }

        placements.clear();
        placements.putAll(desired);
        scares.keySet().removeIf(key -> !placements.containsKey(key));
    }

    private static void emitGroundPile(VertexConsumer consumer, MatrixStack.Entry entry,
        SnowmanPlacement snowman, Vec3d cameraPos, float distance) {
        int level = distance > simplifyDistance ? 2 : distance > detailDistance ? 1 : 0;
        float scale = snowman.scale();
        double yaw = snowman.yaw() * Math.PI / 180.0D;
        float cosYaw = (float) Math.cos(yaw);
        float sinYaw = (float) Math.sin(yaw);
        emitGroundLump(consumer, entry, snowman, cameraPos, scale, 0.0F, 0.72F, cosYaw, sinYaw,
            0.46F, 0.12F, 0.34F, 0.08F, lod(level, 14, 10, 7), lod(level, 8, 6, 5));
        emitGroundLump(consumer, entry, snowman, cameraPos, scale, -0.24F, 0.61F, cosYaw, sinYaw,
            0.24F, 0.09F, 0.22F, 0.07F, lod(level, 10, 8, 5), lod(level, 7, 5, 4));
        emitGroundLump(consumer, entry, snowman, cameraPos, scale, 0.26F, 0.83F, cosYaw, sinYaw,
            0.2F, 0.08F, 0.18F, 0.06F, lod(level, 10, 8, 5), lod(level, 7, 5, 4));
    }

    private static void emitGroundLump(VertexConsumer consumer, MatrixStack.Entry entry,
        SnowmanPlacement snowman, Vec3d cameraPos, float scale, float localX, float localZ,
        float cosYaw, float sinYaw, float radiusX, float radiusY, float radiusZ, float height,
        int segments, int rings) {
        float offsetX = (localX * cosYaw + localZ * sinYaw) * scale;
        float offsetZ = (-localX * sinYaw + localZ * cosYaw) * scale;
        float centerX = (float) (snowman.x() + offsetX - cameraPos.x);
        float centerY = (float) (snowman.y() + height * scale - cameraPos.y);
        float centerZ = (float) (snowman.z() + offsetZ - cameraPos.z);
        emitSphere(consumer, entry, centerX, centerY, centerZ, radiusX * scale, radiusY * scale,
            radiusZ * scale, snowBase, segments, rings);
    }

    private static void emitSnowman(VertexConsumer consumer, MatrixStack.Entry entry,
        float hatLift, float armRaise, float armForward, float distance) {
        int level = distance > simplifyDistance ? 2 : distance > detailDistance ? 1 : 0;

        emitSphere(consumer, entry, 0.0F, 0.5F, 0.0F, 0.58F, 0.5F, 0.58F, snowColor,
            lod(level, 20, 14, 10), lod(level, 12, 9, 6));
        emitSphere(consumer, entry, 0.0F, 1.12F, 0.0F, 0.42F, 0.4F, 0.42F, snowColor,
            lod(level, 16, 12, 8), lod(level, 10, 8, 5));
        emitSphere(consumer, entry, 0.0F, 1.66F, 0.0F, 0.3F, 0.29F, 0.3F, snowColor,
            lod(level, 12, 10, 7), lod(level, 8, 7, 5));

        if (level == 0) {
            emitSphere(consumer, entry, -0.105F, 1.73F, 0.252F, 0.05F, 0.05F, 0.05F, coal,
                6, 4);
            emitSphere(consumer, entry, 0.105F, 1.73F, 0.252F, 0.05F, 0.05F, 0.05F, coal,
                6, 4);
        }

        emitCylinder(consumer, entry, 0.0F, 1.665F, 0.255F, 0.0F, 1.63F, 0.55F, 0.072F, 0.006F,
            carrot, lod(level, 8, 6, 6));

        if (level == 0) {
            for (int index = -2; index <= 2; index++) {
                float x = index * 0.062F;
                float y = 1.585F - (2 - Math.abs(index)) * 0.02F;
                emitSphere(consumer, entry, x, y, 0.278F, 0.024F, 0.024F, 0.024F, coal, 5,
                    4);
            }

            for (int index = 0; index < 3; index++) {
                emitSphere(consumer, entry, 0.0F, 1.28F - index * 0.16F, 0.39F, 0.036F, 0.036F,
                    0.036F, coal, 5, 4);
            }
        }

        emitCylinder(consumer, entry, 0.0F, 1.37F, 0.0F, 0.0F, 1.49F, 0.0F, 0.365F, 0.385F,
            scarf, lod(level, 14, 10, 8));

        if (level < 2) {
            emitSphere(consumer, entry, 0.16F, 1.36F, 0.32F, 0.095F, 0.085F, 0.085F, scarf,
                8, level == 0 ? 6 : 5);
            emitBox(consumer, entry, 0.19F, 1.16F, 0.35F, 0.13F, 0.34F, 0.055F, scarf);
            emitBox(consumer, entry, 0.29F, 1.08F, 0.34F, 0.11F, 0.28F, 0.05F, scarf);

            float armStartY = 1.18F + armRaise * 0.18F;
            float armEndY = 1.43F + armRaise;
            float armEndZ = 0.02F + armForward * 0.78F;
            float grip = MathHelper.clamp((armRaise + 0.85F) / 0.75F, 0.0F, 1.0F);
            grip = grip * grip * (3.0F - 2.0F * grip);
            float armSpread = 0.88F - 0.68F * grip;
            float fingerX = armSpread - 0.08F;
            emitCylinder(consumer, entry, -0.36F, armStartY, 0.0F, -armSpread, armEndY,
                armEndZ, 0.034F, 0.024F, twig, level == 0 ? 6 : 5);
            emitCylinder(consumer, entry, 0.36F, armStartY, 0.0F, armSpread, armEndY,
                armEndZ, 0.034F, 0.024F, twig, level == 0 ? 6 : 5);
            emitCylinder(consumer, entry, -fingerX, armEndY - 0.1F, armEndZ,
                -fingerX + 0.07F, armEndY - 0.22F, armEndZ + 0.12F * armForward,
                0.022F, 0.015F, twig, level == 0 ? 5 : 4);
            emitCylinder(consumer, entry, fingerX, armEndY - 0.1F, armEndZ,
                fingerX - 0.07F, armEndY - 0.22F, armEndZ + 0.12F * armForward,
                0.022F, 0.015F, twig, level == 0 ? 5 : 4);
        }

        emitCylinder(consumer, entry, 0.0F, 1.9F + hatLift, 0.0F, 0.0F, 1.945F + hatLift, 0.0F,
            0.4F, 0.4F, hat, lod(level, 14, 10, 10));
        emitCylinder(consumer, entry, 0.0F, 1.945F + hatLift, 0.0F, 0.0F, 2.26F + hatLift, 0.0F,
            0.245F, 0.245F, hat, lod(level, 12, 9, 8));
        emitCylinder(consumer, entry, 0.0F, 1.945F + hatLift, 0.0F, 0.0F, 2.03F + hatLift, 0.0F,
            0.252F, 0.252F, scarf, lod(level, 12, 9, 8));
    }

    private static int lod(int level, int detailed, int medium, int simple) {
        return level == 0 ? detailed : level == 1 ? medium : simple;
    }

    private static void emitSphere(VertexConsumer consumer, MatrixStack.Entry entry, float centerX,
        float centerY, float centerZ, float radiusX, float radiusY, float radiusZ, int color,
        int segments, int rings) {
        for (int segment = 0; segment <= segments; segment++) {
            float phi = (float) (Math.PI * 2.0 * segment / segments);
            sinPhi[segment] = MathHelper.sin(phi);
            cosPhi[segment] = MathHelper.cos(phi);
        }

        for (int ring = 0; ring < rings; ring++) {
            float theta0 = (float) (Math.PI * ring / rings);
            float theta1 = (float) (Math.PI * (ring + 1) / rings);
            float sinTheta0 = MathHelper.sin(theta0);
            float cosTheta0 = MathHelper.cos(theta0);
            float sinTheta1 = MathHelper.sin(theta1);
            float cosTheta1 = MathHelper.cos(theta1);

            for (int segment = 0; segment < segments; segment++) {
                emitSphereVertex(consumer, entry, centerX, centerY, centerZ, radiusX, radiusY,
                    radiusZ, sinTheta0, cosTheta0, sinPhi[segment], cosPhi[segment], color);
                emitSphereVertex(consumer, entry, centerX, centerY, centerZ, radiusX, radiusY,
                    radiusZ, sinTheta0, cosTheta0, sinPhi[segment + 1], cosPhi[segment + 1],
                    color);
                emitSphereVertex(consumer, entry, centerX, centerY, centerZ, radiusX, radiusY,
                    radiusZ, sinTheta1, cosTheta1, sinPhi[segment + 1], cosPhi[segment + 1],
                    color);
                emitSphereVertex(consumer, entry, centerX, centerY, centerZ, radiusX, radiusY,
                    radiusZ, sinTheta1, cosTheta1, sinPhi[segment], cosPhi[segment], color);
            }
        }
    }

    private static void emitSphereVertex(VertexConsumer consumer, MatrixStack.Entry entry,
        float centerX, float centerY, float centerZ, float radiusX, float radiusY, float radiusZ,
        float sinTheta, float cosTheta, float sinPhi, float cosPhi, int color) {
        float normalX = sinTheta * cosPhi / radiusX;
        float normalY = cosTheta / radiusY;
        float normalZ = sinTheta * sinPhi / radiusZ;
        float length = MathHelper.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
        emitVertex(consumer, entry, centerX + sinTheta * cosPhi * radiusX,
            centerY + cosTheta * radiusY, centerZ + sinTheta * sinPhi * radiusZ,
            normalX / length, normalY / length, normalZ / length, color);
    }

    private static void emitCylinder(VertexConsumer consumer, MatrixStack.Entry entry, float startX,
        float startY, float startZ, float endX, float endY, float endZ, float startRadius,
        float endRadius, int color, int segments) {
        cylinderAxis.set(endX - startX, endY - startY, endZ - startZ);
        float length = cylinderAxis.length();

        if (length < 0.0001F) {
            return;
        }

        cylinderAxis.div(length);
        cylinderHelper.set(Math.abs(cylinderAxis.y) > 0.95F ? 1.0F : 0.0F,
            Math.abs(cylinderAxis.y) > 0.95F ? 0.0F : 1.0F, 0.0F);
        cylinderRight.set(cylinderAxis).cross(cylinderHelper).normalize();
        cylinderUp.set(cylinderAxis).cross(cylinderRight).normalize();

        for (int segment = 0; segment < segments; segment++) {
            float angle0 = (float) (Math.PI * 2.0 * segment / segments);
            float angle1 = (float) (Math.PI * 2.0 * (segment + 1) / segments);
            float cos0 = MathHelper.cos(angle0);
            float sin0 = MathHelper.sin(angle0);
            float cos1 = MathHelper.cos(angle1);
            float sin1 = MathHelper.sin(angle1);
            float normalX0 = cylinderRight.x * cos0 + cylinderUp.x * sin0;
            float normalY0 = cylinderRight.y * cos0 + cylinderUp.y * sin0;
            float normalZ0 = cylinderRight.z * cos0 + cylinderUp.z * sin0;
            float normalX1 = cylinderRight.x * cos1 + cylinderUp.x * sin1;
            float normalY1 = cylinderRight.y * cos1 + cylinderUp.y * sin1;
            float normalZ1 = cylinderRight.z * cos1 + cylinderUp.z * sin1;

            emitVertex(consumer, entry, startX + normalX0 * startRadius,
                startY + normalY0 * startRadius, startZ + normalZ0 * startRadius, normalX0,
                normalY0, normalZ0, color);
            emitVertex(consumer, entry, startX + normalX1 * startRadius,
                startY + normalY1 * startRadius, startZ + normalZ1 * startRadius, normalX1,
                normalY1, normalZ1, color);
            emitVertex(consumer, entry, endX + normalX1 * endRadius,
                endY + normalY1 * endRadius, endZ + normalZ1 * endRadius, normalX1, normalY1,
                normalZ1, color);
            emitVertex(consumer, entry, endX + normalX0 * endRadius,
                endY + normalY0 * endRadius, endZ + normalZ0 * endRadius, normalX0, normalY0,
                normalZ0, color);
        }

        if (endRadius > 0.001F) {
            emitCap(consumer, entry, endX, endY, endZ, cylinderRight, cylinderUp, endRadius,
                color, segments, cylinderAxis.x, cylinderAxis.y, cylinderAxis.z);
        }

        if (startRadius > 0.001F) {
            emitCap(consumer, entry, startX, startY, startZ, cylinderRight, cylinderUp,
                startRadius, color, segments, -cylinderAxis.x, -cylinderAxis.y,
                -cylinderAxis.z);
        }
    }

    private static void emitCap(VertexConsumer consumer, MatrixStack.Entry entry, float centerX,
        float centerY, float centerZ, Vector3f right, Vector3f up, float radius, int color,
        int segments, float normalX, float normalY, float normalZ) {
        for (int segment = 0; segment < segments; segment++) {
            float angle0 = (float) (Math.PI * 2.0 * segment / segments);
            float angle1 = (float) (Math.PI * 2.0 * (segment + 1) / segments);
            float cos0 = MathHelper.cos(angle0);
            float sin0 = MathHelper.sin(angle0);
            float cos1 = MathHelper.cos(angle1);
            float sin1 = MathHelper.sin(angle1);
            emitVertex(consumer, entry, centerX, centerY, centerZ, normalX, normalY, normalZ,
                color);
            emitVertex(consumer, entry, centerX + (right.x * cos0 + up.x * sin0) * radius,
                centerY + (right.y * cos0 + up.y * sin0) * radius,
                centerZ + (right.z * cos0 + up.z * sin0) * radius, normalX, normalY, normalZ,
                color);
            emitVertex(consumer, entry, centerX + (right.x * cos1 + up.x * sin1) * radius,
                centerY + (right.y * cos1 + up.y * sin1) * radius,
                centerZ + (right.z * cos1 + up.z * sin1) * radius, normalX, normalY, normalZ,
                color);
            emitVertex(consumer, entry, centerX + (right.x * cos1 + up.x * sin1) * radius,
                centerY + (right.y * cos1 + up.y * sin1) * radius,
                centerZ + (right.z * cos1 + up.z * sin1) * radius, normalX, normalY, normalZ,
                color);
        }
    }

    private static void emitBox(VertexConsumer consumer, MatrixStack.Entry entry, float centerX,
        float centerY, float centerZ, float sizeX, float sizeY, float sizeZ, int color) {
        float halfX = sizeX * 0.5F;
        float halfY = sizeY * 0.5F;
        float halfZ = sizeZ * 0.5F;
        emitBoxFace(consumer, entry, color,
            centerX - halfX, centerY - halfY, centerZ + halfZ,
            centerX + halfX, centerY - halfY, centerZ + halfZ,
            centerX + halfX, centerY + halfY, centerZ + halfZ,
            centerX - halfX, centerY + halfY, centerZ + halfZ,
            0.0F, 0.0F, 1.0F);
        emitBoxFace(consumer, entry, color,
            centerX + halfX, centerY - halfY, centerZ - halfZ,
            centerX - halfX, centerY - halfY, centerZ - halfZ,
            centerX - halfX, centerY + halfY, centerZ - halfZ,
            centerX + halfX, centerY + halfY, centerZ - halfZ,
            0.0F, 0.0F, -1.0F);
        emitBoxFace(consumer, entry, color,
            centerX - halfX, centerY - halfY, centerZ - halfZ,
            centerX - halfX, centerY - halfY, centerZ + halfZ,
            centerX - halfX, centerY + halfY, centerZ + halfZ,
            centerX - halfX, centerY + halfY, centerZ - halfZ,
            -1.0F, 0.0F, 0.0F);
        emitBoxFace(consumer, entry, color,
            centerX + halfX, centerY - halfY, centerZ + halfZ,
            centerX + halfX, centerY - halfY, centerZ - halfZ,
            centerX + halfX, centerY + halfY, centerZ - halfZ,
            centerX + halfX, centerY + halfY, centerZ + halfZ,
            1.0F, 0.0F, 0.0F);
        emitBoxFace(consumer, entry, color,
            centerX - halfX, centerY - halfY, centerZ - halfZ,
            centerX + halfX, centerY - halfY, centerZ - halfZ,
            centerX + halfX, centerY - halfY, centerZ + halfZ,
            centerX - halfX, centerY - halfY, centerZ + halfZ,
            0.0F, -1.0F, 0.0F);
        emitBoxFace(consumer, entry, color,
            centerX - halfX, centerY + halfY, centerZ + halfZ,
            centerX + halfX, centerY + halfY, centerZ + halfZ,
            centerX + halfX, centerY + halfY, centerZ - halfZ,
            centerX - halfX, centerY + halfY, centerZ - halfZ,
            0.0F, 1.0F, 0.0F);
    }

    private static void emitBoxFace(VertexConsumer consumer, MatrixStack.Entry entry, int color,
        float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2,
        float z2, float x3, float y3, float z3, float normalX, float normalY, float normalZ) {
        emitVertex(consumer, entry, x0, y0, z0, normalX, normalY, normalZ, color);
        emitVertex(consumer, entry, x1, y1, z1, normalX, normalY, normalZ, color);
        emitVertex(consumer, entry, x2, y2, z2, normalX, normalY, normalZ, color);
        emitVertex(consumer, entry, x3, y3, z3, normalX, normalY, normalZ, color);
    }

    private static void emitVertex(VertexConsumer consumer, MatrixStack.Entry entry, float x,
        float y, float z, float normalX, float normalY, float normalZ, int color) {
        int shaded = shade(color, normalX, normalY, normalZ);
        consumer.vertex(entry, x, y, z)
            .texture(0.5F, 0.5F)
            .color(shaded);
    }

    public static int shade(int color, float normalX, float normalY, float normalZ) {
        float diffuse = normalX * lightDirection.x + normalY * lightDirection.y
            + normalZ * lightDirection.z;
        boolean snow = color == snowColor || color == snowBase;
        float factor = snow ? 0.82F + 0.18F * Math.max(0.0F, diffuse)
            : 0.96F + 0.04F * Math.max(0.0F, diffuse);
        int red = Math.round(((color >> 16) & 0xFF) * factor);
        int green = Math.round(((color >> 8) & 0xFF) * factor);
        int blue = Math.round((color & 0xFF) * factor);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static long packCell(int gridX, int gridZ) {
        return ((long) gridX << 32) ^ (gridZ & 0xFFFFFFFFL);
    }

    private static double horizontalDistance(Vec3d from, double x, double z) {
        double dx = from.x - x;
        double dz = from.z - z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static int hash(int x, int z) {
        int value = x * 374761393 + z * 668265263;
        value = (value ^ (value >>> 13)) * 1274126177;
        return value ^ (value >>> 16);
    }
}
