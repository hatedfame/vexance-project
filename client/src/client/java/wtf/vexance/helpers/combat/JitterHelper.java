package wtf.vexance.helpers.combat;

import java.util.concurrent.ThreadLocalRandom;

public final class JitterHelper {
    private static final double goldenRatio = 0.6180339887498949D;
    private static final double secondaryFrequency = 1.4142135623730951D;
    private static final long hashSalt = 0x9E3779B97F4A7C15L;
    private static final long hashMultiplierA = 0xBF58476D1CE4E5B9L;
    private static final long hashMultiplierB = 0x94D049BB133111EBL;
    private static final int hashShiftA = 30;
    private static final int hashShiftB = 27;
    private static final int hashShiftC = 31;
    private static final int noiseShift = 40;
    private static final float noiseDivisor = (float) (1 << 24);
    private static final float signedScale = 2.0F;
    private static final float defaultDecay = 0.85F;
    private static final float overshootBase = 1.70158F;
    private static final int noiseStepTicks = 4;

    private JitterHelper() {
    }

    public static float layeredWave(double phase, float amplitude) {
        double primary = Math.sin(phase) * Math.cos(phase * goldenRatio);
        double secondary = Math.sin(phase * secondaryFrequency) * 0.5D;
        return (float) (primary + secondary) * amplitude;
    }

    public static float sine(long tick, double frequency, float amplitude) {
        return (float) Math.sin(tick * frequency) * amplitude;
    }

    public static long mix(long seed) {
        long value = seed + hashSalt;
        value = (value ^ (value >>> hashShiftA)) * hashMultiplierA;
        value = (value ^ (value >>> hashShiftB)) * hashMultiplierB;
        return value ^ (value >>> hashShiftC);
    }

    public static float noise01(long seed) {
        return (float) (mix(seed) >>> noiseShift) / noiseDivisor;
    }

    public static float signedNoise(long seed) {
        return noise01(seed) * signedScale - 1.0F;
    }

    public static float wander(long tick, long seed, double frequency, float amplitude) {
        float wave = sine(tick, frequency, amplitude * 0.6F);
        float noise = signedNoise(seed + tick / noiseStepTicks) * amplitude * 0.4F;
        return wave + noise;
    }

    public static float damp(float current, float target, float factor) {
        return current + (target - current) * factor;
    }

    public static float decay(float value) {
        return value * defaultDecay;
    }

    public static float decay(float value, float factor) {
        return value * factor;
    }

    public static float approach(float current, float target, float maxDelta) {
        if (current < target) {
            return Math.min(current + maxDelta, target);
        }
        return Math.max(current - maxDelta, target);
    }

    public static float overshootReturn(float progress, float overshoot) {
        float shifted = progress - 1.0F;
        float back = overshoot * overshootBase;
        return 1.0F + (back + 1.0F) * shifted * shifted * shifted + back * shifted * shifted;
    }

    public static float microCorrection(float previous, float gcd, float strength) {
        float scale = Math.max(gcd, 0.0F) * strength;
        return decay(previous)
            + (float) ThreadLocalRandom.current().nextGaussian() * scale;
    }
}
