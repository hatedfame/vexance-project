package wtf.vexance.modules.impl.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.world.FakePlayerEntity;

public final class AutoClicker extends Module {
    public static final AutoClicker instance = new AutoClicker();

    private int useCooldown;

    public AutoClicker() {
        super(0, "AutoClicker", "Автоклик ЛКМ и ПКМ со случайным CPS", 0xE64C, false,
            Setting.range("CPS", 1.0F, 20.0F, 1.0F, 8.0F, 12.0F, "CPS"),
            Setting.check("Только игроки", false),
            Setting.check("Не в GUI", true),
            Setting.check("ПКМ", false));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (useCooldown > 0) {
            useCooldown--;
        }

        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || client.interactionManager == null) {
            return;
        }

        if (settings.get(2).checked && client.currentScreen != null) {
            return;
        }

        if (mouseHeld(client, GLFW.GLFW_MOUSE_BUTTON_LEFT)) {
            leftClick(client, player);
        } else if (settings.get(3).checked
            && mouseHeld(client, GLFW.GLFW_MOUSE_BUTTON_RIGHT) && useCooldown <= 0) {
            useRightClick(client, player);
            useCooldown = randomIntervalTicks();
        }
    }

    private void leftClick(MinecraftClient client, ClientPlayerEntity player) {
        if (client.attackCooldown > 0) {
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
        client.attackCooldown = randomIntervalTicks();
    }

    private void useRightClick(MinecraftClient client, ClientPlayerEntity player) {
        if (client.crosshairTarget instanceof EntityHitResult result) {
            client.interactionManager.interactEntity(player, result.getEntity(), Hand.MAIN_HAND);
        } else if (client.crosshairTarget instanceof BlockHitResult result) {
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, result);
        } else {
            client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        }

        player.swingHand(Hand.MAIN_HAND);
    }

    private int randomIntervalTicks() {
        float minCps = settings.get(0).low;
        float maxCps = settings.get(0).high;
        float cps = minCps + ThreadLocalRandom.current().nextFloat() * (maxCps - minCps);
        return Math.max(1, Math.round(20.0F / cps));
    }

    private static boolean mouseHeld(MinecraftClient client, int button) {
        return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
    }
}
