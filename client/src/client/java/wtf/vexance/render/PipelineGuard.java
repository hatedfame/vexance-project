package wtf.vexance.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderSourceGetter;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

public final class PipelineGuard {
    private static final long retryNanos = 250_000_000L;
    private static final ShaderSourceGetter sourceGetter = PipelineGuard::shaderSource;
    private static final Map<String, Long> attempts = new HashMap<>();

    private PipelineGuard() {
    }

    public static boolean valid(RenderPipeline pipeline) {
        if (pipeline == null) {
            return false;
        }

        String location = pipeline.getLocation().toString();
        long now = System.nanoTime();
        Long previous = attempts.get(location);

        if (previous != null && now - previous < retryNanos) {
            return false;
        }

        attempts.put(location, now);
        return RenderSystem.getDevice().precompilePipeline(pipeline, sourceGetter).isValid();
    }

    public static String shaderSource(Identifier id, ShaderType type) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client == null || client.getResourceManager() == null) {
            return null;
        }

        String extension = type == ShaderType.VERTEX ? ".vsh" : ".fsh";
        Identifier sourceId = Identifier.of(id.getNamespace(),
            "shaders/" + id.getPath() + extension);

        try {
            Resource resource = client.getResourceManager().getResource(sourceId).orElse(null);

            if (resource == null) {
                return null;
            }

            try (InputStream input = resource.getInputStream()) {
                return new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception exception) {
            return null;
        }
    }
}
