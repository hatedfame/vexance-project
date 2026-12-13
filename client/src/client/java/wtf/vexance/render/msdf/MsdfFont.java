package wtf.vexance.render.msdf;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

public class MsdfFont {
    private static final int codepointLimit = 0x10000;

    private MsdfGlyph[] glyphs = new MsdfGlyph[0];
    private GpuTexture texture;
    private GpuTextureView textureView;
    private float lineHeight;
    private float ascender;
    private float pxRange;
    private float emSize;
    private boolean loaded;

    public void load(Identifier atlas, Identifier metrics) {
        if (loaded) {
            return;
        }

        try (InputStream atlasStream = open(atlas); InputStream metricsStream = open(metrics)) {
            load(atlasStream, metricsStream);
        } catch (Exception exception) {
            loaded = false;
        }
    }

    public boolean load(InputStream atlasStream, InputStream metricsStream) {
        if (loaded) {
            return true;
        }

        try {
            NativeImage nativeimage = NativeImage.read(atlasStream);
            int i = nativeimage.getWidth();
            int j = nativeimage.getHeight();
            texture = RenderSystem.getDevice().createTexture(
                    () -> "vexance:msdf_atlas",
                    GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                    TextureFormat.RGBA8,
                    i,
                    j,
                    1,
                    1);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, nativeimage);
            textureView = RenderSystem.getDevice().createTextureView(texture);
            nativeimage.close();

            JsonObject jsonobject = JsonParser.parseString(new String(metricsStream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject jsonobject1 = jsonobject.getAsJsonObject("atlas");
            pxRange = jsonobject1.has("distanceRange") ? jsonobject1.get("distanceRange").getAsFloat() : jsonobject1.get("pxRange").getAsFloat();
            boolean flag = jsonobject1.has("yOrigin") && "bottom".equals(jsonobject1.get("yOrigin").getAsString());
            JsonObject jsonobject2 = jsonobject.getAsJsonObject("metrics");
            emSize = jsonobject2.get("emSize").getAsFloat();
            lineHeight = jsonobject2.get("lineHeight").getAsFloat();
            ascender = jsonobject2.get("ascender").getAsFloat();
            MsdfGlyph[] parsedGlyphs = new MsdfGlyph[codepointLimit];

            for (JsonElement jsonelement : jsonobject.getAsJsonArray("glyphs")) {
                JsonObject jsonobject3 = jsonelement.getAsJsonObject();
                int k = jsonobject3.get("unicode").getAsInt();
                float f = jsonobject3.has("advance") ? jsonobject3.get("advance").getAsFloat() : 0.0F;
                float f1 = 0.0F;
                float f2 = 0.0F;
                float f3 = 0.0F;
                float f4 = 0.0F;
                float f5 = 0.0F;
                float f6 = 0.0F;
                float f7 = 0.0F;
                float f8 = 0.0F;

                if (jsonobject3.has("atlasBounds")) {
                    JsonObject jsonobject4 = jsonobject3.getAsJsonObject("atlasBounds");
                    float f9 = jsonobject4.get("left").getAsFloat();
                    float f10 = jsonobject4.get("bottom").getAsFloat();
                    float f11 = jsonobject4.get("right").getAsFloat();
                    float f12 = jsonobject4.get("top").getAsFloat();
                    f3 = f9 / i;
                    f4 = f11 / i;

                    if (flag) {
                        f5 = 1.0F - f12 / j;
                        f6 = 1.0F - f10 / j;
                    } else {
                        f5 = Math.min(f10, f12) / j;
                        f6 = Math.max(f10, f12) / j;
                    }

                }

                if (jsonobject3.has("planeBounds")) {
                    JsonObject jsonobject5 = jsonobject3.getAsJsonObject("planeBounds");
                    float f13 = jsonobject5.get("left").getAsFloat();
                    float f14 = jsonobject5.get("bottom").getAsFloat();
                    float f15 = jsonobject5.get("right").getAsFloat();
                    float f16 = jsonobject5.get("top").getAsFloat();
                    f7 = f13;
                    f8 = f16;
                    f1 = f15 - f13;
                    f2 = f16 - f14;
                }

                if (k >= 0 && k < codepointLimit) {
                    parsedGlyphs[k] = new MsdfGlyph(k, f, f1, f2, f3, f5, f4, f6, f7, f8);
                }
            }

            glyphs = parsedGlyphs;
            loaded = true;
        } catch (Exception exception) {
            loaded = false;
        }

        return loaded;
    }

    private static InputStream open(Identifier id) throws Exception {
        return MinecraftClient.getInstance().getResourceManager().getResource(id).orElseThrow().getInputStream();
    }

    public MsdfGlyph getGlyph(int codepoint) {
        return codepoint >= 0 && codepoint < glyphs.length ? glyphs[codepoint] : null;
    }

    public GpuTextureView getTextureView() {
        return textureView;
    }

    public float getLineHeight() {
        return lineHeight;
    }

    public float getAscender() {
        return ascender;
    }

    public float getPxRange() {
        return pxRange;
    }

    public float getEmSize() {
        return emSize;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public void adopt(MsdfFont other) {
        glyphs = other.glyphs;
        texture = other.texture;
        textureView = other.textureView;
        lineHeight = other.lineHeight;
        ascender = other.ascender;
        pxRange = other.pxRange;
        emSize = other.emSize;
        loaded = other.loaded;
    }

    public float getStringWidth(String text, float size) {
        float f = size / emSize;
        float f1 = 0.0F;

        for (int i = 0; i < text.length(); i++) {
            MsdfGlyph msdfglyph = getGlyph(text.charAt(i));

            if (msdfglyph != null) {
                f1 += msdfglyph.advance * f;
            }
        }

        return f1;
    }
}
