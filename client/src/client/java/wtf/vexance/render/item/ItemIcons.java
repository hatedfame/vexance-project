package wtf.vexance.render.item;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import wtf.vexance.render.image.ImagePipeline;

public final class ItemIcons {
    private static final Map<String, Icon> cache = new HashMap<>();

    private static SpriteAtlasTexture itemsAtlas;
    private static SpriteAtlasTexture blocksAtlas;

    private ItemIcons() {
    }

    public static void draw(Matrix4f matrix, ItemStack stack, float x, float y, float size) {
        draw(matrix, stack, x, y, size, FilterMode.NEAREST, 1.0F);
    }

    public static void drawLinear(Matrix4f matrix, ItemStack stack, float x, float y, float size) {
        draw(matrix, stack, x, y, size, FilterMode.LINEAR, 1.0F);
    }

    public static void drawCube(Matrix4f matrix, ItemStack stack, float x, float y, float size,
        float alpha) {
        CubeIcons faces = cubeIcons(stack);

        if (faces == null) {
            draw(matrix, stack, x, y, size, FilterMode.LINEAR, alpha);
            return;
        }

        float edge = size * 0.5F;
        float halfWidth = edge * 0.8660254F;
        float centerX = x + size / 2.0F;
        float slope = edge * 0.5F;
        float midY = y + slope;
        float bottomY = y + edge;

        face(matrix, faces.side(), centerX - halfWidth, midY, halfWidth, slope, 0.0F, edge,
            alpha * 0.58F);
        face(matrix, faces.side(), centerX, bottomY, halfWidth, -slope, 0.0F, edge,
            alpha * 0.78F);
        face(matrix, faces.top(), centerX - halfWidth, midY, halfWidth, -slope, halfWidth,
            slope, alpha);
    }

    private static void face(Matrix4f matrix, Icon sprite, float originX, float originY,
        float axisX, float axisY, float sideX, float sideY, float alpha) {
        Matrix4f local = new Matrix4f()
            .setColumn(0, new Vector4f(axisX, axisY, 0.0F, 0.0F))
            .setColumn(1, new Vector4f(sideX, sideY, 0.0F, 0.0F))
            .setColumn(2, new Vector4f(0.0F, 0.0F, 1.0F, 0.0F))
            .setColumn(3, new Vector4f(originX, originY, 0.0F, 1.0F));
        Matrix4f transform = new Matrix4f(matrix).mul(local);
        ImagePipeline.drawRegion(sprite.view(), transform, 0.0F, 0.0F, 1.0F, 1.0F,
            sprite.minU(), sprite.minV(), sprite.maxU(), sprite.maxV(), 0.0F, alpha,
            FilterMode.NEAREST);
    }

    private static CubeIcons cubeIcons(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem)) {
            return null;
        }

        Identifier spriteId = spriteId(stack);
        Icon side = icon(stack, sideCandidates(spriteId));
        Icon top = icon(stack, topCandidates(spriteId));

        if (side == null || top == null) {
            return null;
        }

        return new CubeIcons(top, side);
    }

    private static void draw(Matrix4f matrix, ItemStack stack, float x, float y, float size,
        FilterMode filter, float alpha) {
        Icon icon = icon(stack);

        if (icon == null) {
            return;
        }

        ImagePipeline.drawRegion(icon.view(), matrix, x, y, size, size, icon.minU(), icon.minV(),
            icon.maxU(), icon.maxV(), 1.0F, alpha, filter);
    }

    private static Icon icon(ItemStack stack) {
        return icon(stack, itemCandidates(spriteId(stack)));
    }

    private static Icon icon(ItemStack stack, Identifier[] candidates) {
        SpriteAtlasTexture items = atlas(SpriteAtlasTexture.ITEMS_ATLAS_TEXTURE);
        SpriteAtlasTexture blocks = atlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);

        if (items == null || blocks == null) {
            return null;
        }

        if (items != itemsAtlas || blocks != blocksAtlas) {
            cache.clear();
            itemsAtlas = items;
            blocksAtlas = blocks;
        }

        StringBuilder cacheKey = new StringBuilder(String.valueOf(stack.getItem()));

        for (Identifier candidate : candidates) {
            cacheKey.append('|').append(candidate);
        }

        String key = cacheKey.toString();

        if (cache.containsKey(key)) {
            Icon cached = cache.get(key);

            if (cached != null) {
                return cached;
            }
        }

        Icon icon = resolve(stack, items, blocks, candidates);

        if (icon != null) {
            cache.put(key, icon);
        }

        return icon;
    }

    private static SpriteAtlasTexture atlas(Identifier id) {
        AbstractTexture texture = MinecraftClient.getInstance().getTextureManager().getTexture(id);
        return texture instanceof SpriteAtlasTexture atlas ? atlas : null;
    }

    private static Icon resolve(ItemStack stack, SpriteAtlasTexture items,
        SpriteAtlasTexture blocks, Identifier[] candidates) {
        if (stack.getItem() instanceof BlockItem) {
            Icon icon = resolve(blocks, candidates);

            if (icon != null) {
                return icon;
            }
        }

        return resolve(items, candidates);
    }

    private static Icon resolve(SpriteAtlasTexture atlas, Identifier[] candidates) {
        for (Identifier candidate : candidates) {
            try {
                Sprite sprite = atlas.getSprite(candidate);

                if (sprite != null && sprite.getContents().getId().equals(candidate)) {
                    return new Icon(atlas.getGlTextureView(), sprite.getMinU(), sprite.getMinV(),
                        sprite.getMaxU(), sprite.getMaxV());
                }
            } catch (Exception ignored) {
                continue;
            }
        }

        return null;
    }

    private static Identifier[] itemCandidates(Identifier base) {
        String path = base.getPath();

        if (path.startsWith("item/") || path.startsWith("block/")) {
            return new Identifier[]{base};
        }

        return new Identifier[]{base,
            Identifier.of(base.getNamespace(), "item/" + path),
            Identifier.of(base.getNamespace(), "block/" + path)};
    }

    private static Identifier[] sideCandidates(Identifier base) {
        return new Identifier[]{
            Identifier.of(base.getNamespace(), "block/" + strip(base.getPath()) + "_side"),
            Identifier.of(base.getNamespace(), "block/" + strip(base.getPath())),
            base};
    }

    private static Identifier[] topCandidates(Identifier base) {
        return new Identifier[]{
            Identifier.of(base.getNamespace(), "block/" + strip(base.getPath()) + "_top"),
            Identifier.of(base.getNamespace(), "block/" + strip(base.getPath())),
            base};
    }

    private static String strip(String path) {
        String stripped = path.startsWith("block/") ? path.substring("block/".length()) : path;
        return stripped.startsWith("item/") ? stripped.substring("item/".length()) : stripped;
    }

    private static Identifier spriteId(ItemStack stack) {
        Identifier model = stack.get(DataComponentTypes.ITEM_MODEL);
        return model != null ? model : Registries.ITEM.getId(stack.getItem());
    }

    private record Icon(GpuTextureView view, float minU, float minV, float maxU, float maxV) {
    }

    private record CubeIcons(Icon top, Icon side) {
    }
}
