package wtf.vexance.modules.impl.world;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import wtf.vexance.mixin.GameRendererAccessor;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;

public final class FtRegions extends Module {
    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static final Vector4f projectedPoint = new Vector4f();
    private static final float labelSize = 8.0F;
    private static final double edgeInset = 0.01D;
    private static final double surfaceLift = 0.008D;
    private static final double surfaceThickness = 0.012D;
    private static final int edgeAlpha = 225;
    private static final int fillAlpha = 46;
    private static final Block[] regionBlocks = {
        Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_ORE,
        Blocks.EMERALD_ORE, Blocks.CHAIN_COMMAND_BLOCK
    };
    private static final int[] regionRadii = {3, 5, 7, 10, 15, 25};

    private final List<Zone> zones = new ArrayList<>();
    private final List<Zone> frameZones = new ArrayList<>();
    private String parsedSource = "";
    private boolean parsed;

    public FtRegions() {
        super(4, "FtRegions", "Зоны регионов по заданным координатам", 0xE2B1, false,
            Setting.text("Регионы", "x y z радиус", ""),
            Setting.check("Предпросмотр установки", true),
            Setting.check("Подписи размера", true),
            Setting.color("Цвет", 0xFF57A6FF));
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || client.world == null || client.player == null) {
            return;
        }

        collect(client);
        frameZones.clear();
        frameZones.addAll(zones);
        Zone preview = preview(client);

        if (preview != null) {
            frameZones.add(preview);
        }

        int color = 0xFF000000 | settings.get(3).color;
        int edge = Ui.withAlpha(color, edgeAlpha);
        int fill = Ui.withAlpha(color, fillAlpha);

        for (Zone zone : frameZones) {
            GizmoDrawing.box(zone.box(), DrawStyle.filledAndStroked(edge, 2.0F, fill))
                .ignoreOcclusion();
        }

        for (Zone zone : frameZones) {
            if (zone.preview()) {
                GizmoDrawing.box(zone.marker(), DrawStyle.stroked(edge, 2.0F)).ignoreOcclusion();
            }
        }
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!enabled || !settings.get(2).checked || client.world == null || client.player == null
            || frameZones.isEmpty()) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = camera.getCameraPos();
        view.rotation(new Quaternionf(camera.getRotation()).conjugate())
            .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        float fov = ((GameRendererAccessor) client.gameRenderer).invokeGetFov(camera, partial, true);
        float aspect = client.getWindow().getFramebufferWidth()
            / (float) Math.max(client.getWindow().getFramebufferHeight(), 1);
        projection.set(new Matrix4f()
            .perspective((float) Math.toRadians(fov), aspect, 0.05F, 1000.0F)).mul(view);
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        Matrix4f matrix = RenderUtil.projection();
        MsdfFont font = Msdf.font("comfortaa");
        int color = 0xFF000000 | settings.get(3).color;

        for (Zone zone : frameZones) {
            Vec3d center = zone.center();

            if (!project(center)) {
                continue;
            }

            float screenX = projectedPoint.x / projectedPoint.w * 0.5F + 0.5F;
            float screenY = 1.0F - (projectedPoint.y / projectedPoint.w * 0.5F + 0.5F);
            String label = zone.radius() + "x" + zone.radius();
            float textWidth = Ui.width(font, label, labelSize);
            float x = screenX * width - textWidth / 2.0F;
            float y = screenY * height - labelSize / 2.0F;
            Ui.text(matrix, font, label, x + 0.5F, y + 0.5F, labelSize,
                Ui.withAlpha(0xFF0C0D12, 190));
            Ui.text(matrix, font, label, x, y, labelSize, color);
        }
    }

    private void collect(MinecraftClient client) {
        String source = settings.get(0).text;

        if (!parsed || !source.equals(parsedSource)) {
            zones.clear();
            parse(source);
            parsedSource = source;
            parsed = true;
        }

    }

    private void parse(String source) {
        for (String line : source.split("[\\n;]+")) {
            String[] parts = line.trim().split("[\\s,]+");

            if (parts.length < 4) {
                continue;
            }

            try {
                zones.add(new Zone(
                    BlockPos.ofFloored(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                        Double.parseDouble(parts[2])),
                    Math.max(1, Math.round(Float.parseFloat(parts[3]))), false));
            } catch (NumberFormatException exception) {
                parsed = false;
            }
        }
    }

    private Zone preview(MinecraftClient client) {
        if (!settings.get(1).checked || client.player == null || client.world == null
            || !(client.crosshairTarget instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        ClientPlayerEntity player = client.player;
        Integer radius = regionRadius(player.getMainHandStack());

        if (radius == null) {
            radius = regionRadius(player.getOffHandStack());
        }

        if (radius == null) {
            return null;
        }

        BlockPos pos = hit.getBlockPos();

        if (client.world.getBlockState(pos).isReplaceable()) {
            return new Zone(pos, radius, true);
        }

        return new Zone(pos.offset(hit.getSide()), radius, true);
    }

    private static Integer regionRadius(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }

        Block block = blockItem.getBlock();

        for (int index = 0; index < regionBlocks.length; index++) {
            if (regionBlocks[index] == block) {
                return regionRadii[index];
            }
        }

        return null;
    }

    private static boolean project(Vec3d position) {
        projectedPoint.set((float) position.x, (float) position.y, (float) position.z, 1.0F)
            .mul(projection);
        return projectedPoint.w > 0.05F;
    }

    private record Zone(BlockPos pos, int radius, boolean preview) {
        Box box() {
            int lower = radius / 2;
            return new Box(
                pos.getX() - lower + edgeInset, pos.getY() + surfaceLift,
                pos.getZ() - lower + edgeInset, pos.getX() - lower + radius - edgeInset,
                pos.getY() + surfaceLift + surfaceThickness,
                pos.getZ() - lower + radius - edgeInset);
        }

        Box marker() {
            return new Box(pos.getX() + edgeInset, pos.getY() + surfaceLift,
                pos.getZ() + edgeInset, pos.getX() + 1.0D - edgeInset,
                pos.getY() + surfaceLift + surfaceThickness, pos.getZ() + 1.0D - edgeInset);
        }

        Vec3d center() {
            Box b = box();
            return new Vec3d((b.minX + b.maxX) / 2.0D, (b.minY + b.maxY) / 2.0D,
                (b.minZ + b.maxZ) / 2.0D);
        }
    }
}
