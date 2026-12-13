package wtf.vexance.render.cosmetica;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CosmeticModel {
    private static final float modelScale = 1.0F / 16.0F;
    private static final float defaultUvWidth = 16.0F;
    private static final float defaultUvHeight = 16.0F;
    private static final Map<String, CosmeticModel> models = new HashMap<>();

    public record Quad(float[][] corners, float[][] uvs, float nx, float ny, float nz) {
    }

    private static final int[][][] faceVertices = {
        {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
        {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
        {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
        {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
        {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
        {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}}
    };
    private static final String[] faceNames = {"down", "up", "north", "south", "west", "east"};

    private final List<Quad> quads;

    private CosmeticModel(List<Quad> quads) {
        this.quads = quads;
    }

    public List<Quad> quads() {
        return quads;
    }

    public static CosmeticModel get(Cosmetica.Cosmetic cosmetic) {
        CosmeticModel cached = models.get(cosmetic.id());

        if (cached != null) {
            return cached;
        }

        try {
            String json = Files.readString(Cosmetica.folder(cosmetic.id())
                .resolve("model.json"));
            CosmeticModel parsed = parse(JsonParser.parseString(json).getAsJsonObject());
            models.put(cosmetic.id(), parsed);
            return parsed;
        } catch (Exception exception) {
            models.put(cosmetic.id(), null);
            return null;
        }
    }

    public static void forget(String id) {
        models.remove(id);
    }

    private static CosmeticModel parse(JsonObject root) {
        float uvWidth = defaultUvWidth;
        float uvHeight = defaultUvHeight;

        if (root.has("texture_size") && root.get("texture_size").isJsonArray()) {
            JsonArray size = root.getAsJsonArray("texture_size");

            if (size.size() == 2) {
                uvWidth = Math.max(1.0F, size.get(0).getAsFloat());
                uvHeight = Math.max(1.0F, size.get(1).getAsFloat());
            }
        }

        List<Quad> quads = new ArrayList<>();

        if (root.has("elements") && root.get("elements").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("elements")) {
                if (element.isJsonObject()) {
                    parseElement(element.getAsJsonObject(), uvWidth, uvHeight, quads);
                }
            }
        }

        return new CosmeticModel(quads);
    }

    private static void parseElement(JsonObject element, float uvWidth, float uvHeight,
        List<Quad> quads) {
        if (!element.has("from") || !element.has("to") || !element.has("faces")) {
            return;
        }

        float[] from = coords(element.getAsJsonArray("from"));
        float[] to = coords(element.getAsJsonArray("to"));
        float[] rotationOrigin = new float[3];
        float rotateX = 0.0F;
        float rotateY = 0.0F;
        float rotateZ = 0.0F;

        if (element.has("rotation") && element.get("rotation").isJsonObject()) {
            JsonObject rotation = element.getAsJsonObject("rotation");

            if (rotation.has("origin") && rotation.get("origin").isJsonArray()) {
                rotationOrigin = coords(rotation.getAsJsonArray("origin"));
            }

            if (rotation.has("angle") && rotation.has("axis")) {
                float angle = rotation.get("angle").getAsFloat();
                String axis = rotation.get("axis").getAsString();

                if (axis.equalsIgnoreCase("x")) {
                    rotateX = angle;
                } else if (axis.equalsIgnoreCase("y")) {
                    rotateY = angle;
                } else if (axis.equalsIgnoreCase("z")) {
                    rotateZ = angle;
                }
            } else {
                rotateX = rotation.has("x") ? rotation.get("x").getAsFloat() : 0.0F;
                rotateY = rotation.has("y") ? rotation.get("y").getAsFloat() : 0.0F;
                rotateZ = rotation.has("z") ? rotation.get("z").getAsFloat() : 0.0F;
            }
        }

        JsonObject faces = element.getAsJsonObject("faces");

        for (int face = 0; face < faceNames.length; face++) {
            if (!faces.has(faceNames[face]) || !faces.get(faceNames[face]).isJsonObject()) {
                continue;
            }

            JsonObject faceData = faces.getAsJsonObject(faceNames[face]);

            if (!faceData.has("uv") || !faceData.get("uv").isJsonArray()) {
                continue;
            }

            JsonArray uv = faceData.getAsJsonArray("uv");

            if (uv.size() != 4) {
                continue;
            }

            int quadrant = (faceData.has("rotation") ? faceData.get("rotation").getAsInt() : 0)
                / 90 & 3;
            float u0 = uv.get(0).getAsFloat() / uvWidth;
            float v0 = uv.get(1).getAsFloat() / uvHeight;
            float u1 = uv.get(2).getAsFloat() / uvWidth;
            float v1 = uv.get(3).getAsFloat() / uvHeight;
            float[][] corners = new float[4][3];
            float[][] uvs = new float[4][2];

            for (int vertex = 0; vertex < 4; vertex++) {
                int[] order = faceVertices[face][vertex];
                float[] corner = corners[vertex];
                corner[0] = order[0] == 0 ? from[0] : to[0];
                corner[1] = order[1] == 0 ? from[1] : to[1];
                corner[2] = order[2] == 0 ? from[2] : to[2];
                rotateCorner(corner, rotationOrigin, rotateX, rotateY, rotateZ);

                for (int axis = 0; axis < 3; axis++) {
                    corner[axis] *= modelScale;
                }

                int slot = (vertex + quadrant) % 4;
                uvs[vertex][0] = slot > 1 ? u1 : u0;
                uvs[vertex][1] = slot > 0 && slot < 3 ? v1 : v0;
            }

            float[] normal = normal(corners);
            quads.add(new Quad(corners, uvs, normal[0], normal[1], normal[2]));
        }
    }

    private static float[] coords(JsonArray array) {
        float[] values = new float[3];

        for (int i = 0; i < 3 && i < array.size(); i++) {
            values[i] = array.get(i).getAsFloat();
        }

        return values;
    }

    private static void rotateCorner(float[] corner, float[] origin, float rotateX,
        float rotateY, float rotateZ) {
        if (rotateX != 0.0F) {
            float[] rotated = rotatePoint(corner[1], corner[2], origin[1], origin[2],
                (float) Math.toRadians(rotateX));
            corner[1] = rotated[0];
            corner[2] = rotated[1];
        }

        if (rotateY != 0.0F) {
            float[] rotated = rotatePoint(corner[0], corner[2], origin[0], origin[2],
                (float) Math.toRadians(rotateY));
            corner[0] = rotated[0];
            corner[2] = rotated[1];
        }

        if (rotateZ != 0.0F) {
            float[] rotated = rotatePoint(corner[0], corner[1], origin[0], origin[1],
                (float) Math.toRadians(rotateZ));
            corner[0] = rotated[0];
            corner[1] = rotated[1];
        }
    }

    private static float[] rotatePoint(float first, float second, float originFirst,
        float originSecond, float angle) {
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        float shiftedFirst = first - originFirst;
        float shiftedSecond = second - originSecond;
        return new float[]{shiftedFirst * cos - shiftedSecond * sin + originFirst,
            shiftedFirst * sin + shiftedSecond * cos + originSecond};
    }

    private static float[] normal(float[][] corners) {
        float ax = corners[1][0] - corners[0][0];
        float ay = corners[1][1] - corners[0][1];
        float az = corners[1][2] - corners[0][2];
        float bx = corners[2][0] - corners[0][0];
        float by = corners[2][1] - corners[0][1];
        float bz = corners[2][2] - corners[0][2];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);

        if (length < 1.0E-6F) {
            return new float[]{0.0F, 0.0F, 1.0F};
        }

        return new float[]{nx / length, ny / length, nz / length};
    }
}
