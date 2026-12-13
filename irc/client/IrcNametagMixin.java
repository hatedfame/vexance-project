package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.irc.IrcNames;

@Mixin(EntityRenderer.class)
public class IrcNametagMixin {
    @Unique
    private Text vexance$originalDisplayName;
    @Unique
    private boolean vexance$changedDisplayName;

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"))
    private void vexance$decorateIrcName(EntityRenderState state, MatrixStack matrices,
        OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo info) {
        vexance$changedDisplayName = false;

        if (!(state instanceof PlayerEntityRenderState playerState)) {
            return;
        }

        if (state.displayName == null) {
            return;
        }

        String playerName = resolvePlayerName(playerState);
        Text original = state.displayName;
        Text decorated = IrcNames.decorate(original, playerName);

        if (decorated != original) {
            vexance$originalDisplayName = original;
            vexance$changedDisplayName = true;
            state.displayName = decorated;
        }
    }

    @Inject(method = "renderLabelIfPresent", at = @At("RETURN"))
    private void vexance$restoreIrcName(EntityRenderState state, MatrixStack matrices,
        OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo info) {
        if (vexance$changedDisplayName) {
            state.displayName = vexance$originalDisplayName;
            vexance$originalDisplayName = null;
            vexance$changedDisplayName = false;
        }
    }

    @Unique
    private static String resolvePlayerName(PlayerEntityRenderState state) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world != null) {
            Entity entity = client.world.getEntityById(state.id);

            if (entity instanceof PlayerEntity player) {
                return player.getGameProfile().name();
            }

            if (entity != null) {
                return entity.getName().getString();
            }
        }

        return "";
    }
}
