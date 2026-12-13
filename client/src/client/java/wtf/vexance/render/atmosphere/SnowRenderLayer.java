package wtf.vexance.render.atmosphere;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import wtf.vexance.render.image.ImagePipeline;

public final class SnowRenderLayer {
    private static final Identifier texture = ImagePipeline.whiteIdentifier();
    private static final Identifier coverTexture = Identifier.of("vexance",
        "textures/environment/snow_cover.png");
    private static final RenderPipeline opaquePipeline = pipeline(false);
    private static final RenderPipeline translucentPipeline = pipeline(true);
    private static final RenderLayer layer = RenderLayer.of("vexance_snow_unlit",
        RenderSetup.builder(opaquePipeline).texture("Sampler0", texture).build());
    private static final RenderLayer cover = RenderLayer.of("vexance_snow_cover",
        RenderSetup.builder(translucentPipeline)
            .texture("Sampler0", coverTexture,
                () -> RenderSystem.getSamplerCache().getRepeated(FilterMode.LINEAR))
            .translucent()
            .build());
    private static final Map<Identifier, RenderLayer> translucent = new HashMap<>();

    private SnowRenderLayer() {
    }

    public static RenderLayer layer() {
        return layer;
    }

    public static RenderLayer coverLayer() {
        return cover;
    }

    public static RenderLayer translucent(Identifier texture) {
        return translucent.computeIfAbsent(texture, id -> RenderLayer.of(
            "vexance_snow_translucent_" + id.getPath(),
            RenderSetup.builder(translucentPipeline).texture("Sampler0", id).translucent()
                .build()));
    }

    private static RenderPipeline pipeline(boolean translucent) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.of("vexance",
                translucent ? "pipeline/snow_unlit_translucent" : "pipeline/snow_unlit"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withCull(false)
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS);

        if (translucent) {
            builder.withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false);
        } else {
            builder.withoutBlend();
        }

        return builder.build();
    }
}
