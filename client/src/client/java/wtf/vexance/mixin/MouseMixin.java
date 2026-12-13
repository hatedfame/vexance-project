package wtf.vexance.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.modules.impl.world.Freecam;
import wtf.vexance.render.hud.MediaPlayerSettings;
import wtf.vexance.render.hud.TargetHudSettings;
import wtf.vexance.render.hud.WatermarkSettings;
import wtf.vexance.render.layout.HudDrag;
import wtf.vexance.render.layout.HudScreens;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void vexance$hudClick(long window, MouseInput input, int action,
        CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.editable(client.currentScreen)) {
            HudDrag.cancel();
            return;
        }

        if (action == 0) {
            HudDrag.release();
            return;
        }

        if (action != 1 || input.button() != 0) {
            return;
        }

        Mouse mouse = (Mouse) (Object) this;
        double x = mouse.getScaledX(client.getWindow());
        double y = mouse.getScaledY(client.getWindow());

        int row = WatermarkSettings.containsRow(x, y);

        if (row >= 0) {
            WatermarkSettings.clickRow(row);
            info.cancel();
            return;
        }

        row = MediaPlayerSettings.containsRow(x, y);

        if (row >= 0) {
            MediaPlayerSettings.clickRow(row);
            info.cancel();
            return;
        }

        row = TargetHudSettings.containsRow(x, y);

        if (row >= 0) {
            TargetHudSettings.clickRow(row);
            info.cancel();
            return;
        }

        if (HudDrag.press(x, y)) {
            info.cancel();
            return;
        }

        if (WatermarkSettings.isOpen() && !WatermarkSettings.within(x, y)) {
            WatermarkSettings.close();
        }

        if (MediaPlayerSettings.isOpen() && !MediaPlayerSettings.within(x, y)) {
            MediaPlayerSettings.close();
        }

        if (TargetHudSettings.isOpen() && !TargetHudSettings.within(x, y)) {
            TargetHudSettings.close();
        }
    }

    @Redirect(method = "updateMouse", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
    private void vexance$freecamLook(ClientPlayerEntity player, double deltaX, double deltaY) {
        if (Freecam.active()) {
            Freecam.onMouseDelta(deltaX, deltaY);
            return;
        }

        player.changeLookDirection(deltaX, deltaY);
    }

    @Inject(method = "onCursorPos", at = @At("TAIL"))
    private void vexance$hudDrag(long window, double cursorX, double cursorY,
        CallbackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!HudScreens.editable(client.currentScreen)) {
            HudDrag.cancel();
            return;
        }

        Mouse mouse = (Mouse) (Object) this;
        HudDrag.move(mouse.getScaledX(client.getWindow()), mouse.getScaledY(client.getWindow()));
    }
}
