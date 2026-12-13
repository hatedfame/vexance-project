package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Accessor("world")
    void setBotWorld(ClientWorld world);

    @Accessor("player")
    void setBotPlayer(ClientPlayerEntity player);

    @Accessor("interactionManager")
    void setBotInteractionManager(ClientPlayerInteractionManager interactionManager);
}
