package wtf.vexance.combat.neuro;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import wtf.vexance.combat.Rotation;

public final class NeuroPilot {
    private static final float samplingTemperature = 0.9F;
    private static final float maxYawStep = 45.0F;
    private static final float maxPitchStep = 25.0F;
    private static final float maxTicksSinceAttack = 20.0F;
    private static final int transitionTicks = 5;
    private static final float transitionFloor = 0.35F;

    private final NeuroTargetTracker tracker = new NeuroTargetTracker();
    private NeuroModel model;
    private float[] hiddenState;
    private int targetId = Integer.MIN_VALUE;
    private int transition;
    private float ticksSinceAttack = maxTicksSinceAttack;

    public void onAttack() {
        this.ticksSinceAttack = 0.0F;
    }

    public void reset() {
        this.model = null;
        this.hiddenState = null;
        this.targetId = Integer.MIN_VALUE;
        this.transition = 0;
        this.ticksSinceAttack = maxTicksSinceAttack;
        this.tracker.reset();
    }

    public boolean computeStep(NeuroModel model, LivingEntity target, float yaw, float pitch,
        float[] step) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (model == null || target == null || client.player == null) {
            resetStep(step);
            return false;
        }

        if (this.model != model || this.targetId != target.getId()) {
            this.model = model;
            this.hiddenState = model.newHiddenState();
            this.targetId = target.getId();
            this.transition = 0;
            this.tracker.reset();
        }

        NeuroSnapshot snapshot = this.tracker.sample(client.player, target, yaw, pitch,
            this.ticksSinceAttack);
        float[] output = model.forward(NeuroFeatures.build(snapshot), this.hiddenState);
        if (!allFinite(output)) {
            resetStep(step);
            return false;
        }

        float moveYaw = 0.0F;
        float movePitch = 0.0F;
        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (random.nextFloat() < model.movementProbability(output)) {
            int component = model.sampleComponent(output, samplingTemperature, random.nextFloat());
            float yawSigma = model.componentYawSigma(output, component, samplingTemperature);
            float pitchSigma = model.componentPitchSigma(output, component, samplingTemperature);
            moveYaw = model.componentYawMean(output, component) + randomGaussian() * yawSigma;
            movePitch = model.componentPitchMean(output, component) + randomGaussian() * pitchSigma;
        }

        float ramp = transitionFactor();
        this.transition = Math.min(transitionTicks, this.transition + 1);
        moveYaw = clampStep(moveYaw * ramp, model.yawLimit(), maxYawStep);
        movePitch = clampStep(movePitch * ramp, model.pitchLimit(), maxPitchStep);

        if (pitch + movePitch > 90.0F) {
            movePitch = 90.0F - pitch;
        } else if (pitch + movePitch < -90.0F) {
            movePitch = -90.0F - pitch;
        }

        float gcd = Rotation.gcd();
        moveYaw = quantizeStep(moveYaw, gcd, snapshot.yawError());
        movePitch = quantizeStep(movePitch, gcd, snapshot.pitchError());

        step[0] = moveYaw;
        step[1] = movePitch;
        this.ticksSinceAttack = Math.min(maxTicksSinceAttack, this.ticksSinceAttack + 1.0F);
        return true;
    }

    private float transitionFactor() {
        if (this.transition >= transitionTicks) {
            return 1.0F;
        }

        float progress = this.transition / (float) transitionTicks;
        return transitionFloor + (1.0F - transitionFloor) * progress;
    }

    private static float clampStep(float step, float modelLimit, float speedLimit) {
        if (!Float.isFinite(step)) {
            return 0.0F;
        }

        float limit = Math.min(modelLimit, speedLimit);
        return MathHelper.clamp(step, -limit, limit);
    }

    private static float quantizeStep(float step, float gcd, float error) {
        if (gcd <= 1.0E-6F || step == 0.0F) {
            return step;
        }

        int steps = Math.round(step / gcd);
        if (steps == 0 && Math.abs(error) >= gcd * 0.5F) {
            steps = step > 0.0F ? 1 : -1;
        }

        return steps * gcd;
    }

    private static boolean allFinite(float[] values) {
        for (float value : values) {
            if (!Float.isFinite(value)) {
                return false;
            }
        }

        return true;
    }

    private static void resetStep(float[] step) {
        step[0] = 0.0F;
        step[1] = 0.0F;
    }

    private static float randomGaussian() {
        return (float) ThreadLocalRandom.current().nextGaussian();
    }
}
