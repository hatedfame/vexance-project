package wtf.vexance.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wtf.vexance.irc.IrcNames;
import wtf.vexance.modules.impl.player.FakeDonate;
import wtf.vexance.modules.impl.world.FakePlayer;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.ui.Modules;

@Mixin(PlayerListHud.class)
public class IrcTabMixin {
    private static final float tabLogoSize = 12.0F;
    private static final float tabLogoLighten = 0.45F;
    private static final float tabLogoShadowOffset = 1.0F;
    private static final int tabLogoShadowAlpha = 170;
    private static final float tabTextCenterOffset = 4.5F;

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
        Text fakeDonateText = original;
        if (Modules.fakeDonate instanceof FakeDonate fakeDonate) {
            fakeDonateText = fakeDonate.tabName(entry, original);
        }

        boolean fakePlayer = Modules.fakePlayer instanceof FakePlayer fake
            && fake.isTabListEntry(entry);
        Text decorated = fakePlayer ? IrcNames.decorateFakePlayer(fakeDonateText, playerName)
            : IrcNames.decorateTab(fakeDonateText, playerName);

        if (decorated != original) {
            info.setReturnValue(decorated);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"))
    private void vexance$tabName(DrawContext context, TextRenderer renderer, Text text, int x,
        int y, int color) {
        if (!IrcNames.hasLogo(text)) {
            context.drawTextWithShadow(renderer, text, x, y, color);
            return;
        }

        int slotWidth = IrcNames.logoSlotWidth(renderer);
        context.drawTextWithShadow(renderer, IrcNames.withoutLogo(text), x + slotWidth, y, color);
        float centerX = x + slotWidth / 2.0F;
        float centerY = y + tabTextCenterOffset;
        RenderUtil.submit(() -> {
            MsdfFont logoFont = Msdf.font("logo");

            if (logoFont != null && logoFont.isLoaded()) {
                int logoColor = Ui.mix(Theme.accent(), 0xFFFFFFFF, tabLogoLighten);
                Ui.glyph(RenderUtil.projection(), logoFont, IrcNames.logoGlyph,
                    centerX + tabLogoShadowOffset, centerY + tabLogoShadowOffset, tabLogoSize,
                    Ui.withAlpha(0x000000, tabLogoShadowAlpha));
                Ui.glyph(RenderUtil.projection(), logoFont, IrcNames.logoGlyph, centerX, centerY,
                    tabLogoSize, logoColor);
            }
        });
    }
}
