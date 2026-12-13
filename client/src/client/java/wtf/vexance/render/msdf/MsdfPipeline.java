package wtf.vexance.render.msdf;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.Batching;
import wtf.vexance.render.RenderUtil;

public final class MsdfPipeline {
    private static final int maxGlyphs = 128;
    private static final int msdfDataSize = 128;
    private static final int glyphDataSize = maxGlyphs * 2 * 16;
    private static final int batchDataSlot = 256;
    private static final int batchDataSlots = 1024;
    private static final int batchGlyphSlots = 256;

    private static RenderPipeline pipeline;
    private static RenderPipeline depthPipeline;
    private static GpuBuffer msdfBuffer;
    private static GpuBuffer glyphBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer msdfData;
    private static ByteBuffer glyphData;
    private static boolean initialized;

    private MsdfPipeline() {
    }

    public static void init() {
        if (initialized) {
            return;
        }

        initialized = true;

        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/msdf"))
                    .withVertexShader(Identifier.of("vexance", "hud/msdf/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "hud/msdf/fragment"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            depthPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.of("vexance", "pipeline/msdf_world"))
                    .withVertexShader(Identifier.of("vexance", "hud/msdf/vertex"))
                    .withFragmentShader(Identifier.of("vexance", "hud/msdf/fragment"))
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            msdfBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:msdf_uniform", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    batchDataSlot * batchDataSlots);
            glyphBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:msdf_glyphs", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    glyphDataSize * batchGlyphSlots);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "vexance:msdf_vertex", GpuBuffer.USAGE_VERTEX, MemoryUtil.memAlloc(4).putInt(0).flip());
            msdfData = MemoryUtil.memAlloc(msdfDataSize);
            glyphData = MemoryUtil.memAlloc(glyphDataSize);
        } catch (Exception exception) {
            pipeline = null;
            depthPipeline = null;
        }
    }

    public static void drawString(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color) {
        drawString(matrix, font, text, x, y, size, color, false);
    }

    public static void drawString(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color, boolean world) {
        drawOutline(matrix, font, text, x, y, size, color, world, 0.0F, 0.0F);
    }

    public static void drawStringOutline(Matrix4f matrix, MsdfFont font, String text,
        float x, float y, float size, int color, float strength, float stroke) {
        drawOutline(matrix, font, text, x, y, size, color, false, strength, stroke);
    }

    private static void drawOutline(Matrix4f matrix, MsdfFont font, String text, float x,
        float y, float size, int color, boolean world, float outlineStrength, float stroke) {
        RenderPipeline selected = world ? depthPipeline : pipeline;

        if (selected == null || font == null || !font.isLoaded() || text.isEmpty()) {
            return;
        }

        float f = size / font.getEmSize();
        float f1 = x;
        float f2 = y + font.getAscender() * f;
        msdfData.clear();
        msdfData.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        msdfData.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        msdfData.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        msdfData.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
        msdfData.putFloat((color >> 16 & 0xFF) / 255.0F);
        msdfData.putFloat((color >> 8 & 0xFF) / 255.0F);
        msdfData.putFloat((color & 0xFF) / 255.0F);
        msdfData.putFloat((color >> 24 & 0xFF) / 255.0F);
        msdfData.putFloat(font.getPxRange()).putFloat(0.0F)
            .putFloat(stroke).putFloat(0.0F);
        msdfData.putFloat(0.0F).putFloat(outlineStrength).putFloat(0.0F).putFloat(0.0F);
        msdfData.flip();
        glyphData.clear();
        int i = 0;

        for (int j = 0; j < text.length() && i < maxGlyphs; j++) {
            MsdfGlyph msdfglyph = font.getGlyph(text.charAt(j));

            if (msdfglyph == null) {
                continue;
            }

            if (msdfglyph.width > 0.0F && msdfglyph.height > 0.0F) {
                glyphData.putFloat(f1 + msdfglyph.bearingX * f);
                glyphData.putFloat(f2 - msdfglyph.bearingY * f);
                glyphData.putFloat(msdfglyph.width * f);
                glyphData.putFloat(msdfglyph.height * f);
                glyphData.putFloat(msdfglyph.u0).putFloat(msdfglyph.v0);
                glyphData.putFloat(msdfglyph.u1 - msdfglyph.u0).putFloat(msdfglyph.v1 - msdfglyph.v0);
                i++;
            }

            f1 += msdfglyph.advance * f;
        }

        if (i == 0) {
            return;
        }

        glyphData.flip();

        if (!world) {
            Batching.text(selected, dummyVertexBuffer, msdfBuffer, glyphBuffer, font, msdfData, glyphData, i,
                RenderUtil.scissorRect());
            return;
        }

        GpuSampler gpusampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();
        CommandEncoder commandencoder = RenderSystem.getDevice().createCommandEncoder();
        commandencoder.writeToBuffer(msdfBuffer.slice(), msdfData);
        commandencoder.writeToBuffer(glyphBuffer.slice(), glyphData);

        try (RenderPass renderpass = commandencoder.createRenderPass(
                () -> "vexance:msdf",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            int[] scissor = RenderUtil.scissorRect();

            if (scissor != null) {
                renderpass.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
            }

            renderpass.setPipeline(selected);
            renderpass.setVertexBuffer(0, dummyVertexBuffer);
            renderpass.setUniform("MsdfData", msdfBuffer);
            renderpass.setUniform("GlyphData", glyphBuffer);
            renderpass.bindTexture("Sampler0", font.getTextureView(), gpusampler);
            renderpass.draw(0, i * 6);
        }
    }
}
