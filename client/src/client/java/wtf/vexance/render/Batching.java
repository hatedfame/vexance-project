package wtf.vexance.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import org.lwjgl.system.MemoryUtil;
import wtf.vexance.render.msdf.MsdfFont;

public final class Batching {
    private static final int modeRect = 0;
    private static final int modeText = 1;
    private static final int modeImage = 2;
    private static final int slotSize = 256;
    private static final int glyphSlotSize = 4096;
    private static final int imageSlotSize = 256;
    private static final int maxQuadsPerPass = 64;
    private static final int maxOps = 4096;

    private static final List<Op> ops = new ArrayList<>();
    private static ByteBuffer scratch = MemoryUtil.memAlloc(1 << 20);
    private static int scratchCursor;

    private static int dataCursor;
    private static int glyphCursor;
    private static int imageCursor;

    private static final class Op {
        int mode;
        RenderPipeline pipeline;
        GpuBuffer vertexBuffer;
        GpuBuffer uniformBuffer;
        GpuBuffer glyphBuffer;
        GpuTextureView texture;
        GpuSampler sampler;
        MsdfFont font;
        int off;
        int len;
        int glyphOff;
        int glyphLen;
        int glyphCount;
        int bindOffset;
        int glyphBind;
        int scissorX = -1;
        int scissorY = -1;
        int scissorW = -1;
        int scissorH = -1;
    }

    private Batching() {
    }

    public static void rect(RenderPipeline pipeline, GpuBuffer vertexBuffer, GpuBuffer uniformBuffer,
        ByteBuffer payload, int[] scissor) {
        if (pipeline == null || uniformBuffer == null) {
            return;
        }

        if (ops.size() >= maxOps) {
            drain();
        }

        Op op = new Op();
        op.mode = modeRect;
        op.pipeline = pipeline;
        op.vertexBuffer = vertexBuffer;
        op.uniformBuffer = uniformBuffer;
        op.len = payload.remaining();
        op.off = store(payload);
        applyScissor(op, scissor);
        ops.add(op);
    }

    public static void text(RenderPipeline pipeline, GpuBuffer vertexBuffer, GpuBuffer dataBuffer,
        GpuBuffer glyphBuffer, MsdfFont font, ByteBuffer data, ByteBuffer glyphs, int glyphCount,
        int[] scissor) {
        if (pipeline == null || font == null || glyphCount <= 0) {
            return;
        }

        if (ops.size() >= maxOps) {
            drain();
        }

        Op op = new Op();
        op.mode = modeText;
        op.pipeline = pipeline;
        op.vertexBuffer = vertexBuffer;
        op.uniformBuffer = dataBuffer;
        op.glyphBuffer = glyphBuffer;
        op.font = font;
        op.len = data.remaining();
        op.off = store(data);
        op.glyphLen = glyphs.remaining();
        op.glyphOff = store(glyphs);
        op.glyphCount = glyphCount;
        applyScissor(op, scissor);
        ops.add(op);
    }

    public static void image(RenderPipeline pipeline, GpuBuffer vertexBuffer, GpuBuffer uniformBuffer,
        GpuTextureView texture, GpuSampler sampler, ByteBuffer data, int[] scissor) {
        if (pipeline == null || uniformBuffer == null || texture == null) {
            return;
        }

        if (ops.size() >= maxOps) {
            drain();
        }

        Op op = new Op();
        op.mode = modeImage;
        op.pipeline = pipeline;
        op.vertexBuffer = vertexBuffer;
        op.uniformBuffer = uniformBuffer;
        op.texture = texture;
        op.sampler = sampler;
        op.len = data.remaining();
        op.off = store(data);
        applyScissor(op, scissor);
        ops.add(op);
    }

    public static void drain() {
        if (ops.isEmpty()) {
            return;
        }

        int size = ops.size();
        Framebuffer framebuffer = MinecraftClient.getInstance().getFramebuffer();

        if (framebuffer != null && framebuffer.getColorAttachmentView() != null) {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuSampler sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
            int i = 0;

            while (i < size) {
                Op first = ops.get(i);
                int last = i + 1;

                while (last < size && sameGroup(first, ops.get(last))) {
                    last++;
                }

                if (first.mode == modeRect) {
                    runRects(encoder, framebuffer, ops, i, last);
                } else if (first.mode == modeText) {
                    runText(encoder, framebuffer, sampler, ops, i, last);
                } else {
                    runImages(encoder, framebuffer, ops, i, last);
                }

                i = last;
            }
        }

        ops.clear();
        scratchCursor = 0;
    }

    private static void runRects(CommandEncoder encoder, Framebuffer framebuffer, List<Op> group,
        int from, int to) {
        for (int i = from; i < to; i += maxQuadsPerPass) {
            runRectPass(encoder, framebuffer, group, i, Math.min(to, i + maxQuadsPerPass));
        }
    }

