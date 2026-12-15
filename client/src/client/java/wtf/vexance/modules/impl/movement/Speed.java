package wtf.vexance.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.helpers.movement.MovementHelper;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.ui.Modules;

public final class Speed extends Module {
    private static final Identifier modifierId = Identifier.of("vexance", "speed");
    private static final float walkBps = 4.317F;
    private static final String vanillaMode = "Ваниль";
    private static final String pushMode = "Толчок";
    private static final String hvhMode = "HvH";
    private static final String grimMode = "Grim";

    public Speed() {
        super(1, "Speed", "Разгоняет передвижение в режимах", 0xE2FF, false,
            Setting.choice("Режим", vanillaMode, vanillaMode, pushMode, hvhMode, grimMode),
            Setting.slider("Скорость", 1.0F, 20.0F, 0.1F, 5.6F, "б/с"),
            Setting.check("Игнор воды", false),
            Setting.slider("Сила толчка", 0.1F, 5.0F, 0.1F, 1.5F, ""),
            Setting.slider("Радиус толчка", 0.5F, 5.0F, 0.1F, 2.0F, ""),
            Setting.slider("HvH скорость", 5.0F, 15.0F, 0.01F, 7.67F, "б/с"),
            Setting.check("HvH в ауру", false),
            Setting.check("Автопрыжок", true));

        settings.get(1).visibleWhen(() -> settings.get(0).selected.contains(vanillaMode));
        settings.get(2).visibleWhen(() -> settings.get(0).selected.contains(vanillaMode)
            || settings.get(0).selected.contains(grimMode));
        settings.get(3).visibleWhen(() -> settings.get(0).selected.contains(pushMode));
        settings.get(4).visibleWhen(() -> settings.get(0).selected.contains(pushMode));
        settings.get(5).visibleWhen(() -> settings.get(0).selected.contains(hvhMode));
        settings.get(6).visibleWhen(() -> settings.get(0).selected.contains(hvhMode));
        settings.get(7).visibleWhen(() -> settings.get(0).selected.contains(hvhMode));
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (client.player == null || client.world == null) {
            return;
        }

        if (!enabled) {
            clearModifier(client);
            return;
        }

        String mode = settings.get(0).selected.get(0);
        if (vanillaMode.equals(mode)) {
            tickVanilla(client);
        } else if (pushMode.equals(mode)) {
            tickPush(client);
        } else if (grimMode.equals(mode)) {
            tickGrim(client);
        } else {
            tickHvh(client);
        }
    }

    private boolean skipWater(ClientPlayerEntity player) {
        return settings.get(2).checked
            && (player.isTouchingWater() || player.isSubmergedInWater());
    }

    private void clearModifier(MinecraftClient client) {
        EntityAttributeInstance attribute = client.player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (attribute != null) {
            attribute.removeModifier(modifierId);
        }
    }

    private void tickVanilla(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (attribute == null) {
            return;
        }

        if (skipWater(player)) {
            attribute.removeModifier(modifierId);
            return;
        }

        float bps = settings.get(1).number;
        attribute.updateModifier(new EntityAttributeModifier(modifierId, bps / walkBps - 0.1D,
            EntityAttributeModifier.Operation.ADD_VALUE));

        if (!player.isOnGround() && !player.getAbilities().flying && !player.isGliding()
            && movingInput(client) && !skipWater(player)) {
            wishSpeed(player, bps / 20.0D);
        }
    }

    private void tickGrim(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player.getAbilities().flying || player.hasVehicle() || player.isGliding()) {
            return;
        }

        if (skipWater(player) || !movingInput(client)) {
            return;
        }

        if (player.isOnGround() && !client.options.jumpKey.isPressed()) {
            player.jump();
        }

