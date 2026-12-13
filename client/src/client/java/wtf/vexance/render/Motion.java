package wtf.vexance.render;

public final class Motion {
    private static final float backConstant = 1.70158F;
    private static final float backOvershoot = backConstant + 1.0F;

    private Motion() {
    }

    public static float clamp01(float value) {
        return value < 0.0F ? 0.0F : value > 1.0F ? 1.0F : value;
    }

    public static float smoothstep(float value) {
        float t = clamp01(value);
        return t * t * (3.0F - 2.0F * t);
    }

    public static float easeOutCubic(float value) {
        float t = 1.0F - clamp01(value);
        return 1.0F - t * t * t;
    }

    public static float easeOutQuint(float value) {
        float t = 1.0F - clamp01(value);
        return 1.0F - t * t * t * t * t;
    }

    public static float easeInOutCubic(float value) {
        float t = clamp01(value);
        return t < 0.5F ? 4.0F * t * t * t
            : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3.0F) / 2.0F;
    }

    public static float easeOutBack(float value) {
        float t = clamp01(value) - 1.0F;
        return 1.0F + backOvershoot * t * t * t + backConstant * t * t;
    }

    public static float easeOutElastic(float value) {
        float t = clamp01(value);

        if (t <= 0.0F || t >= 1.0F) {
            return t;
        }

        float period = 0.32F;
        float decay = -9.0F;
        return (float) Math.pow(2.0F, decay * t)
            * (float) Math.sin((t - period / 4.0F) * (2.0F * Math.PI) / period) + 1.0F;
    }

    public static float damp(float current, float target, float lambda, float delta) {
        return target + (current - target) * (float) Math.exp(-lambda * delta);
    }

    public static float snap(float current, float target, float lambda, float delta,
        float epsilon) {
        float value = damp(current, target, lambda, delta);

        if (Math.abs(value - target) < epsilon) {
            return target;
        }

        return value;
    }

    public static final class Spring {
        public float value;
        public float velocity;

        public Spring() {
        }

        public Spring(float value) {
            this.value = value;
        }

        public float step(float target, float stiffness, float damping, float delta) {
            float acceleration = (target - value) * stiffness - velocity * damping;
            velocity += acceleration * delta;
            value += velocity * delta;

            if (Math.abs(target - value) < 0.0008F && Math.abs(velocity) < 0.008F) {
                value = target;
                velocity = 0.0F;
            }

            return value;
        }

        public void set(float value) {
            this.value = value;
            this.velocity = 0.0F;
        }
    }
}
