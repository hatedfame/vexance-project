package wtf.vexance.combat;

import net.minecraft.util.math.MathHelper;

public final class GcdUtil {
    private GcdUtil() {
    }

    public static float getGCDValue() {
        return Rotation.gcd();
    }

    public static float getFixRotate(float rot) {
        float gcd = getGCDValue();
        if (gcd <= 1.0E-6F) {
            return rot;
        }
        return Math.round(rot / gcd) * gcd;
    }
}
