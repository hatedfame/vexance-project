package wtf.vexance.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.Box;

public final class Crits {
    private Crits() {
    }

    public static boolean isRestricted() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return false;
        }
        return player.hasStatusEffect(StatusEffects.LEVITATION)
            || player.hasStatusEffect(StatusEffects.BLINDNESS)
            || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
            || player.isSubmergedIn(FluidTags.WATER)
            || player.isInLava()
            || player.isClimbing()
            || player.isGliding()
            || player.hasVehicle()
            || player.getAbilities().flying;
    }

    public static boolean aboutToLand(ClientPlayerEntity player, double vy) {
        if (vy > -0.55D) {
            return false;
        }
        Box box = player.getBoundingBox();
        double drop = Math.abs(vy) + 0.05D;
        Box path = new Box(box.minX, box.minY - drop, box.minZ, box.maxX, box.minY, box.maxZ);
        return player.getEntityWorld().getBlockCollisions(player, path).iterator().hasNext();
    }
}
