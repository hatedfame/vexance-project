package wtf.vexance.modules.impl.combat;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class SpookyTimeEngine {
   public static final int SUBSTEPS_PER_TICK = 12;
   public static final double STEP = 1.0 / (20.0 * SUBSTEPS_PER_TICK);

   private static final double GROUND_YAW_MIN = 30.0;
   private static final double GROUND_YAW_MAX = 46.0;
   private static final double GROUND_PITCH_MIN = 4.5;
   private static final double GROUND_PITCH_MAX = 13.5;

   private static final double AIR_YAW_MIN = 18.0;
   private static final double AIR_YAW_MAX = 29.0;
   private static final double AIR_PITCH_MIN = 3.2;
   private static final double AIR_PITCH_MAX = 9.5;

   private static final double CORE_YAW_MIN = 4.5;
   private static final double CORE_YAW_MAX = 12.5;
   private static final double CORE_PITCH_MIN = 1.4;
   private static final double CORE_PITCH_MAX = 4.4;

   private static final double YAW_RAGGED = 5.2;
   private static final double PITCH_RAGGED = 1.9;
   private static final double YAW_JITTER = 0.042;
   private static final double PITCH_JITTER = 0.028;
   private static final double JITTER_MOTION_REF = 2.6;
   private static final double MICRO_MIN = 0.021;
   private static final double MICRO_MAX = 0.046;
   private static final double MICRO_LIMIT = 0.092;

   private static final double YAW_RAMP_STEPS = 24.0;
   private static final double FOV_RADIUS = 38.0;
   private static final double UNIQUE_EPS = 1.0E-4;

   private static final double AIM_BASE_HEIGHT = 0.72;
   private static final double AIM_DRIFT_Y_AMP = 0.065;
   private static final double AIM_DRIFT_XZ_AMP = 0.11;
   private static final double TARGET_VEL_LEAD = 0.20;

   private double rawYaw;
   private double rawPitch;
   private float appliedYaw;
   private float appliedPitch;

   private double yawSpeed;
   private double pitchSpeed;
   private double yawTargetSpeed;
   private double pitchTargetSpeed;
   private double lastYawRoll = Double.NaN;
   private double lastPitchRoll = Double.NaN;
   private double lastYawTickSpeed = Double.NaN;
   private double lastPitchTickSpeed = Double.NaN;

   private double yawResidual;
   private double pitchResidual;
   private int horizontalOnlyTicks;

   private double yawJitter;
   private double yawJitterTarget;
   private double pitchJitter;
   private double jitterMotion;
   private double microYaw;
   private double microPitch;

   private double aimPhaseY;
   private double aimPhaseXZ;
   private double modeElapsed;
   private double yawRampElapsed;
   private long stepCounter;

   private boolean seeded;
   private boolean core;
   private boolean wasCore;
   private boolean locked;
   private boolean wasLocked;
   private boolean onHitbox;
   private boolean wasOnHitbox;

   private double maxDistance = Double.POSITIVE_INFINITY;
   private double mouseSensitivity = 0.5;

   public void setMaxDistance(double maxDistance) {
      this.maxDistance = maxDistance > 0.0 ? maxDistance : Double.POSITIVE_INFINITY;
   }

   public void setMouseSensitivity(double mouseSensitivity) {
      this.mouseSensitivity = clamp(mouseSensitivity, 0.0, 1.0);
   }

   public boolean isSeeded() {
      return this.seeded;
   }

   public boolean isOnHitbox() {
      return this.onHitbox;
   }

   public void seed(float yaw, float pitch) {
      this.reset();
      this.rawYaw = yaw;
      this.rawPitch = clamp(pitch, -90.0, 90.0);
      this.appliedYaw = yaw;
      this.appliedPitch = (float) this.rawPitch;
      this.aimPhaseY = random(0.0, Math.PI * 2.0);
      this.aimPhaseXZ = random(0.0, Math.PI * 2.0);
      this.seeded = true;
   }

   public void reset() {
      this.yawSpeed = this.pitchSpeed = 0.0;
      this.yawTargetSpeed = this.pitchTargetSpeed = 0.0;
      this.lastYawRoll = this.lastPitchRoll = Double.NaN;
      this.lastYawTickSpeed = this.lastPitchTickSpeed = Double.NaN;
      this.yawResidual = this.pitchResidual = 0.0;
      this.horizontalOnlyTicks = 0;
      this.yawJitter = this.yawJitterTarget = this.pitchJitter = this.jitterMotion = 0.0;
      this.microYaw = this.microPitch = 0.0;
      this.modeElapsed = 0.0;
      this.yawRampElapsed = 0.0;
      this.stepCounter = 0L;
      this.seeded = false;
      this.core = this.wasCore = false;
      this.locked = this.wasLocked = false;
      this.onHitbox = this.wasOnHitbox = false;
   }

   public void tickUpdate(Vec3d eye, Box box, Vec3d targetDelta, Vec3d preferredAim, boolean onGround, boolean attackLikely) {
      if (!this.seeded) {
         return;
      }

      for (int i = 0; i < SUBSTEPS_PER_TICK; i++) {
         this.step(eye, box, targetDelta, preferredAim, onGround, attackLikely);
      }

      this.quantizeToMouseStep();
      this.updateVisibility(eye, box);
   }

   private void step(Vec3d eye, Box box, Vec3d targetDelta, Vec3d preferredAim, boolean onGround, boolean attackLikely) {
      this.stepCounter++;
      this.updateVisibility(eye, box);

      if (this.core != this.wasCore || this.locked != this.wasLocked || this.onHitbox != this.wasOnHitbox) {
         this.modeElapsed = 0.0;
         this.yawRampElapsed = 0.0;
         this.wasCore = this.core;
         this.wasLocked = this.locked;
         this.wasOnHitbox = this.onHitbox;
      }
      this.modeElapsed++;
      this.yawRampElapsed++;

      double driftRateScale = this.locked ? 0.45 : 1.0;
      this.aimPhaseY += 0.013 * driftRateScale;
      this.aimPhaseXZ += 0.010 * driftRateScale;

      Vec3d aim = this.computeAimPoint(box, targetDelta, preferredAim, attackLikely);
      Vec3d delta = aim.subtract(eye);

      double horizontal = Math.hypot(delta.x, delta.z);
      double targetYaw = Math.toDegrees(Math.atan2(-delta.x, delta.z));
      double targetPitch = clamp(-Math.toDegrees(Math.atan2(delta.y, horizontal)), -90.0, 90.0);

      double yawDiff = wrapDegrees(targetYaw - this.rawYaw);
      double pitchDiff = targetPitch - this.rawPitch;
      double error = Math.hypot(yawDiff, pitchDiff);

      double curve = easeInOutCubic(Math.min(1.0, error / 45.0));
      boolean offFov = error > FOV_RADIUS;

      boolean newTick = (this.stepCounter % SUBSTEPS_PER_TICK) == 1L;
      if (newTick || Double.isNaN(this.yawTargetSpeed)) {
         this.reroll(onGround);
      }

      double yawMinBase = onGround ? GROUND_YAW_MIN : AIR_YAW_MIN;
      double yawMaxBase = onGround ? GROUND_YAW_MAX : AIR_YAW_MAX;
      double pitchMinBase = onGround ? GROUND_PITCH_MIN : AIR_PITCH_MIN;
      double pitchMaxBase = onGround ? GROUND_PITCH_MAX : AIR_PITCH_MAX;

      if (newTick && !this.locked) {
         double raggedScale = onGround ? 1.0 : 0.55;
         this.yawSpeed += ragged(YAW_RAGGED * raggedScale);
         this.pitchSpeed += ragged(PITCH_RAGGED * raggedScale);
      }

      boolean reacquire = !this.onHitbox && !this.locked;
      double rampDuration = this.locked ? 16.0 : (this.core ? 9.0 : (reacquire ? (onGround ? 7.0 : 11.0) : 36.0));
      double rampFactor = smoothstep(this.modeElapsed / rampDuration);

      double response;
      if (offFov) {
         response = onGround ? 0.34 : 0.22;
      } else if (reacquire) {
         response = (onGround ? 0.20 : 0.14) + (onGround ? 0.18 : 0.12) * rampFactor;
      } else if (this.locked) {
         response = 0.035 + 0.075 * rampFactor;
      } else if (this.core) {
         response = 0.065 + 0.26 * rampFactor;
      } else {
         response = 0.015 + 0.11 * rampFactor;
      }

      double attackBoost = (attackLikely && !this.onHitbox) ? (onGround ? 1.12 : 1.06) : 1.0;
      double speedScale = (0.52 + 0.72 * curve) * attackBoost;

      double minYaw = this.locked ? 1.4 : (this.core ? 2.2 : 2.8);
      double minPitch = this.locked ? 0.45 : 0.75;

      double yawRamp = (this.core || this.locked)
         ? 0.22 + 0.78 * smoothstep(this.yawRampElapsed / YAW_RAMP_STEPS)
         : 1.0;

      double upperYawCap = this.locked ? CORE_YAW_MAX : yawMaxBase;
      double upperPitchCap = this.locked ? CORE_PITCH_MAX : (this.core ? CORE_PITCH_MAX * 1.35 : pitchMaxBase);

      double maxYaw = Math.max(minYaw, Math.min(upperYawCap * 1.25 * speedScale, yawMaxBase) * yawRamp);
      double maxPitch = Math.max(minPitch, Math.min(upperPitchCap * 1.25 * speedScale, pitchMaxBase));

      double offscreenYaw = onGround ? (GROUND_YAW_MAX * 0.94) : (AIR_YAW_MAX * 0.92);
      double yawTarget = offFov
         ? offscreenYaw + (this.yawTargetSpeed - (yawMinBase + yawMaxBase) * 0.5) * 0.25
         : this.yawTargetSpeed * speedScale * yawRamp;

      this.yawSpeed = integrate(this.yawSpeed, yawTarget, minYaw, maxYaw, response);
      this.pitchSpeed = integrate(this.pitchSpeed, this.pitchTargetSpeed * speedScale, minPitch, maxPitch, response);

      if (newTick) {
         if (!offFov) {
            this.yawSpeed = uniqueValue(this.yawSpeed, this.lastYawTickSpeed, minYaw, maxYaw);
         }
         this.pitchSpeed = uniqueValue(this.pitchSpeed, this.lastPitchTickSpeed, minPitch, maxPitch);
         this.lastYawTickSpeed = this.yawSpeed;
         this.lastPitchTickSpeed = this.pitchSpeed;
      }

      double prevYaw = this.rawYaw;
      double prevPitch = this.rawPitch;
      double tickPart = STEP * 20.0;
      double stepScale = (this.locked ? 0.26 : 0.60) + 0.40 * curve;

      double yawStep = this.yawSpeed * tickPart * stepScale;
      double pitchStep = this.pitchSpeed * tickPart * stepScale;

      this.rawYaw += Math.copySign(Math.min(Math.abs(yawDiff), yawStep), yawDiff);
      this.rawPitch = clamp(this.rawPitch + Math.copySign(Math.min(Math.abs(pitchDiff), pitchStep), pitchDiff), -90.0, 90.0);

      double movement = Math.hypot(this.rawYaw - prevYaw, this.rawPitch - prevPitch);
      double motionTarget = clamp(movement / JITTER_MOTION_REF, 0.0, 1.0);
      this.jitterMotion += (motionTarget - this.jitterMotion) * (motionTarget > this.jitterMotion ? 0.07 : 0.30);

      this.yawJitterTarget = random(-YAW_JITTER, YAW_JITTER);
      this.yawJitter += (this.yawJitterTarget - this.yawJitter) * 0.45;
      this.pitchJitter = random(-PITCH_JITTER, PITCH_JITTER);

      if (movement > 1.0E-4) {
         this.microYaw = microStep(this.microYaw);
         this.microPitch = microStep(this.microPitch);
      }
   }

   private Vec3d computeAimPoint(Box box, Vec3d targetDelta, Vec3d preferredAim, boolean attackLikely) {
      double height = box.maxY - box.minY;
      double widthX = box.maxX - box.minX;
      double widthZ = box.maxZ - box.minZ;
      Vec3d center = box.getCenter();

      double baseRatio = attackLikely ? AIM_BASE_HEIGHT + 0.03 : AIM_BASE_HEIGHT;
      double yRatio = clamp(baseRatio + Math.sin(this.aimPhaseY) * AIM_DRIFT_Y_AMP, 0.38, 0.86);
      double offsetX = Math.cos(this.aimPhaseXZ) * widthX * AIM_DRIFT_XZ_AMP;
      double offsetZ = Math.sin(this.aimPhaseXZ * 0.85) * widthZ * AIM_DRIFT_XZ_AMP;
      double targetY = box.minY + height * yRatio;

      if (preferredAim != null && box.contains(preferredAim)) {
         targetY = targetY * 0.86 + preferredAim.y * 0.14;
      }

      double leadX = targetDelta != null ? clamp(targetDelta.x, -0.42, 0.42) * TARGET_VEL_LEAD : 0.0;
      double leadZ = targetDelta != null ? clamp(targetDelta.z, -0.42, 0.42) * TARGET_VEL_LEAD : 0.0;

      return new Vec3d(center.x + offsetX + leadX, targetY, center.z + offsetZ + leadZ);
   }

   private void quantizeToMouseStep() {
      float f = (float) (this.mouseSensitivity * 0.6 + 0.2);
      float mult = f * f * f * 8.0F;
      double gcd = mult * 0.15F;

      if (gcd <= 1.0E-7) {
         this.appliedYaw = (float) this.rawYaw;
         this.appliedPitch = (float) clamp(this.rawPitch, -90.0, 90.0);
         return;
      }

      double continuousYaw = this.rawYaw + (this.yawJitter + this.microYaw) * this.jitterMotion;
      double continuousPitch = clamp(this.rawPitch + (this.pitchJitter + this.microPitch) * this.jitterMotion, -90.0, 90.0);

      double deltaYaw = wrapDegrees(continuousYaw - this.appliedYaw);
      double deltaPitch = continuousPitch - this.appliedPitch;

      this.yawResidual += deltaYaw;
      this.pitchResidual += deltaPitch;

      long mouseTicksX = Math.round(this.yawResidual / gcd);
      long mouseTicksY = Math.round(this.pitchResidual / gcd);

      if (Math.abs(mouseTicksX) >= 2L && mouseTicksY == 0L) {
         this.horizontalOnlyTicks++;
         if (this.horizontalOnlyTicks >= 2) {
            mouseTicksY = ThreadLocalRandom.current().nextBoolean() ? 1L : -1L;
            this.horizontalOnlyTicks = 0;
         }
      } else {
         this.horizontalOnlyTicks = 0;
      }

      float quantYaw = (mouseTicksX * mult) * 0.15F;
      float quantPitch = (mouseTicksY * mult) * 0.15F;

      this.yawResidual = clamp(this.yawResidual - quantYaw, -gcd * 2.0, gcd * 2.0);
      this.pitchResidual = clamp(this.pitchResidual - quantPitch, -gcd * 2.0, gcd * 2.0);

      this.appliedYaw += quantYaw;
      this.appliedPitch = (float) clamp(this.appliedPitch + quantPitch, -90.0, 90.0);
   }

   private void reroll(boolean onGround) {
      double yawMin = onGround ? GROUND_YAW_MIN : AIR_YAW_MIN;
      double yawMax = onGround ? GROUND_YAW_MAX : AIR_YAW_MAX;
      double pitchMin = onGround ? GROUND_PITCH_MIN : AIR_PITCH_MIN;
      double pitchMax = onGround ? GROUND_PITCH_MAX : AIR_PITCH_MAX;

      if (this.locked) {
         this.yawTargetSpeed = uniqueRandom(CORE_YAW_MIN, CORE_YAW_MAX, this.lastYawRoll);
         this.pitchTargetSpeed = uniqueRandom(CORE_PITCH_MIN, CORE_PITCH_MAX, this.lastPitchRoll);
      } else if (this.core) {
         this.yawTargetSpeed = uniqueRandom(yawMin * 0.72, yawMax * 0.82, this.lastYawRoll);
         this.pitchTargetSpeed = uniqueRandom(CORE_PITCH_MIN, CORE_PITCH_MAX * 1.3, this.lastPitchRoll);
      } else {
         this.yawTargetSpeed = uniqueRandom(yawMin, yawMax, this.lastYawRoll);
         this.pitchTargetSpeed = uniqueRandom(pitchMin, pitchMax, this.lastPitchRoll);
      }
      this.lastYawRoll = this.yawTargetSpeed;
      this.lastPitchRoll = this.pitchTargetSpeed;
   }

   private void updateVisibility(Vec3d eye, Box box) {
      Vec3d look = Vec3d.fromPolar(this.appliedPitch, this.appliedYaw);
      double reach = Math.min(this.maxDistance, eye.distanceTo(box.getCenter()) + 4.0);
      Vec3d far = eye.add(look.multiply(reach));

      Vec3d center = box.getCenter();
      double halfWidth = (box.maxX - box.minX) * 0.18;
      double halfHeight = (box.maxY - box.minY) * 0.20;
      double halfDepth = (box.maxZ - box.minZ) * 0.18;
      Box coreBox = new Box(
         center.x - halfWidth,
         center.y - halfHeight,
         center.z - halfDepth,
         center.x + halfWidth,
         center.y + halfHeight,
         center.z + halfDepth
      );

      Box attackBox = box.expand(-0.015);
      this.onHitbox = attackBox.contains(eye) || attackBox.raycast(eye, far).isPresent();
      this.locked = coreBox.contains(eye) || coreBox.raycast(eye, far).isPresent();
      this.core = this.onHitbox && !this.locked;
   }

   private static double easeInOutCubic(double t) {
      return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3.0) / 2.0;
   }

   private static double integrate(double current, double target, double min, double max, double response) {
      return clamp(current + (target - current) * response, min, max);
   }

   private static double uniqueRandom(double min, double max, double previous) {
      double value = random(min, max);
      int attempts = 0;
      while (!Double.isNaN(previous) && Math.abs(value - previous) < UNIQUE_EPS && attempts++ < 24) {
         value = random(min, max);
      }
      if (!Double.isNaN(previous) && Math.abs(value - previous) < UNIQUE_EPS) {
         value = clamp(previous + (previous < max ? UNIQUE_EPS * 10.0 : -UNIQUE_EPS * 10.0), min, max);
      }
      return value;
   }

   private static double uniqueValue(double value, double previous, double min, double max) {
      if (Double.isNaN(previous) || Math.abs(value - previous) >= UNIQUE_EPS) {
         return value;
      }
      return clamp(value + (value < max ? UNIQUE_EPS * 10.0 : -UNIQUE_EPS * 10.0), min, max);
   }

   private static double ragged(double limit) {
      double value = ThreadLocalRandom.current().nextDouble(-1.0, 1.0);
      return Math.copySign(Math.pow(Math.abs(value), 2.2) * limit, value);
   }

   private static double microStep(double current) {
      double magnitude = random(MICRO_MIN, MICRO_MAX);
      double next = current + (ThreadLocalRandom.current().nextBoolean() ? magnitude : -magnitude);
      if (next > MICRO_LIMIT) {
         next = MICRO_LIMIT - (next - MICRO_LIMIT);
      } else if (next < -MICRO_LIMIT) {
         next = -MICRO_LIMIT - (next + MICRO_LIMIT);
      }
      return next;
   }

   private static double random(double min, double max) {
      return min + ThreadLocalRandom.current().nextDouble(max - min);
   }

   private static double smoothstep(double value) {
      value = clamp(value, 0.0, 1.0);
      return value * value * (3.0 - 2.0 * value);
   }

   private static double wrapDegrees(double value) {
      return value - Math.floor((value + 180.0) / 360.0) * 360.0;
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   public float getYaw() {
      return this.appliedYaw;
   }

   public float getPitch() {
      return this.appliedPitch;
   }
}
