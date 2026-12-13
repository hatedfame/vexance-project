package wtf.vexance.pathfinder;

import baritone.api.BaritoneAPI;
import baritone.api.Settings;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import wtf.vexance.combat.rotation.RotationManager;
import wtf.vexance.modules.Setting;

public final class BaritoneTweaks {
    public static final Setting profile = Setting.check("Профиль стелса", true);
    public static final Setting smoothCamera = Setting.check("Плавность камеры", true);
    public static final Setting cameraSpeed = Setting.slider("Скорость камеры", 1.0F, 20.0F,
        1.0F, 5.0F, "тиков");
    public static final Setting jitter = Setting.check("Джиттер", true);
    public static final Setting jitterPower = Setting.slider("Сила джиттера", 0.0F, 5.0F, 0.1F,
        2.0F, "");
    public static final Setting sprint = Setting.check("Бег по пути", true);
    public static final Setting sprintWater = Setting.check("Бег в воде", true);
    public static final Setting parkour = Setting.check("Прыжки и паркур", true);
    public static final Setting antiCheat = Setting.check("Совместимость с античитом", true);
    public static final Setting avoidMobs = Setting.check("Обходить мобов", true);
    public static final Setting avoidRadius = Setting.slider("Радиус обхода", 2.0F, 16.0F, 1.0F,
        8.0F, "бл");
    public static final Setting avoidPower = Setting.slider("Сила обхода", 0.5F, 4.0F, 0.1F, 1.5F,
        "");
    public static final Setting attackMobs = Setting.check("Атаковать мобов", false);
    public static final Setting breakOnWalk = Setting.check("Ломать на ходу", true);
    public static final Setting breakRhythm = Setting.slider("Ритм ломания", 1.0F, 10.0F, 1.0F,
        6.0F, "тиков");
    public static final Setting multiBreak = Setting.check("Мультиломание", false);
    public static final Setting multiBreakRadius = Setting.slider("Радиус мультиломания", 1.0F, 6.0F,
        1.0F, 3.0F, "бл");
    public static final Setting multiBreakLimit = Setting.slider("Блоков за раз", 2.0F, 8.0F, 1.0F,
        4.0F, "шт");

    public static final List<Setting> settings = List.of(profile, smoothCamera, cameraSpeed,
        jitter, jitterPower, sprint, sprintWater, parkour, antiCheat, avoidMobs, avoidRadius,
        avoidPower, attackMobs, breakOnWalk, breakRhythm, multiBreak, multiBreakRadius,
        multiBreakLimit);

    private static final float attackRange = 4.0F;
    private static final float attackGate = 0.9F;

    private BaritoneTweaks() {
    }

    public static void tick(MinecraftClient client) {
        if (multiBreak.checked) {
            MultiBreak.tick(client);
        } else {
            MultiBreak.stop();
        }

        apply();
        defend(client);
    }

    private static void apply() {
        Settings settings = BaritoneAPI.getSettings();
        settings.smoothLook.value = smoothCamera.checked;
        settings.smoothLookTicks.value = (int) cameraSpeed.number;
        settings.randomLooking113.value = stealthRandom(jitterPower.number);
        settings.randomLooking.value = stealthRandom(jitterPower.number * 0.005D);
        settings.allowSprint.value = sprint.checked;
        settings.sprintInWater.value = sprintWater.checked;
        settings.allowParkour.value = parkour.checked;
        settings.allowParkourAscend.value = parkour.checked;
        settings.antiCheatCompatibility.value = antiCheat.checked;
        settings.avoidance.value = avoidMobs.checked;
        settings.mobAvoidanceRadius.value = (int) avoidRadius.number;
        settings.mobAvoidanceCoefficient.value = (double) avoidPower.number;
        settings.walkWhileBreaking.value = breakOnWalk.checked;
        settings.blockBreakSpeed.value = (int) breakRhythm.number;
    }

    private static double stealthRandom(double strength) {
        return profile.checked && jitter.checked ? strength : 0.0D;
    }

    private static void defend(MinecraftClient client) {
        if (!attackMobs.checked || !Pathfinder.isActive()
            || client.player == null || client.world == null || client.interactionManager == null) {
            return;
        }

        if (client.player.getAttackCooldownProgress(0.5F) < attackGate) {
            return;
        }

        Box area = client.player.getBoundingBox().expand(attackRange);
        HostileEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (HostileEntity monster : client.world.getEntitiesByClass(HostileEntity.class, area,
            target -> true)) {
            double distance = client.player.squaredDistanceTo(monster);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = monster;
            }
        }

        if (nearest == null) {
            return;
        }

        Vec3d eyes = client.player.getEyePos();
        Vec3d target = nearest.getEntityPos().add(0.0D, nearest.getHeight() * 0.85D, 0.0D)
            .subtract(eyes);
        float yaw = (float) (Math.toDegrees(Math.atan2(target.z, target.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(target.y,
            Math.sqrt(target.x * target.x + target.z * target.z)));

        RotationManager.get().set(yaw, pitch);
        client.interactionManager.attackEntity(client.player, nearest);
        client.player.swingHand(Hand.MAIN_HAND);
    }
}
