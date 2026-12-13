package wtf.vexance.ui.vanilla;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.Batching;
import wtf.vexance.render.PipelineGuard;

public final class MenuAbstractPipeline {
    private static final int uniformSize = 64;

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer uniformData;
    private static boolean initialized;

    private MenuAbstractPipeline() {
    }

    public static void draw(float alpha, int variant, int accentColor, int baseColor,
        float aspect, float cursorX, float cursorY) {
        if (alpha <= 0.004F || !init()) {
            return;
        }

        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();

        if (framebuffer == null) {
            return;
        }

        float time = (System.nanoTime() / 1.0E9F) % 3600.0F;
        uniformData.clear();
        uniformData.putFloat(time).putFloat(variant).putFloat(alpha).putFloat(aspect);
        uniformData.putFloat(channel(accentColor, 16)).putFloat(channel(accentColor, 8))
            .putFloat(channel(accentColor, 0)).putFloat(1.0F);
        uniformData.putFloat(channel(baseColor, 16)).putFloat(channel(baseColor, 8))
            .putFloat(channel(baseColor, 0)).putFloat(0.0F);
        uniformData.putFloat(cursorX).putFloat(cursorY).putFloat(1.0F).putFloat(0.0F);
        uniformData.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Batching.drain();
        encoder.writeToBuffer(uniformBuffer.slice(), uniformData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:menu_abstract",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            pass.setUniform("MenuData", uniformBuffer);
            pass.draw(0, 6);
        }
    }

    private static float channel(int color, int shift) {
        return (color >> shift & 0xFF) / 255.0F;
    }

    private static boolean init() {
        if (initialized) {
            return pipeline != null;
        }

        try {
            RenderPipeline candidate = RenderPipeline.builder()
                .withLocation(Identifier.of("vexance", "pipeline/menu_abstract"))
                .withVertexShader(Identifier.of("vexance", "menu/abstract/vertex"))
                .withFragmentShader(Identifier.of("vexance", "menu/abstract/fragment"))
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.DrawMode.TRIANGLES)
                .withUniform("MenuData", UniformType.UNIFORM_BUFFER)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withCull(false)
                .build();

            if (!PipelineGuard.valid(candidate)) {
                pipeline = null;
                return false;
            }

            pipeline = candidate;
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:menu_abstract_uniform",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
            dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "vexance:menu_abstract_vertex", GpuBuffer.USAGE_VERTEX,
                MemoryUtil.memAlloc(4).putInt(0).flip());
            uniformData = MemoryUtil.memAlloc(uniformSize);
            initialized = true;
        } catch (Exception exception) {
            pipeline = null;
        }

        return pipeline != null;
    }
}
