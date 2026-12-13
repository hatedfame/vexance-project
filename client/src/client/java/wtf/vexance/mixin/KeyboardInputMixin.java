package wtf.vexance.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.combat.AutoTotem;
import wtf.vexance.modules.impl.world.Freecam;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void vexance$freezeMovement(CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.player.input != (Object) this) {
            return;
        }

        if (AutoTotem.movementFrozen() || Freecam.movementFrozen()) {
            InputAccessor accessor = (InputAccessor) (Object) this;
            accessor.setPlayerInput(PlayerInput.DEFAULT);
            accessor.setMovementVector(Vec2f.ZERO);
        }
    }
}