        if (client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(false, false));
            client.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(player,
                ClientCommandC2SPacket.Mode.START_FALL_FLYING));
        }

        double grim = 0.03D;
        grim *= player.isOnGround() ? 2.8500699D : 1.0200699D;

        double yaw = Math.toRadians(movementYaw(client, player) + 90.0F);
        double motionX = grim * Math.cos(yaw);
        double motionZ = grim * Math.sin(yaw);
        player.addVelocity(motionX, 0.0D, motionZ);

        if (!player.isOnGround()) {
            player.addVelocity(0.0D, -0.050699D, 0.0D);
        }
    }

    private static float movementYaw(MinecraftClient client, ClientPlayerEntity player) {
        MovementHelper.MoveInput input = MovementHelper.input(client);
        float yaw = correctedYaw(player);

        if (input.forward() == 0.0F && input.sideways() == 0.0F) {
            return yaw;
        }

        float forward = input.forward();
        float sideways = input.sideways();

        if (forward < 0.0F) {
            yaw += 180.0F;
            forward = -forward;
        }

        if (forward > 0.0F) {
            yaw -= sideways * 45.0F;
        } else {
            yaw -= sideways * 90.0F;
        }

        return yaw;
    }

    private void tickHvh(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player.getAbilities().flying) {
            return;
        }

        boolean gliding = player.isGliding();
        boolean wet = player.isTouchingWater() || player.isSubmergedInWater();
        if (!gliding && !wet && !player.isOnGround()) {
            double speed = (settings.get(5).number - 0.51D) / 20.0D;
            boolean aimed = false;

            if (settings.get(6).checked) {
                Aura aura = Modules.aura instanceof Aura module ? module : null;
                LivingEntity target = aura != null && aura.enabled ? aura.currentTarget() : null;
                if (target != null) {
                    double dx = target.getX() - player.getX();
                    double dz = target.getZ() - player.getZ();
                    if (dx * dx + dz * dz > 1.0E-4D) {
                        double angle = Math.atan2(dz, dx);
                        player.setVelocity(speed * Math.cos(angle), player.getVelocity().y,
                            speed * Math.sin(angle));
                        aimed = true;
                    }
                }
            }

            if (!aimed) {
                wishSpeed(player, speed);
            }
        }

        if (settings.get(7).checked && movingInput(client) && player.isOnGround()
            && !client.options.jumpKey.isPressed()) {
            player.jump();
        }
    }

    private void tickPush(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        float pushRange = settings.get(4).number;
        Box expanded = player.getBoundingBox().expand(pushRange * 0.3D);

        int collisions = 0;
        for (Entity entity : client.world.getEntities()) {
            if (entity == player
                || !(entity instanceof LivingEntity) && !(entity instanceof BoatEntity)) {
                continue;
            }
            if (expanded.intersects(entity.getBoundingBox())) {
                collisions++;
            }
        }

        double pushSpeed = settings.get(3).number * 0.01D * collisions;
        if (pushSpeed <= 0.0D) {
            return;
        }

        Entity nearest = null;
        double bestSq = Double.MAX_VALUE;
        double maxRangeSq = pushRange * pushRange;

        for (Entity entity : client.world.getEntities()) {
            if (entity == player
                || !(entity instanceof LivingEntity) && !(entity instanceof BoatEntity)) {
                continue;
            }

            double dx = entity.getX() - player.getX();
            double dz = entity.getZ() - player.getZ();
            double sq = dx * dx + dz * dz;
            if (sq <= maxRangeSq && sq < bestSq) {
                bestSq = sq;
                nearest = entity;
            }
        }

        if (nearest != null) {
            double dx = nearest.getX() - player.getX();
            double dz = nearest.getZ() - player.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.0D) {
                player.addVelocity(dx / len * pushSpeed, 0.0D, dz / len * pushSpeed);
            }
        }
    }

    private static boolean movingInput(MinecraftClient client) {
        return client.options.forwardKey.isPressed() || client.options.backKey.isPressed()
            || client.options.leftKey.isPressed() || client.options.rightKey.isPressed();
    }

    private static void wishSpeed(ClientPlayerEntity player, double blocksPerTick) {
        MinecraftClient client = MinecraftClient.getInstance();
        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        forward /= length;
        sideways /= length;

        float yawRad = correctedYaw(player) * (float) (Math.PI / 180.0D);
        double dx = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * sideways) * blocksPerTick;
        double dz = (Math.cos(yawRad) * forward + Math.sin(yawRad) * sideways) * blocksPerTick;
        player.setVelocity(dx, player.getVelocity().y, dz);
    }

    private static float correctedYaw(ClientPlayerEntity player) {
        RotationManager manager = RotationManager.get();
        Aura aura = Modules.aura instanceof Aura module ? module : null;
        if (manager.isControlling() && (aura == null || !aura.correctsMovement())) {
            return manager.getYaw();
        }
        return player.getYaw();
    }
}
