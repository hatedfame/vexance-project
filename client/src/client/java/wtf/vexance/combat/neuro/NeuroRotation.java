package wtf.vexance.combat.neuro;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.impl.combat.NeuroAura;

public final class NeuroRotation {
    public static final double maxAimDistance = 5.0D;

    private static final NeuroRotation instance = new NeuroRotation();

    private final NeuroPilot pilot = new NeuroPilot();
    private final float[] step = new float[2];
    private NeuroModel currentModel;
    private int aimedTargetId = Integer.MIN_VALUE;

    private NeuroRotation() {
    }

    public static NeuroRotation get() {
        return instance;
    }

    public void rotate(LivingEntity target) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || target == null) {
            reset();
            return;
        }

        NeuroModel model = Neuro.activeModel();
        if (model == null) {
            reset();
            return;
        }

        if (model != this.currentModel || target.getId() != this.aimedTargetId) {
            this.pilot.reset();
            this.currentModel = model;
            this.aimedTargetId = target.getId();
        }

        Vec3d eye = client.player.getEyePos();
        if (NeuroTargetTracker.distanceToBox(eye, target.getBoundingBox()) > maxAimDistance) {
            reset();
            return;
        }

        RotationManager manager = RotationManager.get();
        manager.setVisible(NeuroAura.cameraVisible());

        if (!this.pilot.computeStep(model, target, manager.getYaw(), manager.getPitch(), this.step)) {
            return;
        }

        if (this.step[0] == 0.0F && this.step[1] == 0.0F) {
            return;
        }

        manager.set(manager.getYaw() + this.step[0],
            MathHelper.clamp(manager.getPitch() + this.step[1], -90.0F, 90.0F));
    }

    public void updateAttackPlan(boolean hasTarget) {
    }

    public void reportBlockedAttack() {
    }

    public void onAttackPerformed() {
        this.pilot.onAttack();
    }

    public boolean isAttackPlanReady() {
        return false;
    }

    public boolean isAttackTimingActive() {
        return false;
    }

    public void reset() {
        this.pilot.reset();
        this.currentModel = null;
        this.aimedTargetId = Integer.MIN_VALUE;
        this.step[0] = 0.0F;
        this.step[1] = 0.0F;
    }
}
