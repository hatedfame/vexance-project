package wtf.vexance.modules.impl.world;

import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class Freecam extends Module {
    public static final Freecam instance = new Freecam();

    private static final int horizontalSpeedSetting = 0;
    private static final int verticalSpeedSetting = 1;
    private static final int coordinatesSetting = 2;
    private static final float coordinatesSize = 9.0F;
    private static final float coordinatesTop = 28.0F;
    private static final float lookFactor = 0.15F;
    private static final float maxPitch = 90.0F;

    private static Freecam current;

    private Vec3d position = Vec3d.ZERO;
    private Vec3d previousPosition = Vec3d.ZERO;
    private Vec3d frozenPlayerPosition = Vec3d.ZERO;
    private float yaw;
    private float pitch;
    private Perspective savedPerspective;
    private boolean savedNoGravity;
    private boolean wasEnabled;

    public Freecam() {
        super(4, "Freecam", "Свободная камера", 0xE120, false,
            Setting.slider("Скорость по XZ", 0.1F, 5.0F, 0.1F, 0.6F, null),
            Setting.slider("Скорость по Y", 0.1F, 5.0F, 0.1F, 0.6F, null),
            Setting.check("Координаты", true));
        current = this;
    }

    public static boolean active() {
        return current != null && current.enabled;
    }

    public static boolean movementFrozen() {
        return active();
    }

    public static void onMouseDelta(double deltaX, double deltaY) {
        Freecam module = current;

        if (module == null || !module.enabled) {
            return;
        }

        module.yaw = MathHelper.wrapDegrees(module.yaw + (float) deltaX * lookFactor);
        module.pitch = MathHelper.clamp(module.pitch + (float) deltaY * lookFactor,
            -maxPitch, maxPitch);
    }

    public static CameraView cameraView(float tickProgress) {
        Freecam module = current;

        if (module == null) {
            return new CameraView(Vec3d.ZERO, 0.0F, 0.0F);
        }

        return new CameraView(module.previousPosition.lerp(module.position, tickProgress),
            module.yaw, module.pitch);
    }

    public static boolean updateCrosshairTarget(MinecraftClient client, float tickProgress) {
        ClientPlayerEntity player = client.player;

        if (!active() || player == null || client.world == null) {
            return false;
        }

        CameraView view = cameraView(tickProgress);
        Vec3d start = view.position();
        Vec3d direction = Vec3d.fromPolar(view.pitch(), view.yaw());
        double blockRange = player.getBlockInteractionRange();
        double entityRange = player.getEntityInteractionRange();
        double reach = Math.max(blockRange, entityRange);
        BlockHitResult blockHit = client.world.raycast(new RaycastContext(start,
            start.add(direction.multiply(reach)), RaycastContext.ShapeType.OUTLINE,
            RaycastContext.FluidHandling.NONE, player));
        double blockDistance = blockHit.getType() == HitResult.Type.MISS ? reach * reach
            : blockHit.getPos().squaredDistanceTo(start);
        double entityReach = Math.min(reach, Math.sqrt(blockDistance));
        Vec3d entityEnd = start.add(direction.multiply(entityReach));
        Box box = player.getBoundingBox().stretch(direction.multiply(entityReach)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(player, start, entityEnd, box,
            EntityPredicates.CAN_HIT, blockDistance);
        HitResult result = blockHit;

        if (entityHit != null && entityHit.getPos().squaredDistanceTo(start) < blockDistance) {
            result = entityHit;
        }

        client.crosshairTarget = result;
        client.targetedEntity = result instanceof EntityHitResult hit ? hit.getEntity() : null;
        return true;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);

        if (!enabled) {
            if (wasEnabled) {
                disable(client);
            }

            return;
        }

        ClientPlayerEntity player = client.player;

        if (client.world == null || player == null || !player.isAlive()) {
            enabled = false;
            disable(client);
            return;
        }

        if (!wasEnabled) {
            enable(client, player);
        }

        freezePlayer(player);
        moveCamera(client);
        wasEnabled = true;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        if (!active() || !settings.get(coordinatesSetting).checked) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();

        if (client.currentScreen != null || client.options.hudHidden) {
            return;
        }

        String label = String.format(Locale.ROOT, "X %.1f   Y %.1f   Z %.1f",
            position.x, position.y, position.z);
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> drawCoordinates(matrix, label));
    }

    private void enable(MinecraftClient client, ClientPlayerEntity player) {
        frozenPlayerPosition = player.getEntityPos();
        position = player.getEyePos();
        previousPosition = position;
        yaw = player.getYaw();
        pitch = player.getPitch();
        savedPerspective = client.options.getPerspective();
        savedNoGravity = player.hasNoGravity();
        client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        player.setNoGravity(true);
        player.setVelocity(Vec3d.ZERO);
    }

    private void disable(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player != null) {
            player.setNoGravity(savedNoGravity);
            player.setVelocity(Vec3d.ZERO);
        }

        if (savedPerspective != null) {
            client.options.setPerspective(savedPerspective);
            savedPerspective = null;
        }

        wasEnabled = false;
    }

    private void freezePlayer(ClientPlayerEntity player) {
        player.setNoGravity(true);
        player.setVelocity(Vec3d.ZERO);
        player.setPosition(frozenPlayerPosition);
    }

    private void moveCamera(MinecraftClient client) {
        previousPosition = position;
        float forward = (client.options.forwardKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.backKey.isPressed() ? 1.0F : 0.0F);
        float sideways = (client.options.leftKey.isPressed() ? 1.0F : 0.0F)
            - (client.options.rightKey.isPressed() ? 1.0F : 0.0F);
        float length = Math.max(1.0F, (float) Math.sqrt(forward * forward + sideways * sideways));
        forward /= length;
        sideways /= length;
        double horizontalSpeed = settings.get(horizontalSpeedSetting).number;
        double verticalSpeed = settings.get(verticalSpeedSetting).number;
        float yawRadians = (float) Math.toRadians(yaw);
        double deltaX = (-Math.sin(yawRadians) * forward
            + Math.cos(yawRadians) * sideways) * horizontalSpeed;
        double deltaZ = (Math.cos(yawRadians) * forward
            + Math.sin(yawRadians) * sideways) * horizontalSpeed;
        double deltaY = (client.options.jumpKey.isPressed() ? verticalSpeed : 0.0D)
            - (client.options.sneakKey.isPressed() ? verticalSpeed : 0.0D);
        position = position.add(deltaX, deltaY, deltaZ);
    }

    private static void drawCoordinates(Matrix4f matrix, String label) {
        if (!active()) {
            return;
        }

        MsdfFont font = Msdf.font("comfortaa");
        float width = Ui.width(font, label, coordinatesSize);
        float x = (RenderUtil.scaledWidth() - width) / 2.0F;
        Ui.text(matrix, font, label, x + 0.5F, coordinatesTop + 0.5F, coordinatesSize,
            Ui.withAlpha(Theme.panelBackground(), 170));
        Ui.text(matrix, font, label, x, coordinatesTop, coordinatesSize, Theme.hudText());
    }

    public record CameraView(Vec3d position, float yaw, float pitch) {
    }
}
