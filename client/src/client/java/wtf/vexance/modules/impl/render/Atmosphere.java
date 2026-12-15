package wtf.vexance.modules.impl.render;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import wtf.vexance.config.AtmosphereConfig;
import wtf.vexance.mixin.GameRendererAccessor;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.atmosphere.AccumulatedSnow;
import wtf.vexance.render.atmosphere.AtmospherePipeline;
import wtf.vexance.render.atmosphere.AtmosphereSnowmanRenderer;
import wtf.vexance.render.atmosphere.Precipitation;
import wtf.vexance.render.atmosphere.SnowField;
import wtf.vexance.render.atmosphere.SnowPrank;

public final class Atmosphere extends Module {
    private static final String none = "Нет";
    private static final String rain = "Дождь";
    private static final String snow = "Снег";
    private static final float reflectionFadeDistance = 42.0F;
    private static final float reflectionRipple = 0.06F;
    private static final float nearPlane = 0.05F;
    private static final float neonThickness = 1.6F;
    private static final float neonGlow = 0.45F;

    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f viewProjection = new Matrix4f();
    private static final Matrix4f inverseViewProjection = new Matrix4f();

    public Atmosphere() {
        super(4, "Atmosphere", "Атмосфера: осадки, снеговики, отражения и неон", 0xE4B0, true,
            Setting.choice("Осадки", snow, none, rain, snow),
            Setting.slider("Плотность", 0.2F, 3.0F, 0.1F, 1.0F, null),
            Setting.check("Снеговики", true),
            Setting.slider("Количество снеговиков", 1.0F, 8.0F, 1.0F, 4.0F, null),
            Setting.check("Отражения", true),
            Setting.slider("Сила отражений", 0.1F, 1.5F, 0.1F, 0.8F, null),
            Setting.check("Неон", false),
            Setting.slider("Сила неона", 0.1F, 1.0F, 0.05F, 0.5F, null),
            Setting.color("Цвет неона", 0xFF4EA6FF));

        settings.get(1).visibleWhen(() -> settings.get(0).selected.contains(rain)
            || settings.get(0).selected.contains(snow));
        settings.get(3).visibleWhen(() -> settings.get(2).checked);
        settings.get(5).visibleWhen(() -> settings.get(4).checked);
        settings.get(7).visibleWhen(() -> settings.get(6).checked);
        settings.get(8).visibleWhen(() -> settings.get(6).checked);
    }

    @Override
    protected void sync() {
        AtmosphereConfig.enabled = enabled;
        AtmosphereConfig.precipitation = settings.get(0).selected.get(0);
        AtmosphereConfig.density = settings.get(1).number;
        AtmosphereConfig.snowmen = settings.get(2).checked;
        AtmosphereConfig.snowmanAmount = settings.get(3).number;
        AtmosphereConfig.reflections = settings.get(4).checked;
        AtmosphereConfig.reflectionStrength = settings.get(5).number;
        AtmosphereConfig.neon = settings.get(6).checked;
        AtmosphereConfig.neonStrength = settings.get(7).number;
        AtmosphereConfig.neonColor = 0xFF000000 | settings.get(8).color;
    }

    @Override
    public void tick(MinecraftClient client) {
        super.tick(client);
        SnowField.update(client);
        SnowPrank.tick(client);
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!AtmosphereConfig.enabled || client.world == null || client.player == null) {
            return;
        }

        Precipitation.tick(client);

        if (rain.equals(AtmosphereConfig.precipitation)) {
            Precipitation.render(context, client, false);
        } else if (snow.equals(AtmosphereConfig.precipitation)) {
            Precipitation.render(context, client, true);
            AccumulatedSnow.render(context, client);
        }

