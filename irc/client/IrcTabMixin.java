package wtf.vexance.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.config.HudConfig;
import wtf.vexance.irc.IrcNames;
import wtf.vexance.modules.impl.world.FakePlayer;
import wtf.vexance.ui.Modules;

@Mixin(PlayerListHud.class)
public class IrcTabMixin {
    @Inject(method = "collectPlayerEntries", at = @At("RETURN"), cancellable = true)
    private void vexance$addFakePlayer(CallbackInfoReturnable<List<PlayerListEntry>> info) {
        if (!(Modules.fakePlayer instanceof FakePlayer fakePlayer)) {
            return;
        }

        PlayerListEntry extra = fakePlayer.getTabListEntry();

        if (extra == null) {
            return;
        }

        List<PlayerListEntry> output = new ArrayList<>(info.getReturnValue());
        output.removeIf(entry -> entry.getProfile() != null
            && extra.getProfile() != null
            && entry.getProfile().id().equals(extra.getProfile().id()));
        output.add(extra);
        info.setReturnValue(output);
    }

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void vexance$decorateTabName(PlayerListEntry entry,
        CallbackInfoReturnable<Text> info) {
        Text original = info.getReturnValue();

        if (original == null || entry == null || entry.getProfile() == null) {
            return;
        }

        String playerName = entry.getProfile().name();
        boolean fakePlayer = Modules.fakePlayer instanceof FakePlayer fake
            && fake.isTabListEntry(entry);
        Text decorated = fakePlayer ? IrcNames.decorateFakePlayer(original, playerName)
            : IrcNames.decorate(original, playerName);

        if (decorated != original) {
            info.setReturnValue(decorated);
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void vexance$customTab(DrawContext context, int width, Scoreboard scoreboard,
        ScoreboardObjective objective, CallbackInfo info) {
        if (HudConfig.hudEnabled) {
            info.cancel();
        }
    }
}
