package wtf.vexance.combat;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

public final class TargetLock {
    private final int memoryTicks;
    private final double memoryRange;
    private LivingEntity target;
    private int lostTicks;

    public TargetLock(int memoryTicks, double memoryRange) {
        this.memoryTicks = memoryTicks;
        this.memoryRange = memoryRange;
    }

    public void clear() {
        target = null;
        lostTicks = 0;
    }

    public LivingEntity target() {
        return target;
    }

    public LivingEntity update(LivingEntity candidate, Predicate<LivingEntity> valid,
        Supplier<LivingEntity> finder) {
        if (candidate != null && valid.test(candidate)) {
            target = candidate;
            lostTicks = 0;
            return candidate;
        }

        if (target != null) {
            if (!trackable(target)) {
                clear();
            } else if (lostTicks < memoryTicks) {
                lostTicks++;

                if (valid.test(target)) {
                    lostTicks = 0;
                    return target;
                }

                return null;
            } else {
                clear();
            }
        }

        LivingEntity found = finder.get();

        if (found != null) {
            target = found;
            lostTicks = 0;
        }

        return found;
    }

    private boolean trackable(LivingEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();

        return entity != null && entity.isAlive() && !entity.isRemoved()
            && client.player != null && client.world != null
            && entity.getEntityWorld() == client.world
            && entity != client.player
            && entity.squaredDistanceTo(client.player) <= memoryRange * memoryRange;
    }
}