        AtmosphereSnowmanRenderer.render(context, client);
        SnowPrank.render(context, client);
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!AtmosphereConfig.enabled || client.world == null || client.player == null) {
            return;
        }

        if (AtmosphereConfig.reflections || AtmosphereConfig.neon) {
            int width = RenderUtil.scaledWidth();
            int height = RenderUtil.scaledHeight();

            if (width > 0 && height > 0) {
                Camera camera = client.gameRenderer.getCamera();
                Vec3d cameraPos = camera.getCameraPos();
                Quaternionf rotation = new Quaternionf(camera.getRotation()).conjugate();
                float partial = client.getRenderTickCounter().getTickProgress(false);
                float fov = ((GameRendererAccessor) client.gameRenderer).invokeGetFov(camera,
                    partial, true);
                float farPlane = client.gameRenderer.getFarPlaneDistance();
                float aspect = (float) client.getWindow().getFramebufferWidth()
                    / Math.max(1, client.getWindow().getFramebufferHeight());
                view.rotation(rotation)
                    .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
                viewProjection.set(new Matrix4f()
                    .perspective((float) Math.toRadians(fov), aspect, nearPlane, farPlane))
                    .mul(view);
                inverseViewProjection.set(viewProjection).invert();
                float planeY = reflectionsPlane(client);
                float horizon = horizonUv(camera, viewProjection);

                if (AtmosphereConfig.reflections && !Float.isNaN(planeY)
                    && cameraPos.y > planeY) {
                    AtmospherePipeline.drawReflections(viewProjection, inverseViewProjection,
                        cameraPos, planeY, horizon, width, height,
                        AtmosphereConfig.reflectionStrength, reflectionFadeDistance,
                        reflectionRipple, farPlane);
                }

                if (AtmosphereConfig.neon) {
                    AtmospherePipeline.drawNeon(viewProjection, inverseViewProjection,
                        cameraPos, Float.isNaN(planeY) ? (float) cameraPos.y : planeY, width,
                        height, AtmosphereConfig.neonStrength, neonThickness, neonGlow,
                        AtmosphereConfig.neonColor, farPlane);
                }
            }
        }

        AtmospherePipeline.drawSnow(SnowPrank.screenIntensity());
    }

    private static float reflectionsPlane(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        int baseX = MathHelper.floor(player.getX());
        int baseY = MathHelper.floor(player.getY());
        int baseZ = MathHelper.floor(player.getZ());

        for (int[] offset : new int[][] {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2},
            {4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            int x = baseX + offset[0];
            int z = baseZ + offset[1];

            for (int y = baseY + 1; y >= baseY - 12; y--) {
                FluidState fluid = client.world.getFluidState(new BlockPos(x, y, z));

                if (fluid.isIn(FluidTags.WATER)) {
                    return y + Math.max(0.78F, fluid.getHeight()) + 0.02F;
                }

                BlockState state = client.world.getBlockState(new BlockPos(x, y, z));

                if (!state.isAir() && state.isSolidBlock(client.world, new BlockPos(x, y, z))) {
                    break;
                }
            }
        }

        for (int y = baseY; y >= baseY - 16; y--) {
            BlockPos pos = new BlockPos(baseX, y, baseZ);
            BlockState state = client.world.getBlockState(pos);

            if (!state.isAir() && state.isSolidBlock(client.world, pos)) {
                return y + (float) state.getCollisionShape(client.world, pos)
                    .getMax(Direction.Axis.Y) + 0.02F;
            }
        }

        return Float.NaN;
    }

    private static float horizonUv(Camera camera, Matrix4f viewProjection) {
        org.joml.Vector3f forward = new org.joml.Vector3f(0.0F, 0.0F, -1.0F)
            .rotate(camera.getRotation());
        Vec3d flat = new Vec3d(forward.x, 0.0, forward.z);

        if (flat.lengthSquared() < 0.0001) {
            flat = new Vec3d(0.0, 0.0, -1.0);
        }

        Vec3d farPoint = camera.getCameraPos().add(flat.normalize().multiply(1000.0));
        org.joml.Vector4f clip = new org.joml.Vector4f((float) farPoint.x, (float) farPoint.y,
            (float) farPoint.z, 1.0F).mul(viewProjection);

        if (clip.w <= 0.0F) {
            return 0.5F;
        }

        float ndcY = clip.y / clip.w;
        return MathHelper.clamp(0.5F + ndcY * 0.5F, 0.02F, 0.98F);
    }
}
