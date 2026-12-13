package wtf.vexance.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import wtf.vexance.ui.vanilla.EntryBounds;

@Mixin(targets = "net.minecraft.client.gui.widget.EntryListWidget$Entry")
public abstract class EntryListRowMixin implements EntryBounds {
    @Shadow
    public abstract int getX();

    @Shadow
    public abstract int getY();

    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract int getHeight();

    @Override
    public int vexance$left() {
        return this.getX();
    }

    @Override
    public int vexance$top() {
        return this.getY();
    }

    @Override
    public int vexance$width() {
        return this.getWidth();
    }

    @Override
    public int vexance$height() {
        return this.getHeight();
    }
}
