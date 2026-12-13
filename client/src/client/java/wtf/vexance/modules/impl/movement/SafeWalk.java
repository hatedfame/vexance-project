package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class SafeWalk extends Module {
    public static final SafeWalk instance = new SafeWalk();

    public SafeWalk() {
        super(1, "SafeWalk", "Не даёт сойти с края", 0xE275, false,
            Setting.slider("Отступ от края", 0.3F, 1.2F, 0.1F, 0.7F, "блоков"),
            Setting.check("Только в воздухе", false));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !player.isOnGround()
            || client.options.jumpKey.isPressed() || player.isSneaking()) {
            return;
        }

        if (settings.get(1).checked && !player.isTouchingWater()) {
            return;
        }

        Vec3d velocity = player.getVelocity();
        double length = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);

        if (length < 0.05D) {
            return;
        }

        double lookAhead = settings.get(0).number;
        double aheadX = player.getX() + velocity.x / length * lookAhead;
        double aheadZ = player.getZ() + velocity.z / length * lookAhead;
        BlockPos floor = BlockPos.ofFloored(aheadX, player.getY() - 0.5D, aheadZ).down();

        if (client.world.isAir(floor)) {
            player.setVelocity(0.0D, velocity.y, 0.0D);
        }
    }
}
