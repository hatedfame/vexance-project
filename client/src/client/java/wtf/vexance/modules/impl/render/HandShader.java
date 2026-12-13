package wtf.vexance.modules.impl.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.world.GameMode;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.handfx.HandAnchors;
import wtf.vexance.render.handfx.HandFxPipeline;

public final class HandShader extends Module {
    public HandShader() {
        super(5, "HandShader", "Шейдер на руках и предмете в руке", 0xE5A3, false,
            Setting.slider("Сила", 0.0F, 4.0F, 0.1F, 1.2F, null),
            Setting.slider("Прозрачность", 0.0F, 100.0F, 1.0F, 100.0F, "%"),
            Setting.slider("Заливка", 0.0F, 100.0F, 1.0F, 0.0F, "%"),
            Setting.choice("Стиль", "Огонь", "Огонь", "Космос", "Плазма", "Иней"),
            Setting.color("Цвет", 0xFFFF6A00));
    }

    public void drawAfterHand() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || client.world == null || client.player == null
            || !client.options.getPerspective().isFirstPerson()
            || client.options.hudHidden
            || client.interactionManager == null
            || client.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR) {
            return;
        }

        if (HandAnchors.count() == 0) {
            HandAnchors.addFallback(client);
        }

        float time = (System.nanoTime() / 1.0E9F) % 1000.0F;
        float aspect = (float) client.getWindow().getFramebufferWidth()
            / Math.max(1, client.getWindow().getFramebufferHeight());
        HandFxPipeline.draw(time, settings.get(0).number, settings.get(1).number / 100.0F,
            settings.get(2).number / 100.0F, styleIndex(), settings.get(4).color, aspect,
            client.gameRenderer.getFarPlaneDistance());
    }

    private int styleIndex() {
        Setting style = settings.get(3);
        int index = style.options.length == 0 ? -1
            : java.util.Arrays.asList(style.options).indexOf(style.selected.get(0));
        return Math.max(0, index);
    }
}
