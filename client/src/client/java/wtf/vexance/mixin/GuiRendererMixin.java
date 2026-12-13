package wtf.vexance.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screen.Screen;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.blur.KawasePipeline;
import wtf.vexance.render.hud.HotBar;
import wtf.vexance.render.hud.VanillaItemHud;
import wtf.vexance.render.layout.HudLayout;
import wtf.vexance.render.layout.HudScreens;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;

@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void vexance$queueHudItems(GpuBufferSlice slice, CallbackInfo info) {
        if (!KawasePipeline.captured()) {
            KawasePipeline.captureIfRequested(MinecraftClient.getInstance());
        }

        GuiRenderState state = ((GuiRendererAccessor) this).state();
        Screen screen = MinecraftClient.getInstance().currentScreen;

        if (screen instanceof ClickGuiModernScreen clickGui) {
            clickGui.queueVanillaItems(state);
        } else if (!customScreen()) {
            VanillaItemHud.prepare(state);
        }
    }

    @Inject(method = "renderPreparedDraws", at = @At("HEAD"))
    private void vexance$drawHudBackdrop(GpuBufferSlice slice, CallbackInfo info) {
        Screen screen = MinecraftClient.getInstance().currentScreen;
        Matrix4f matrix = RenderUtil.projection();
        boolean underScreen = HudScreens.underScreen(screen);
        boolean earlyHud = HudScreens.takeEarlyHud();

        if (!earlyHud && ((underScreen && HudScreens.hotbar(screen)) || !customScreen())) {
            RenderUtil.hudLayer = true;
            HotBar.renderBackdrop(matrix);
            RenderUtil.hudLayer = false;
        }

        if (underScreen && !earlyHud) {
            HudScreens.renderHud(matrix);
        }

        RenderUtil.flush(!earlyHud);
    }

    @Inject(method = "renderPreparedDraws", at = @At("RETURN"))
    private void vexance$renderPreparedDraws(GpuBufferSlice slice, CallbackInfo info) {
        if (HudScreens.underScreen(MinecraftClient.getInstance().currentScreen)) {
            RenderUtil.flush(false);
            HudLayout.flush();
            return;
        }

        if (customScreen()) {
            RenderUtil.flush(false);
            return;
        }

        HudScreens.renderHud(RenderUtil.projection());
        RenderUtil.flush(false);
        HudLayout.flush();
    }

    private boolean customScreen() {
        Screen screen = MinecraftClient.getInstance().currentScreen;
        return screen != null && !(screen instanceof ChatScreen)
            && !(screen instanceof ClickGuiScreenOld)
            && !(screen instanceof ClickGuiModernScreen);
    }
}