    private static void runRectPass(CommandEncoder encoder, Framebuffer framebuffer, List<Op> group,
        int from, int to) {
        Op first = group.get(from);
        int count = to - from;
        int bytes = count * slotSize;

        if (dataCursor + bytes > (int) first.uniformBuffer.size()) {
            dataCursor = 0;
        }

        encoder.writeToBuffer(first.uniformBuffer.slice((long) dataCursor, bytes),
            scratchView(first.off, bytes));

        int base = dataCursor;
        dataCursor += bytes;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:rect",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            enableScissor(pass, first);
            pass.setPipeline(first.pipeline);
            pass.setVertexBuffer(0, first.vertexBuffer);

            for (int k = from; k < to; k++) {
                Op op = group.get(k);
                pass.setUniform("Uniforms", first.uniformBuffer.slice((long) base + (k - from) * slotSize,
                    slotSize));
                pass.draw(0, 6);
            }
        }
    }

    private static void runText(CommandEncoder encoder, Framebuffer framebuffer, GpuSampler sampler,
        List<Op> group, int from, int to) {
        int i = from;

        while (i < to) {
            int limit = Math.min(to, i + maxQuadsPerPass);
            runTextPass(encoder, framebuffer, sampler, group, i, limit);
            i = limit;
        }
    }

    private static void runTextPass(CommandEncoder encoder, Framebuffer framebuffer, GpuSampler sampler,
        List<Op> group, int from, int to) {
        Op first = group.get(from);
        int count = to - from;
        int dataBytes = count * slotSize;
        int glyphBytes = count * glyphSlotSize;

        if (dataCursor + dataBytes > (int) first.uniformBuffer.size()) {
            dataCursor = 0;
        }

        if (glyphCursor + glyphBytes > (int) first.glyphBuffer.size()) {
            glyphCursor = 0;
        }

        int dataAt = dataCursor;
        int glyphAt = glyphCursor;

        for (int k = from; k < to; k++) {
            Op op = group.get(k);
            encoder.writeToBuffer(first.uniformBuffer.slice((long) dataAt, slotSize),
                scratchView(op.off, op.len));
            encoder.writeToBuffer(op.glyphBuffer.slice((long) glyphAt, glyphSlotSize),
                scratchView(op.glyphOff, op.glyphLen));
            op.bindOffset = dataAt;
            op.glyphBind = glyphAt;
            dataAt += slotSize;
            glyphAt += glyphSlotSize;
        }

        dataCursor = dataAt;
        glyphCursor = glyphAt;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:msdf",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            enableScissor(pass, first);
            pass.setPipeline(first.pipeline);
            pass.setVertexBuffer(0, first.vertexBuffer);
            pass.bindTexture("Sampler0", first.font.getTextureView(), sampler);

            for (int k = from; k < to; k++) {
                Op op = group.get(k);
                pass.setUniform("MsdfData", op.uniformBuffer.slice((long) op.bindOffset, slotSize));
                pass.setUniform("GlyphData", op.glyphBuffer.slice((long) op.glyphBind, glyphSlotSize));
                pass.draw(0, op.glyphCount * 6);
            }
        }
    }

    private static void runImages(CommandEncoder encoder, Framebuffer framebuffer,
        List<Op> group, int from, int to) {
        int i = from;

        while (i < to) {
            int limit = Math.min(to, i + maxQuadsPerPass);
            runImagePass(encoder, framebuffer, group, i, limit);
            i = limit;
        }
    }

    private static void runImagePass(CommandEncoder encoder, Framebuffer framebuffer,
        List<Op> group, int from, int to) {
        Op first = group.get(from);
        int count = to - from;
        int bytes = count * imageSlotSize;

        if (imageCursor + bytes > (int) first.uniformBuffer.size()) {
            imageCursor = 0;
        }

        int base = imageCursor;

        for (int k = from; k < to; k++) {
            Op op = group.get(k);
            encoder.writeToBuffer(
                first.uniformBuffer.slice((long) base + (long) (k - from) * imageSlotSize, op.len),
                scratchView(op.off, op.len));
        }

        imageCursor += bytes;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "vexance:image",
                framebuffer.getColorAttachmentView(),
                OptionalInt.empty(),
                framebuffer.getDepthAttachmentView(),
                OptionalDouble.empty())) {
            enableScissor(pass, first);
            pass.setPipeline(first.pipeline);
            pass.setVertexBuffer(0, first.vertexBuffer);

            for (int k = from; k < to; k++) {
                Op op = group.get(k);
                pass.setUniform("ImageData",
                    first.uniformBuffer.slice(
                        (long) base + (long) (k - from) * imageSlotSize, op.len));
                pass.bindTexture("Sampler0", op.texture, op.sampler);
                pass.draw(0, 6);
            }
        }
    }

    private static void applyScissor(Op op, int[] scissor) {
        if (scissor != null && scissor.length == 4 && scissor[2] > 0 && scissor[3] > 0) {
            op.scissorX = scissor[0];
            op.scissorY = scissor[1];
            op.scissorW = scissor[2];
            op.scissorH = scissor[3];
        }
    }

    private static void enableScissor(RenderPass pass, Op op) {
        if (op.scissorX >= 0) {
            pass.enableScissor(op.scissorX, op.scissorY, op.scissorW, op.scissorH);
        }
    }

    private static int store(ByteBuffer payload) {
        int count = payload.remaining();

        if (scratchCursor + count > scratch.capacity()) {
            int capacity = scratch.capacity();

            while (scratchCursor + count > capacity) {
                capacity *= 2;
            }

            ByteBuffer grown = MemoryUtil.memAlloc(Math.min(capacity, 32 << 20));
            ByteBuffer view = grown.duplicate().position(0).limit(scratchCursor);
            scratch.position(0).limit(scratchCursor);
            view.put(scratch);
            scratch.position(0).limit(scratch.capacity());
            MemoryUtil.memFree(scratch);
            scratch = grown;
        }

        int off = scratchCursor;
        scratch.duplicate().position(off).limit(off + count).put(payload.duplicate());
        scratchCursor += count;
        return off;
    }

    private static ByteBuffer scratchView(int off, int len) {
        return scratch.duplicate().position(off).limit(off + len);
    }

    private static boolean sameGroup(Op a, Op b) {
        if (a.mode != b.mode || a.pipeline != b.pipeline
            || a.uniformBuffer != b.uniformBuffer || a.scissorX != b.scissorX
            || a.scissorY != b.scissorY || a.scissorW != b.scissorW
            || a.scissorH != b.scissorH) {
            return false;
        }

        return a.mode == modeImage || a.font == b.font;
    }
}
