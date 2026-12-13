package wtf.vexance.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import wtf.vexance.combat.rotation.RotationManager;

public final class ReallyWorld2 {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private static LivingEntity target;
    private static float velocityYaw;
    private static float velocityPitch;
    private static float initialDelta;
    private static float tremorYaw;
    private static float tremorPitch;
    private static float aimOffsetX;
    private static float aimOffsetY;
    private static long nextAimShift;
    private static float lastYaw = Float.NaN;
    private static float lastPitch = Float.NaN;

    private ReallyWorld2() {
    }

    public static void update(LivingEntity entity, boolean canAttack) {
        RotationManager rm = RotationManager.get();
        if (mc.player == null || entity == null) {
            return;
        }
        if (entity != target) {
            target = entity;
            velocityYaw = 0.0F;
            velocityPitch = 0.0F;
            initialDelta = 0.0F;
            nextAimShift = 0L;
        }
        if (Float.isNaN(lastYaw)) {
            lastYaw = rm.getYaw();
            lastPitch = rm.getPitch();
        }
        var velocity = entity.getVelocity();
        double lead = 0.6D;
        var box = entity.getBoundingBox()
            .expand(velocity.x * lead, velocity.y * lead * 0.5D, velocity.z * lead);
        long now = System.currentTimeMillis();
        if (now >= nextAimShift) {
            nextAimShift = now + ThreadLocalRandom.current().nextInt(240, 620);
            float halfWidth = (float) (box.maxX - box.minX) * 0.5F;
            aimOffsetX = random(-halfWidth * 0.4F, halfWidth * 0.4F);
            aimOffsetY = random(0.35F, 0.75F);
        }
        float shrink = canAttack ? 0.6F : 1.0F;
        var aimPoint = new net.minecraft.util.math.Vec3d(
            (box.minX + box.maxX) * 0.5D + aimOffsetX * shrink,
            box.minY + (box.maxY - box.minY) * MathHelper.clamp(shrink, aimOffsetY, 0.6F),
            (box.minZ + box.maxZ) * 0.5D + aimOffsetX * 0.5D * shrink);
        var aim = aimPoint.subtract(mc.player.getEyePos());
        float aimYaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        float aimPitch = MathHelper.clamp(
            (float) -Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))),
            -90.0F, 90.0F);
        float yawDelta = MathHelper.wrapDegrees(aimYaw - lastYaw);
        float pitchDelta = aimPitch - lastPitch;
        float delta = (float) Math.hypot(yawDelta, pitchDelta);
        if (delta > 360.0F) {
            velocityYaw *= 0.6F;
            velocityPitch *= 0.6F;
            return;
        }
        if (delta > initialDelta) {
            initialDelta = Math.max(delta, 1.0F);
        }
        float progress = MathHelper.clamp(1.0F - delta / initialDelta, 0.0F, 1.0F);
        float tremor = 0.5F;
        tremorYaw += (random(-tremor, tremor) - tremorYaw) * 0.35F;
        tremorPitch += (random(-tremor * 0.7F, tremor * 0.7F) - tremorPitch) * 0.35F;
        float arc = (float) Math.sin(Math.PI * progress) * (1.0F - progress);
        float curveYaw = MathHelper.clamp(pitchDelta * arc * 0.3F, -6.0F, 6.0F);
        float curvePitch = MathHelper.clamp(-Math.abs(yawDelta) * arc * 0.12F, -6.0F, 6.0F);
        float desiredYaw = Math.min(Math.abs(yawDelta) * 0.5F, 40.0F);
        float desiredPitch = Math.min(Math.abs(pitchDelta) * 0.45F, 14.0F);
        velocityYaw += (desiredYaw - velocityYaw) * 0.5F;
        velocityPitch += (desiredPitch - velocityPitch) * 0.5F;
        float noise = random(0.85F, 1.15F);
        if (ThreadLocalRandom.current().nextInt(100) < 6) {
            noise *= 0.3F;
        }
        float wantYaw = aimYaw + curveYaw + tremorYaw;
        float wantPitch = MathHelper.clamp(aimPitch + curvePitch + tremorPitch, -90.0F, 90.0F);
        float stepYaw = MathHelper.clamp(MathHelper.wrapDegrees(wantYaw - lastYaw),
            -velocityYaw * noise, velocityYaw * noise);
        float stepPitch = MathHelper.clamp(wantPitch - lastPitch,
            -velocityPitch * noise, velocityPitch * noise);
        lastYaw = Rotation.applyGCD(lastYaw + stepYaw, lastYaw);
        lastPitch = Rotation.applyGCD(
            MathHelper.clamp(lastPitch + stepPitch, -90.0F, 90.0F), lastPitch);
        rm.set(lastYaw, lastPitch);
    }

    public static void reset() {
        target = null;
        velocityYaw = 0.0F;
        velocityPitch = 0.0F;
        initialDelta = 0.0F;
        tremorYaw = 0.0F;
        tremorPitch = 0.0F;
        nextAimShift = 0L;
        lastYaw = Float.NaN;
        lastPitch = Float.NaN;
    }

    private static float random(float min, float max) {
        return min + ThreadLocalRandom.current().nextFloat() * (max - min);
    }
}
