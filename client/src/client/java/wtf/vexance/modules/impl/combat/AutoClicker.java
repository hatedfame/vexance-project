package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

public final class AutoClicker extends Module {
    public static final AutoClicker instance = new AutoClicker();

    public AutoClicker() {
        super(0, "AutoClicker", "Бьёт по цели, пока зажата ЛКМ", 0xE64C, false,
            Setting.slider("Скорость", 1.0F, 20.0F, 1.0F, 8.0F, "CPS"),
            Setting.check("Только игроки", false),
            Setting.check("Не в GUI", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || client.interactionManager == null
            || client.attackCooldown > 0 || !held(client)) {
            return;
        }

        if (settings.get(2).checked && client.currentScreen != null) {
            return;
        }

        if (!(client.crosshairTarget instanceof EntityHitResult result)) {
            return;
        }

        Entity entity = result.getEntity();

        if (!(entity instanceof LivingEntity) || entity == player || entity instanceof FakePlayerEntity
            || settings.get(1).checked && !(entity instanceof PlayerEntity)) {
            return;
        }

        client.interactionManager.attackEntity(player, entity);
        player.swingHand(Hand.MAIN_HAND);
        client.attackCooldown = Math.max(1, Math.round(20.0F / settings.get(0).number));
    }

    private static boolean held(MinecraftClient client) {
        return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT)
            == GLFW.GLFW_PRESS;
    }
}
