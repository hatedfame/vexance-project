package wtf.vexance.mixin;

import net.minecraft.scoreboard.Team;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.irc.IrcNames;

@Mixin(Team.class)
public class IrcTeamMixin {
    @Inject(method = "decorateName", at = @At("RETURN"), cancellable = true)
    private void vexance$decorateTeamName(Text name, CallbackInfoReturnable<MutableText> info) {
        MutableText original = info.getReturnValue();

        if (original == null) {
            return;
        }

        String playerName = name == null ? original.getString() : name.getString();
        Text decorated = IrcNames.decorate(original, playerName);

        if (decorated != original) {
            if (decorated instanceof MutableText mutable) {
                info.setReturnValue(mutable);
            } else {
                MutableText output = Text.empty();
                output.append(decorated);
                info.setReturnValue(output);
            }
        }
    }
}
