package wtf.vexance.effects.kill;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public interface KillVisual {
    long startNanos();

    long durationNanos();

    void update(MinecraftClient client, float age);

    void render(WorldRenderContext context, MinecraftClient client, Vec3d cameraPos,
        Quaternionf cameraRotation, float age);

    void dispose(MinecraftClient client);
}
