package wtf.vexance.modules.impl.movement;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;

public final class Jesus extends Module {
    public static final Jesus instance = new Jesus();

    public Jesus() {
        super(1, "Jesus", "Ходит по поверхности воды", 0xE275, false,
            Setting.check("Разрешать прыжок", true),
            Setting.check("Скрывать погружение", true));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        ClientPlayerEntity player = client.player;

        if (!enabled || player == null || client.world == null || !player.isTouchingWater()) {
            return;
        }

        if (player.isSneaking() || player.getAbilities().flying || player.isGliding()) {
            return;
        }

        BlockPos feet = player.getBlockPos();
        boolean waterBelow = client.world.getBlockState(feet.down()).isOf(Blocks.WATER);

        if (!waterBelow) {
            return;
        }

        if (settings.get(1).checked) {
            player.setSwimming(false);
        }

        boolean jumping = settings.get(0).checked && client.options.jumpKey.isPressed();

        if (jumping) {
            player.jump();
            return;
        }

        if (player.getVelocity().y < 0.0D) {
            player.setVelocity(player.getVelocity().x, 0.0D, player.getVelocity().z);
        }

        player.setOnGround(true);
        player.fallDistance = 0.0F;
    }
}
