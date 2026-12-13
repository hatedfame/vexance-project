package wtf.vexance.effects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

public final class ShahedModel {
    private static final String resource = "/assets/vexance/models/shahed.stl";
    private static final float modelCenterZ = 47.64758F;
    private static final float worldLength = 1.25F;
    private static final float scale = worldLength / 95.29516F;
    private static final int upSign = 1;

    private static final float[] positions = loadPositions();
    private static final float[] normals = loadNormals();

    private ShahedModel() {
    }

    public static boolean available() {
        return positions.length > 0;
    }

    public static int triangleCount() {
        return positions.length / 9;
    }

    public static void render(VertexConsumer consumer, MatrixStack.Entry entry, int color) {
        for (int index = 0; index < positions.length; index += 9) {
            int normalIndex = index / 3;

            vertex(consumer, entry, positions[index], positions[index + 1],
                positions[index + 2], normals[normalIndex], normals[normalIndex + 1],
                normals[normalIndex + 2], color);
            vertex(consumer, entry, positions[index + 3], positions[index + 4],
                positions[index + 5], normals[normalIndex], normals[normalIndex + 1],
                normals[normalIndex + 2], color);
            vertex(consumer, entry, positions[index + 6], positions[index + 7],
                positions[index + 8], normals[normalIndex], normals[normalIndex + 1],
                normals[normalIndex + 2], color);
        }
    }

    private static void vertex(VertexConsumer consumer, MatrixStack.Entry entry,
        float x, float y, float z, float nx, float ny, float nz, int color) {
        consumer.vertex(entry, x, y, z)
            .color(color)
            .texture(0.5F, 0.5F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
            .normal(entry, nx, ny, nz);
    }

    private static float[] loadPositions() {
        byte[] bytes = readResource();

        if (bytes == null || bytes.length < 84) {
            return new float[0];
        }

        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int count = buffer.getInt(80);
        int expected = 84 + count * 50;

        if (count <= 0 || expected != bytes.length) {
            return new float[0];
        }

        float[] result = new float[count * 9];
        int index = 0;

        for (int triangle = 0; triangle < count; triangle++) {
            buffer.position(84 + triangle * 50 + 12);
            float[] first = readVertex(buffer);
            float[] second = readVertex(buffer);
            float[] third = readVertex(buffer);

            if (upSign < 0) {
                float[] swap = second;
                second = third;
                third = swap;
            }

            result[index++] = first[0];
            result[index++] = first[1];
            result[index++] = first[2];
            result[index++] = second[0];
            result[index++] = second[1];
            result[index++] = second[2];
            result[index++] = third[0];
            result[index++] = third[1];
            result[index++] = third[2];
        }

        return result;
    }

    private static float[] loadNormals() {
        float[] result = new float[positions.length / 3];

        for (int index = 0; index < positions.length; index += 9) {
            float ax = positions[index + 3] - positions[index];
            float ay = positions[index + 4] - positions[index + 1];
            float az = positions[index + 5] - positions[index + 2];
            float bx = positions[index + 6] - positions[index];
            float by = positions[index + 7] - positions[index + 1];
            float bz = positions[index + 8] - positions[index + 2];
            float nx = ay * bz - az * by;
            float ny = az * bx - ax * bz;
            float nz = ax * by - ay * bx;
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            int normalIndex = index / 3;

            if (length > 0.000001F) {
                result[normalIndex] = nx / length;
                result[normalIndex + 1] = ny / length;
                result[normalIndex + 2] = nz / length;
            } else {
                result[normalIndex + 1] = 1.0F;
            }
        }

        return result;
    }

    private static float[] readVertex(ByteBuffer buffer) {
        float x = buffer.getFloat() * scale * upSign;
        float y = buffer.getFloat() * scale;
        float z = (buffer.getFloat() - modelCenterZ) * scale;
        return new float[] {x, y, z};
    }

    private static byte[] readResource() {
        try (InputStream input = ShahedModel.class.getResourceAsStream(resource)) {
            return input == null ? null : input.readAllBytes();
        } catch (IOException exception) {
            return null;
        }
    }
}
