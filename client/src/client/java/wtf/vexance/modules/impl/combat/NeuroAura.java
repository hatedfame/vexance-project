package wtf.vexance.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import wtf.vexance.combat.neuro.Neuro;
import wtf.vexance.combat.neuro.NeuroRotation;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.NeuroAuraScreen;

public final class NeuroAura extends Module {
    public static final NeuroAura instance = new NeuroAura();

    private static final int icon = 0xE64C;
    private static final int cameraSetting = 0;

    private Screen openScreen;

    private NeuroAura() {
        super(0, "NeuroAura", "ИИ-ротация, обученная на твоём пвп", icon, false,
            Setting.check("Крутить камеру", false));
    }

    @Override
    public void preTick(MinecraftClient client) {
        Neuro.onTick(client);
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (enabled) {
            RotationManager.get().setVisible(cameraVisible());

            if (openScreen == null) {
                openScreen = new NeuroAuraScreen();
                client.setScreen(openScreen);
            } else if (client.currentScreen != openScreen) {
                enabled = false;
                openScreen = null;
                reset();
            }
        } else if (openScreen != null) {
            openScreen = null;
            reset();
        }
    }

    @Override
    public void onAttack(Entity entity) {
        if (entity instanceof LivingEntity living) {
            Neuro.onAttack(living);
        }
    }

    public static void setVisible(boolean value) {
        RotationManager.get().setVisible(value && cameraVisible());
    }

    public static boolean cameraVisible() {
        return instance.settings.get(cameraSetting).checked;
    }

    public static void reset() {
        NeuroRotation.get().reset();
    }

    public static void step(LivingEntity target) {
        NeuroRotation.get().rotate(target);
    }

    public static void updateAttackPlan(boolean hasTarget) {
        NeuroRotation.get().updateAttackPlan(hasTarget);
    }

    public static boolean isAttackPlanReady() {
        return NeuroRotation.get().isAttackPlanReady();
    }

    public static boolean isAttackTimingActive() {
        return NeuroRotation.get().isAttackTimingActive();
    }

    public static void reportBlockedAttack(String reason) {
        NeuroRotation.get().reportBlockedAttack();
    }

    public static void onAttackPerformed() {
        NeuroRotation.get().onAttackPerformed();
    }
}
