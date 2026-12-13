package wtf.vexance.mixin;

import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SplashOverlay.class)
public interface SplashOverlayAccessor {
    @Accessor("progress")
    float vexance$progress();

    @Accessor("progress")
    void vexance$setProgress(float value);

    @Accessor("reloadCompleteTime")
    long vexance$reloadCompleteTime();

    @Accessor("reload")
    ResourceReload vexance$reload();
}
