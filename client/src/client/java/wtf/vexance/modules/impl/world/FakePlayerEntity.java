package wtf.vexance.modules.impl.world;

import com.mojang.authlib.GameProfile;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class FakePlayerEntity extends OtherClientPlayerEntity {
    private static final AtomicInteger nextId = new AtomicInteger(-1000);
    private boolean jumping;
    private int jumpCooldown;

    public FakePlayerEntity(ClientWorld world, GameProfile profile) {
        super(world, profile);
        setId(nextId.getAndDecrement());
        setSilent(true);
        setCustomName(Text.literal(profile.name()));
        setCustomNameVisible(false);
    }

    public void setJumping(boolean jumping) {
        this.jumping = jumping;
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void pushAwayFrom(Entity entity) {
    }

    @Override
    public void tickMovement() {
        if (jumpCooldown > 0) {
            jumpCooldown--;
        }

        tickHandSwing();
        tickPlayerMovement();

        if (jumping && isOnGround() && jumpCooldown == 0) {
            jump();
            jumpCooldown = 12;
        }

        travel(new Vec3d(sidewaysSpeed, upwardSpeed, forwardSpeed));
    }
}
