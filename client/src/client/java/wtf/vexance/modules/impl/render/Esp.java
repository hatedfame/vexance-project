package wtf.vexance.modules.impl.render;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.Camera;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import wtf.vexance.config.EspConfig;
import wtf.vexance.config.NametagConfig;
import wtf.vexance.mixin.GameRendererAccessor;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.item.ItemIcons;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;

public final class Esp extends Module {
    private static final int hpLow = 0xFFFF5252;
    private static final int hpHigh = 0xFF50C878;
    private static final int tagBg = 0xB40C0C10;
    private static final int hpTrack = 0x8C000000;
    private static final int enchText = 0xFFE8ECF6;
    private static final int enchShadow = 0xFF0C0D12;
    private static final int infoText = 0xFFF2F4FA;
    private static final int pingMiddle = 0xFFFFD24A;
    private static final float barWidth = 5.5F;
    private static final float stackGap = 5.0F;
    private static final float gearIconSize = 8.0F;
    private static final float gearTextSize = 5.4F;
    private static final float gearTextGap = 2.5F;
    private static final float gearRowHeight = 11.5F;
    private static final float gearRowGap = 1.0F;
    private static final float gearAttachGap = 5.0F;
    private static final float durabilityGap = 0.8F;
    private static final float durabilityBarHeight = 1.2F;
    private static final float effectIconSize = 7.0F;
    private static final float effectTextSize = 5.2F;
    private static final float effectTextGap = 2.5F;
    private static final float effectRowHeight = 9.5F;
    private static final float effectRowGap = 1.0F;
    private static final float effectAttachGap = 3.0F;
    private static final float distanceTextSize = 6.5F;
    private static final float tagTextSize = 7.5F;
    private static final int tagHp = 1;
    private static final int tagPing = 2;
    private static final int maxGearRows = 6;
    private static final int maxEffectRows = 8;
    private static final int pingGoodMax = 80;
    private static final int pingBadMin = 200;
    private static final long infoCacheMillis = 250L;
    private static final int maxCachedEntities = 256;

    private static final EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
        EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static final float previewRatio = 0.7F;
    private static final float previewDurability = 0.65F;
    private static final float previewDistance = 17.0F;
    private static final int previewPing = 42;
    private static final int previewPingColor = hpHigh;
    private static final String previewName = "Игрок";
    private static final String previewHp = "14";
    private static final String previewPingText = previewPing + " мс";
    private static final List<EnchLine> previewGearFallback = List.of(
        new EnchLine(previewStack(Items.DIAMOND_HELMET), "Защита IV"),
        new EnchLine(previewStack(Items.DIAMOND_CHESTPLATE), "Защита IV"),
        new EnchLine(previewStack(Items.DIAMOND_LEGGINGS), "Защита IV"),
        new EnchLine(previewStack(Items.DIAMOND_BOOTS), "Защита IV, Невесомость IV"),
        new EnchLine(previewStack(Items.DIAMOND_SWORD), "Острота V, Прочность III"));
    private static final List<EffectLine> previewEffectsFallback = List.of(
        new EffectLine("speed", "Скорость II", "1:20", false),
        new EffectLine("strength", "Сила I", "0:45", false));

    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static final Vector4f projectedPoint = new Vector4f();
    private static final Map<UUID, PanelInfo> panelInfoCache = new HashMap<>();

    private static float projectedMinX;
    private static float projectedMinY;
    private static float projectedMaxX;
    private static float projectedMaxY;
    private static float clipMinX;
    private static float clipMinY;
    private static float clipMaxX = Float.MAX_VALUE;
    private static float clipMaxY = Float.MAX_VALUE;
    private static final float previewGrid = 10.0F;
    private static float previewOriginX;
    private static float previewOriginY;
    private static boolean previewAlign;

    public Esp() {
        super(7, "Esp", "Обводка сущностей сквозь стены", 0xE26B, false,
            Setting.slider("Дистанция", 16.0F, 128.0F, 1.0F, 64.0F, null),
            Setting.check("HP-бар", true),
            Setting.slider("Толщина", 0.5F, 3.0F, 0.1F, 1.2F, null),
            Setting.check("Цвет по здоровью", true),
            Setting.color("Цвет", 0xFF57A6FF & 0xFFFFFF),
            Setting.check("Броня", true),
            Setting.check("Прочность", true),
            Setting.check("Предмет в руках", true),
            Setting.check("Зачарования", true),
            Setting.check("Эффекты", true),
            Setting.check("Расстояние", false),
            Setting.choice("Стиль рамки", "Классический", "Классический", "Скругленный", "Уголки"),
            Setting.slider("Скругление", 0.0F, 8.0F, 0.5F, 4.0F, null),
            Setting.check("Заливка", false),
            Setting.color("Цвет заливки", 0xFF57A6FF & 0xFFFFFF),
            Setting.slider("Прозрачность заливки", 0.02F, 0.5F, 0.01F, 0.12F, null),
            Setting.check("Скелет", false));
    }

    private Setting settingName(String name) {
        for (Setting setting : settings) {
            if (setting.name.equals(name)) {
                return setting;
            }
        }

        throw new IllegalArgumentException(name);
    }

    private static String selected(Setting setting) {
        return setting.selected.isEmpty() ? setting.options[0] : setting.selected.get(0);
    }

    @Override
    protected void sync() {
        EspConfig.enabled = enabled;
        EspConfig.distance = settingName("Дистанция").number;
        EspConfig.hpBar = settingName("HP-бар").checked;
        EspConfig.thickness = settingName("Толщина").number;
        EspConfig.healthColor = settingName("Цвет по здоровью").checked;
        EspConfig.color = 0xFF000000 | settingName("Цвет").color;
        EspConfig.armor = settingName("Броня").checked;
        EspConfig.durability = settingName("Прочность").checked;
        EspConfig.handItem = settingName("Предмет в руках").checked;
        EspConfig.enchants = settingName("Зачарования").checked;
        EspConfig.effects = settingName("Эффекты").checked;
        EspConfig.distanceText = settingName("Расстояние").checked;
        EspConfig.boxStyle = selected(settingName("Стиль рамки"));
        EspConfig.boxRadius = settingName("Скругление").number;
        EspConfig.fill = settingName("Заливка").checked;
        EspConfig.fillColor = 0xFF000000 | settingName("Цвет заливки").color;
        EspConfig.fillOpacity = settingName("Прозрачность заливки").number;
        EspConfig.skeleton = settingName("Скелет").checked;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!EspConfig.enabled || !renderingScreen(client)) {
            return;
        }

        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();
        Matrix4f matrix = RenderUtil.projection();
        double zoneSq = (double) EspConfig.distance * EspConfig.distance;
        initProjection(client, partial);
        screenClip(width, height);

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof EnderDragonPart || !matchesTargets(entity)) {
                continue;
            }

            if (entity == client.player && !client.gameRenderer.getCamera().isThirdPerson()) {
                continue;
            }

            Vec3d current = entity.getLerpedPos(partial);

            if (current.squaredDistanceTo(cameraPos) > zoneSq) {
                continue;
            }

            float distance = (float) Math.sqrt(current.squaredDistanceTo(cameraPos));
            drawEntity(matrix, entity, current, width, height, distance);
        }
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!EspConfig.enabled || !EspConfig.skeleton || client.world == null || client.player == null) {
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        float partial = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cameraPos = camera.getCameraPos();
        double zoneSq = (double) EspConfig.distance * EspConfig.distance;

        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof EnderDragonPart || !(entity instanceof LivingEntity living)
                || !matchesTargets(entity)) {
                continue;
            }

            if (entity == client.player && !camera.isThirdPerson()) {
                continue;
            }

            Vec3d current = entity.getLerpedPos(partial);

            if (current.squaredDistanceTo(cameraPos) > zoneSq) {
                continue;
            }

            drawSkeleton(living, current, partial, EspConfig.color);
        }
    }

    public static boolean renderingScreen(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            return false;
        }

        Screen screen = client.currentScreen;
        return screen == null || screen instanceof ChatScreen
            || screen instanceof ClickGuiScreenOld || screen instanceof ClickGuiModernScreen;
    }

    public static boolean matchesTargets(Entity entity) {
        if (entity.isInvisible()) {
            return false;
        }

        if (entity instanceof PlayerEntity) {
            return EspConfig.wantsPlayers();
        }

        if (entity instanceof AnimalEntity) {
            return EspConfig.wantsAnimals();
        }

        if (entity instanceof MobEntity) {
            return EspConfig.wantsMobs();
        }

        return false;
    }

    public static void initProjection(MinecraftClient client, float partial) {
        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        Quaternionf rotation = new Quaternionf(camera.getRotation()).conjugate();
        view.rotation(rotation)
            .translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        float fov = ((GameRendererAccessor) client.gameRenderer).invokeGetFov(camera, partial, true);
        float aspect = client.getWindow().getFramebufferWidth()
            / (float) Math.max(client.getWindow().getFramebufferHeight(), 1);
        projection.set(new Matrix4f()
            .perspective((float) Math.toRadians(fov), aspect, 0.05F, 1000.0F)).mul(view);
    }

    public static float[] projectedEntityBox(Entity entity, Vec3d current, float width, float height) {
        Vec3d base = entity.getEntityPos();
        Box box = entity.getBoundingBox();

        if (!projectBox(box, current.x - base.x, current.y - base.y, current.z - base.z,
            width, height)) {
            return null;
        }

        return new float[]{projectedMinX, projectedMinY, projectedMaxX, projectedMaxY};
    }

    public static float[] paddedEntityBox(Entity entity, Vec3d current, float width, float height) {
        float[] bounds = projectedEntityBox(entity, current, width, height);

        if (bounds == null) {
            return null;
        }

        float pad = Math.max(2.0F, (bounds[2] - bounds[0]) * 0.04F);
        return new float[]{bounds[0] - pad, bounds[1] - pad,
            bounds[2] - bounds[0] + pad * 2.0F, bounds[3] - bounds[1] + pad * 2.0F};
    }

    public static void screenClip(float width, float height) {
        previewAlign = false;
        setClip(0.0F, 0.0F, width, height);
    }

    private static void drawEntity(Matrix4f matrix, Entity entity, Vec3d current, float width,
        float height, float distance) {
        previewAlign = false;
        float[] rect = paddedEntityBox(entity, current, width, height);

        if (rect == null || rect[2] < 3.0F || rect[3] < 3.0F) {
            return;
        }

        LivingEntity living = entity instanceof LivingEntity target ? target : null;
        PanelInfo info = panelInfo(entity, living);
        drawFullPanel(matrix, rect[0], rect[1], rect[2], rect[3], edgeColor(entity), info, distance);
    }

    private static void drawFullPanel(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color, PanelInfo info, float distance) {
        screenClip(RenderUtil.scaledWidth(), RenderUtil.scaledHeight());
        drawPanelCore(matrix, boxX, boxY, boxW, boxH, color, info.ratio(), info.gear(),
            info.effects(), distance);
    }

    private static PanelInfo panelInfo(Entity entity, LivingEntity living) {
        if (living == null) {
            return new PanelInfo(-1.0F, List.of(), List.of(), 0L);
        }

        UUID uuid = entity.getUuid();
        long now = System.currentTimeMillis();
        PanelInfo cached = panelInfoCache.get(uuid);

        if (cached != null && now - cached.time() < infoCacheMillis) {
            return cached;
        }

        PanelInfo fresh = buildInfo(living, now);
        panelInfoCache.put(uuid, fresh);
        pruneInfoCache(now);
        return fresh;
    }

    private static PanelInfo buildInfo(LivingEntity living, long now) {
        float max = Math.max(1.0F, living.getMaxHealth());
        float ratio = MathHelper.clamp(
            (living.getHealth() + living.getAbsorptionAmount()) / max, 0.0F, 1.0F);
        List<EnchLine> gear = gearRows(armorStacks(living), handStack(living));
        List<EffectLine> effects = EspConfig.effects ? effectLines(living) : List.of();
        return new PanelInfo(ratio, gear, effects, now);
    }

    private static void pruneInfoCache(long now) {
        if (panelInfoCache.size() <= maxCachedEntities) {
            return;
        }

        panelInfoCache.values().removeIf(info -> now - info.time() > infoCacheMillis);
    }

    public static void drawPreviewPanel(Matrix4f matrix, float previewX, float previewY,
        float previewW, float previewH, float boxX, float boxY, float boxW, float boxH) {
        previewOriginX = previewX;
        previewOriginY = previewY;
        previewAlign = true;
        setClip(previewX, previewY, previewX + previewW, previewY + previewH);
        List<EnchLine> gear = previewGear();
        List<EffectLine> effects = previewEffects();
        float distance = EspConfig.distanceText ? previewDistance : -1.0F;

        drawPanelCore(matrix, boxX, boxY, boxW, boxH, EspConfig.color, previewRatio, gear,
            effects, distance);
        if (EspConfig.skeleton) {
            drawPreviewSkeleton(matrix, boxX, boxY, boxW, boxH, EspConfig.color);
        }
    }

    private static void drawPreviewSkeleton(Matrix4f matrix, float boxX, float boxY, float boxW,
        float boxH, int color) {
        float cx = boxX + boxW * 0.5F;
        float headY = boxY + boxH * 0.1F;
        float neckY = boxY + boxH * 0.28F;
        float pelvisY = boxY + boxH * 0.58F;
        float footY = boxY + boxH * 0.96F;
        float shoulder = boxW * 0.18F;
        float hip = boxW * 0.12F;
        float armY = pelvisY - boxH * 0.05F;
        int lineColor = Ui.withAlpha(color, 235);
        int shadow = Ui.withAlpha(0x000000, 140);
        float[][] bones = new float[][]{
            new float[]{cx, headY, cx, neckY},
            new float[]{cx, neckY, cx, pelvisY},
            new float[]{cx - shoulder, neckY + boxH * 0.02F, cx + shoulder, neckY + boxH * 0.02F},
            new float[]{cx - hip, pelvisY, cx + hip, pelvisY},
            new float[]{cx - shoulder, neckY + boxH * 0.02F, cx - shoulder - boxW * 0.08F, armY},
            new float[]{cx + shoulder, neckY + boxH * 0.02F, cx + shoulder + boxW * 0.08F, armY},
            new float[]{cx - hip, pelvisY, cx - hip - boxW * 0.06F, footY},
            new float[]{cx + hip, pelvisY, cx + hip + boxW * 0.06F, footY}
        };
        for (float[] bone : bones) {
            line(new float[]{bone[0], bone[1]}, new float[]{bone[2], bone[3]}, 1.6F, shadow);
        }
        for (float[] bone : bones) {
            line(new float[]{bone[0], bone[1]}, new float[]{bone[2], bone[3]}, 0.9F, lineColor);
        }
    }

    private static List<EnchLine> previewGear() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null) {
            List<EnchLine> live = gearRows(armorStacks(client.player), handStack(client.player));
            boolean enchanted = false;

            for (EnchLine line : live) {
                enchanted |= !line.text().isEmpty();
            }

            if (!live.isEmpty() && enchanted) {
                return live;
            }
        }

        List<EnchLine> fallback = new ArrayList<>();

        for (EnchLine line : previewGearFallback) {
            boolean armor = line.stack().getItem() != Items.DIAMOND_SWORD;

            if (armor ? EspConfig.armor : EspConfig.handItem) {
                fallback.add(EspConfig.enchants ? line : new EnchLine(line.stack(), ""));
            }
        }

        return fallback;
    }

    private static List<EffectLine> previewEffects() {
        if (!EspConfig.effects) {
            return List.of();
        }

        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null) {
            List<EffectLine> effects = effectLines(client.player);

            if (!effects.isEmpty()) {
                return effects;
            }
        }

        return previewEffectsFallback;
    }

    private static ItemStack previewStack(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.setDamage(Math.round(stack.getMaxDamage() * (1.0F - previewDurability)));
        return stack;
    }

    private static void setClip(float minX, float minY, float maxX, float maxY) {
        clipMinX = minX;
        clipMinY = minY;
        clipMaxX = maxX;
        clipMaxY = maxY;
    }

    private static float clampX(float x, float width) {
        return Math.max(clipMinX, Math.min(clipMaxX - width, x));
    }

    private static float clampY(float y, float height) {
        return Math.max(clipMinY, Math.min(clipMaxY - height, y));
    }

    private static float alignX(float x) {
        return previewAlign
            ? previewOriginX + Math.round((x - previewOriginX) / previewGrid) * previewGrid
            : x;
    }

    private static float alignY(float y) {
        return previewAlign
            ? previewOriginY + Math.round((y - previewOriginY) / previewGrid) * previewGrid
            : y;
    }

    private static void drawPanelCore(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color, float ratio, List<EnchLine> gear, List<EffectLine> effects, float distance) {
        drawBox(matrix, boxX, boxY, boxW, boxH, color);

        if (EspConfig.hpBar && ratio >= 0.0F) {
            float[] bar = barRect(boxX, boxY, boxW, boxH);

            RenderUtil.drawRoundedRect(matrix, bar[0], bar[1], bar[2], bar[3], 0.0F, hpTrack);
            ShapePipeline.outline(matrix, bar[0], bar[1], bar[2], bar[3], 0.0F, 0.5F,
                Ui.withAlpha(0xFFFFFF, 50));

            float fillW = bar[2] - 2.0F;
            float fillH = (bar[3] - 2.0F) * ratio;

            if (fillH > 0.5F) {
                RenderUtil.drawRoundedRect(matrix, bar[0] + 1.0F,
                    bar[1] + bar[3] - 1.0F - fillH, fillW, fillH, 0.0F,
                    Ui.mix(hpLow, hpHigh, ratio));
            }
        }

        MsdfFont font = Msdf.font("comfortaa");
        float[] gearRect = null;
        float[] effectsRect = null;

        if (!gear.isEmpty()) {
            gearRect = gearBounds(font, boxX, boxY, boxW, gear);
            drawGearColumn(matrix, font, gear, gearRect[0], gearRect[1], gearRect[2]);
        }

        if (!effects.isEmpty()) {
            effectsRect = effectsBounds(font, boxX, boxY, boxW, gear, effects);
            drawEffectColumn(matrix, font, effects, effectsRect[0], effectsRect[1], effectsRect[2]);
        }

        if (EspConfig.distanceText && distance >= 0.0F) {
            List<float[]> blockers = new ArrayList<>();

            if (gearRect != null) {
                blockers.add(gearRect);
            }

            if (effectsRect != null) {
                blockers.add(effectsRect);
            }

            drawDistance(matrix, font, boxX, boxY, boxW, boxH, distance, blockers);
        }
    }

    private static void drawBox(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color) {
        boolean rounded = "Скругленный".equals(EspConfig.boxStyle);
        boolean corners = "Уголки".equals(EspConfig.boxStyle);
        float radius = rounded ? EspConfig.boxRadius : 0.0F;
        int outlineColor = Ui.withAlpha(color, 220);

        if (EspConfig.fill) {
            int fillColor = Ui.withAlpha(EspConfig.fillColor,
                Math.round(255.0F * EspConfig.fillOpacity));
            RenderUtil.drawRoundedRect(matrix, boxX, boxY, boxW, boxH, radius, fillColor);
        }

        if (corners) {
            drawCorners(matrix, boxX, boxY, boxW, boxH, outlineColor);
        } else {
            ShapePipeline.outline(matrix, boxX, boxY, boxW, boxH, radius, EspConfig.thickness,
                outlineColor);
        }
    }

    private static void drawCorners(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color) {
        float thickness = EspConfig.thickness;
        float length = Math.min(12.0F, Math.min(boxW, boxH) * 0.25F);

        if (length <= 0.5F) {
            return;
        }

        ShapePipeline.quadRect(matrix, boxX, boxY, length, thickness, color);
        ShapePipeline.quadRect(matrix, boxX, boxY, thickness, length, color);
        ShapePipeline.quadRect(matrix, boxX + boxW - length, boxY, length, thickness, color);
        ShapePipeline.quadRect(matrix, boxX + boxW - thickness, boxY, thickness, length, color);
        ShapePipeline.quadRect(matrix, boxX, boxY + boxH - thickness, length, thickness, color);
        ShapePipeline.quadRect(matrix, boxX, boxY + boxH - length, thickness, length, color);
        ShapePipeline.quadRect(matrix, boxX + boxW - length, boxY + boxH - thickness, length,
            thickness, color);
        ShapePipeline.quadRect(matrix, boxX + boxW - thickness, boxY + boxH - length, thickness,
            length, color);
    }

    private static void drawSkeleton(LivingEntity entity, Vec3d current, float partial, int color) {
        float height = entity.getHeight();
        float width = entity.getWidth();
        float yaw = (float) Math.toRadians(entity.getLerpedYaw(partial));
        Vec3d side = new Vec3d(Math.cos(yaw), 0.0D, Math.sin(yaw));

        Vec3d head = current.add(0.0D, height * 0.93D, 0.0D);
        Vec3d neck = current.add(0.0D, height * 0.76D, 0.0D);
        Vec3d pelvis = current.add(0.0D, height * 0.5D, 0.0D);
        Vec3d leftShoulder = neck.add(side.multiply(width * 0.34D));
        Vec3d rightShoulder = neck.subtract(side.multiply(width * 0.34D));
        Vec3d leftHip = pelvis.add(side.multiply(width * 0.2D));
        Vec3d rightHip = pelvis.subtract(side.multiply(width * 0.2D));
        Vec3d leftHand = leftShoulder.add(0.0D, -height * 0.32D, 0.0D);
        Vec3d rightHand = rightShoulder.add(0.0D, -height * 0.32D, 0.0D);
        Vec3d leftFoot = leftHip.add(0.0D, -height * 0.5D, 0.0D);
        Vec3d rightFoot = rightHip.add(0.0D, -height * 0.5D, 0.0D);

        int lineColor = Ui.withAlpha(color, 235);
        int shadow = Ui.withAlpha(0x000000, 140);
        bone(head, neck, lineColor, shadow);
        bone(neck, pelvis, lineColor, shadow);
        bone(leftShoulder, rightShoulder, lineColor, shadow);
        bone(leftHip, rightHip, lineColor, shadow);
        bone(leftShoulder, leftHand, lineColor, shadow);
        bone(rightShoulder, rightHand, lineColor, shadow);
        bone(leftHip, leftFoot, lineColor, shadow);
        bone(rightHip, rightFoot, lineColor, shadow);
    }

    private static void bone(Vec3d from, Vec3d to, int color, int shadow) {
        GizmoDrawing.line(from, to, shadow, 2.6F).ignoreOcclusion();
        GizmoDrawing.line(from, to, color, 1.4F).ignoreOcclusion();
    }

    private static void line(float[] a, float[] b, float thickness, int color) {
        if (a == null || b == null) {
            return;
        }
        float dx = b[0] - a[0];
        float dy = b[1] - a[1];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5F) {
            return;
        }
        float nx = -dy / len * thickness;
        float ny = dx / len * thickness;
        ShapePipeline.quad(a[0] - nx, a[1] - ny, b[0] - nx, b[1] - ny,
            b[0] + nx, b[1] + ny, a[0] + nx, a[1] + ny, color);
    }

    public static void drawTag(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color, String name, String hpText, String pingText, int pingColor) {
        drawTag(matrix, boxX, boxY, boxW, boxH, color, name, hpText, pingText, pingColor, null, null);
    }

    public static void drawTag(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color, String name, String hpText, String pingText, int pingColor,
        GpuTextureView headTexture) {
        drawTag(matrix, boxX, boxY, boxW, boxH, color, name, hpText, pingText, pingColor, headTexture, null);
    }

    public static void drawTag(Matrix4f matrix, float boxX, float boxY, float boxW, float boxH,
        int color, String name, String hpText, String pingText, int pingColor,
        GpuTextureView headTexture, Entity entity) {
        MsdfFont font = Msdf.font("comfortaa");

        if (font == null || name == null) {
            return;
        }

        String digits = EspConfig.hpText ? hpText : "";
        float[] rect = tagRect(font, name, digits, pingText, boxX, boxY, boxW, boxH,
            headTexture != null);
        String[] texts = tagTexts(name, digits, pingText);
        float[] widths = tagWidths(font, texts);
        float textH = Ui.textHeight(font, tagTextSize);
        float headSize = headTexture == null ? 0.0F : textH + 2.0F;
        float headGap = headTexture == null ? 0.0F : 3.0F;
        float padX = EspConfig.tagBackground ? 4.0F : 0.0F;
        float x = rect[0] + padX;
        float y = rect[1] + (rect[3] - textH) * 0.5F;

        if (EspConfig.tagBackground) {
            RenderUtil.drawRoundedRect(matrix, rect[0], rect[1], rect[2], rect[3], 0.0F, tagBg);
        }

        if (headTexture != null) {
            float headY = rect[1] + (rect[3] - headSize) * 0.5F;
            drawHead(matrix, headTexture, x, headY, headSize);
            x += headSize + headGap;
        }

        for (int part : EspConfig.tagOrder) {
            String text = texts[part];

            if (text.isEmpty()) {
                continue;
            }

            if (part == 0) {
                Text displayName = entity instanceof PlayerEntity player ? player.getName() : Text.literal(text);
                wtf.vexance.irc.IrcNames.drawMinecraftLabel(matrix, font, displayName, x, y,
                    tagTextSize, Ui.withAlpha(tagColor(part, color, pingColor), 255), true);
            } else {
                Msdf.text(matrix, font, text, x, y, tagTextSize,
                    Ui.withAlpha(tagColor(part, color, pingColor), 255));
            }
            x += widths[part];
        }
    }

    private static void drawHead(Matrix4f matrix, GpuTextureView headTexture, float x, float y,
        float size) {
        ImagePipeline.drawRegion(headTexture, matrix, x, y, size, size,
            0.125F, 0.125F, 0.25F, 0.25F, 1.0F, 1.0F, FilterMode.NEAREST);
        ImagePipeline.drawRegion(headTexture, matrix, x, y, size, size,
            0.625F, 0.125F, 0.75F, 0.25F, 1.0F, 1.0F, FilterMode.NEAREST);
    }

    private static String[] tagTexts(String name, String digits, String extra) {
        return new String[]{name, digits.isEmpty() ? "" : "  " + digits,
            extra.isEmpty() ? "" : "  " + extra};
    }

    private static float[] tagWidths(MsdfFont font, String[] texts) {
        float[] widths = new float[texts.length];

        for (int index = 0; index < texts.length; index++) {
            if (texts[index].isEmpty()) {
                widths[index] = 0.0F;
                continue;
            }
            if (index == 0 && wtf.vexance.irc.IrcNames.isMarkedName(texts[index])) {
                widths[index] = wtf.vexance.irc.IrcNames.labelWidth(font, texts[index], tagTextSize);
            } else {
                widths[index] = Msdf.width(font, texts[index], tagTextSize);
            }
        }

        return widths;
    }

    private static int tagColor(int part, int color, int pingColor) {
        return switch (part) {
            case tagHp -> hpLow;
            case tagPing -> pingColor;
            default -> color;
        };
    }

    private static float[] tagRect(MsdfFont font, String name, String digits, String extra,
        float boxX, float boxY, float boxW, float boxH, boolean head) {
        float textH = Ui.textHeight(font, tagTextSize);
        float textW = 0.0F;

        for (float width : tagWidths(font, tagTexts(name, digits, extra))) {
            textW += width;
        }

        float headSize = head ? textH + 2.0F : 0.0F;
        float headGap = head ? 3.0F : 0.0F;
        float contentW = textW + headSize + headGap;
        float padX = EspConfig.tagBackground ? 8.0F : 0.0F;
        float w = contentW + padX;
        float h = EspConfig.tagBackground ? textH + 5.0F : Math.max(textH, headSize);
        h = Math.max(h, headSize);
        float preferredX = boxX + boxW * 0.5F - w * 0.5F + EspConfig.tagOffsetX;
        float above = boxY - h - 4.0F + EspConfig.tagOffsetY;
        float below = boxY + boxH + stackGap + EspConfig.tagOffsetY;
        float preferredY = above;

        if (above < clipMinY && below + h <= clipMaxY) {
            preferredY = below;
        }

        return new float[]{clampX(alignX(preferredX), w), clampY(alignY(preferredY), h), w, h};
    }

    private static List<ItemStack> armorStacks(LivingEntity living) {
        return living == null || !EspConfig.armor ? List.of() : equippedArmor(living);
    }

    private static List<ItemStack> equippedArmor(LivingEntity living) {
        if (living == null) {
            return List.of();
        }

        List<ItemStack> stacks = new ArrayList<>();

        for (EquipmentSlot slot : armorSlots) {
            ItemStack stack = living.getEquippedStack(slot);

            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }

        return stacks;
    }

    private static ItemStack handStack(LivingEntity living) {
        return living == null || !EspConfig.handItem ? ItemStack.EMPTY : equippedHand(living);
    }

    private static ItemStack equippedHand(LivingEntity living) {
        return living == null ? ItemStack.EMPTY
            : living.getEquippedStack(EquipmentSlot.MAINHAND);
    }

    private static void drawGearColumn(Matrix4f matrix, MsdfFont font, List<EnchLine> gear,
        float left, float top, float width) {
        float textH = Ui.textHeight(font, gearTextSize);
        int limit = Math.min(gear.size(), maxGearRows);

        for (int index = 0; index < limit; index++) {
            EnchLine line = gear.get(index);
            float rowTop = top + index * (gearRowHeight + gearRowGap);
            ItemStack stack = line.stack();
            drawIcon(matrix, stack, left, rowTop, gearIconSize);

            if (EspConfig.durability && stack.isDamageable()) {
                drawDurability(matrix, stack, left, rowTop + gearIconSize + durabilityGap,
                    gearIconSize);
            }

            if (line.text().isEmpty()) {
                continue;
            }

            float textX = left + gearIconSize + gearTextGap;
            float textY = rowTop + (gearIconSize - textH) * 0.5F;
            Msdf.text(matrix, font, line.text(), textX + 1.0F, textY + 1.0F, gearTextSize,
                Ui.withAlpha(enchShadow, 200));
            Msdf.text(matrix, font, line.text(), textX, textY, gearTextSize,
                Ui.withAlpha(enchText, 240));
        }
    }

    private static void drawEffectColumn(Matrix4f matrix, MsdfFont font, List<EffectLine> effects,
        float left, float top, float width) {
        float textH = Ui.textHeight(font, effectTextSize);
        int limit = Math.min(effects.size(), maxEffectRows);

        for (int index = 0; index < limit; index++) {
            EffectLine line = effects.get(index);
            float rowTop = top + index * (effectRowHeight + effectRowGap);
            drawEffectIcon(matrix, line.effectId(), left,
                rowTop + (effectRowHeight - effectIconSize) * 0.5F);
            float textX = left + effectIconSize + effectTextGap;
            float textY = rowTop + (effectRowHeight - textH) * 0.5F;
            Msdf.text(matrix, font, line.text(), textX + 1.0F, textY + 1.0F, effectTextSize,
                Ui.withAlpha(enchShadow, 200));
            Msdf.text(matrix, font, line.text(), textX, textY, effectTextSize,
                Ui.withAlpha(line.low() ? hpLow : enchText, 240));
            float timeW = Msdf.width(font, line.time(), effectTextSize);
            float timeX = left + width - timeW;
            Msdf.text(matrix, font, line.time(), timeX + 1.0F, textY + 1.0F, effectTextSize,
                Ui.withAlpha(enchShadow, 200));
            Msdf.text(matrix, font, line.time(), timeX, textY, effectTextSize,
                Ui.withAlpha(line.low() ? hpLow : pingMiddle, 220));
        }
    }

    private static void drawEffectIcon(Matrix4f matrix, String effectId, float x, float y) {
        GpuTextureView texture = ImagePipeline.load(
            Identifier.of("minecraft", "textures/mob_effect/" + effectId + ".png"));

        if (texture != null) {
            ImagePipeline.drawTexture(texture, matrix, x, y, effectIconSize, effectIconSize,
                2.0F, 1.0F);
            return;
        }

        RenderUtil.drawRoundedRect(matrix, x, y, effectIconSize, effectIconSize, 2.0F,
            hpTrack);
    }

    private static float gearWidth(MsdfFont font, List<EnchLine> gear) {
        if (font == null || gear.isEmpty()) {
            return 0.0F;
        }

        float width = gearIconSize;

        for (EnchLine line : gear) {
            if (!line.text().isEmpty()) {
                width = Math.max(width, gearIconSize + gearTextGap
                    + Msdf.width(font, line.text(), gearTextSize));
            }
        }

        return width;
    }

    private static float gearHeight(List<EnchLine> gear) {
        int rows = Math.min(gear.size(), maxGearRows);

        if (rows <= 0) {
            return 0.0F;
        }

        return rows * gearRowHeight + (rows - 1) * gearRowGap;
    }

    private static float effectsWidth(MsdfFont font, List<EffectLine> effects) {
        if (font == null || effects.isEmpty()) {
            return 0.0F;
        }

        float width = effectIconSize;

        for (EffectLine line : effects) {
            float row = effectIconSize + effectTextGap
                + Msdf.width(font, line.text(), effectTextSize) + 8.0F
                + Msdf.width(font, line.time(), effectTextSize);
            width = Math.max(width, row);
        }

        return width;
    }

    private static float effectsHeight(List<EffectLine> effects) {
        int rows = Math.min(effects.size(), maxEffectRows);

        if (rows <= 0) {
            return 0.0F;
        }

        return rows * effectRowHeight + (rows - 1) * effectRowGap;
    }

    private static float attachLeft(float boxX, float boxW, float width, float offsetX) {
        float right = boxX + boxW + gearAttachGap + offsetX;
        float left = boxX - gearAttachGap - width + offsetX;
        boolean rightFits = right + width <= clipMaxX - 1.0F;
        boolean leftFits = left >= clipMinX + 1.0F;

        if (rightFits) {
            return clampX(alignX(right), width);
        }

        if (leftFits) {
            return clampX(alignX(left), width);
        }

        float rightRoom = clipMaxX - right - width;
        float leftRoom = left - clipMinX;
        return rightRoom >= leftRoom ? clampX(alignX(right), width) : clampX(alignX(left), width);
    }

    private static float[] gearBounds(MsdfFont font, float boxX, float boxY, float boxW,
        List<EnchLine> gear) {
        float width = gearWidth(font, gear);
        float height = gearHeight(gear);
        return new float[]{attachLeft(boxX, boxW, width, EspConfig.gearOffsetX),
            clampY(alignY(boxY + EspConfig.gearOffsetY), height), width, height};
    }

    private static float[] effectsBounds(MsdfFont font, float boxX, float boxY, float boxW,
        List<EnchLine> gear, List<EffectLine> effects) {
        float width = effectsWidth(font, effects);
        float height = effectsHeight(effects);
        float top = boxY + EspConfig.effectsOffsetY;
        float[] result = new float[]{attachLeft(boxX, boxW, width, EspConfig.effectsOffsetX),
            clampY(alignY(top), height), width, height};

        if (gear.isEmpty()) {
            return result;
        }

        float[] gearRect = gearBounds(font, boxX, boxY, boxW, gear);

        if (!rectsOverlap(result, gearRect)) {
            return result;
        }

        float shifted = gearRect[1] + gearRect[3] + effectAttachGap - result[1];
        result[1] = clampY(alignY(result[1] + Math.max(0.0F, shifted)), height);

        if (!rectsOverlap(result, gearRect)) {
            return result;
        }

        float otherSide = gearRect[0] + gearRect[2] < boxX + boxW * 0.5F
            ? boxX + boxW + gearAttachGap + EspConfig.effectsOffsetX
            : boxX - gearAttachGap - width + EspConfig.effectsOffsetX;
        result[0] = clampX(alignX(otherSide), width);
        return result;
    }

    private static void drawDurability(Matrix4f matrix, ItemStack stack, float x, float y,
        float width) {
        int max = Math.max(1, stack.getMaxDamage());
        float fill = 1.0F - stack.getDamage() / (float) max;

        RenderUtil.drawRoundedRect(matrix, x, y, width, durabilityBarHeight, 0.0F, hpTrack);

        float fillW = width * fill;

        if (fillW > 0.3F) {
            RenderUtil.drawRoundedRect(matrix, x, y, fillW, durabilityBarHeight, 0.0F,
                Ui.mix(hpLow, hpHigh, fill));
        }
    }

    private static void drawIcon(Matrix4f matrix, ItemStack stack, float x, float y, float size) {
        ItemIcons.draw(matrix, stack, x, y, size);
    }

    private static List<EnchLine> gearRows(List<ItemStack> armor, ItemStack hand) {
        List<EnchLine> rows = new ArrayList<>();

        for (ItemStack stack : armor) {
            rows.add(new EnchLine(stack, enchantText(stack)));
        }

        if (!hand.isEmpty()) {
            rows.add(new EnchLine(hand, enchantText(hand)));
        }

        return rows;
    }

    private static String enchantText(ItemStack stack) {
        if (!EspConfig.enchants) {
            return "";
        }

        ItemEnchantmentsComponent ench = stack.get(DataComponentTypes.ENCHANTMENTS);

        if (ench == null || ench.isEmpty()) {
            return "";
        }

        StringBuilder text = new StringBuilder();
        boolean first = true;

        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> entry
            : ench.getEnchantmentEntries()) {
            if (!first) {
                text.append(", ");
            }

            text.append(Enchantment.getName(entry.getKey(), entry.getIntValue()).getString());
            first = false;
        }

        return text.toString();
    }

    private static List<EffectLine> effectLines(LivingEntity living) {
        List<EffectLine> effects = new ArrayList<>();

        if (living == null) {
            return effects;
        }

        List<StatusEffectInstance> active = new ArrayList<>(living.getStatusEffects());
        active.sort((left, right) -> Integer.compare(right.getDuration(), left.getDuration()));

        for (StatusEffectInstance instance : active) {
            if (instance.isAmbient() && instance.getDuration() > 6000) {
                continue;
            }

            StatusEffect type = instance.getEffectType().value();
            Identifier id = Registries.STATUS_EFFECT.getId(type);

            if (id == null) {
                continue;
            }

            int remaining = Math.max(0, instance.getDuration());

            if (remaining <= 0) {
                continue;
            }

            effects.add(new EffectLine(id.getPath(), effectText(instance),
                shortTime(remaining), remaining <= 100));
        }

        return effects;
    }

    private static String effectText(StatusEffectInstance instance) {
        String id = Registries.STATUS_EFFECT.getId(instance.getEffectType().value()).getPath();
        String name = Text.translatable("effect.minecraft." + id).getString();
        int level = instance.getAmplifier() + 1;
        return level <= 1 ? name : name + " " + roman(level);
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            default -> "X";
        };
    }

    private static String shortTime(int ticks) {
        long seconds = ticks / 20L;
        return seconds / 60L + ":" + String.format("%02d", seconds % 60L);
    }

    public static int ping(PlayerEntity player) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.getNetworkHandler() == null) {
            return -1;
        }

        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(player.getUuid());
        return entry == null ? -1 : Math.max(0, entry.getLatency());
    }

    public static int pingColor(int latency) {
        if (latency < pingGoodMax) {
            return hpHigh;
        }

        return latency < pingBadMin ? pingMiddle : hpLow;
    }

    private static void drawDistance(Matrix4f matrix, MsdfFont font, float boxX, float boxY,
        float boxW, float boxH, float distance, List<float[]> blockers) {
        if (font == null) {
            return;
        }

        String text = Integer.toString(Math.round(distance)) + " м";
        float textH = Ui.textHeight(font, distanceTextSize);
        float[] rect = distanceRect(font, boxX, boxY, boxW, boxH, text, blockers);

        RenderUtil.drawRoundedRect(matrix, rect[0], rect[1], rect[2], rect[3], 0.0F, tagBg);
        Msdf.text(matrix, font, text, rect[0] + 4.0F, rect[1] + (rect[3] - textH) * 0.5F,
            distanceTextSize, Ui.withAlpha(infoText, 255));
    }

    private static float[] distanceRect(MsdfFont font, float boxX, float boxY, float boxW,
        float boxH, String text, List<float[]> blockers) {
        float textH = Ui.textHeight(font, distanceTextSize);
        float w = Msdf.width(font, text, distanceTextSize) + 8.0F;
        float h = textH + 5.0F;
        float preferredX = boxX + boxW * 0.5F - w * 0.5F + EspConfig.distanceOffsetX;
        float preferredY = boxY + boxH + stackGap + EspConfig.distanceOffsetY;
        float preferredYFlipped = boxY - h - stackGap + EspConfig.distanceOffsetY;
        float[] rect = new float[]{clampX(alignX(preferredX), w), clampY(alignY(preferredY), h),
            w, h};

        if (rect[1] + rect[3] > clipMaxY && preferredYFlipped >= clipMinY) {
            rect[1] = clampY(alignY(preferredYFlipped), h);
        }

        rect = avoidBlockers(rect, blockers);
        rect[0] = clampX(rect[0], rect[2]);
        rect[1] = clampY(rect[1], rect[3]);
        return rect;
    }

    private static float[] avoidBlockers(float[] rect, List<float[]> blockers) {
        float[] result = rect.clone();

        if (blockers.isEmpty()) {
            return result;
        }

        for (int iteration = 0; iteration < 8; iteration++) {
            boolean moved = false;

            for (float[] blocker : blockers) {
                if (!rectsOverlap(result, blocker)) {
                    continue;
                }

                result[1] = Math.max(result[1], blocker[1] + blocker[3] + stackGap);
                moved = true;
            }

            if (!moved) {
                break;
            }
        }

        return result;
    }

    private static boolean rectsOverlap(float[] first, float[] second) {
        return first[0] < second[0] + second[2] && first[0] + first[2] > second[0]
            && first[1] < second[1] + second[3] && first[1] + first[3] > second[1];
    }

    private static float[] barRect(float boxX, float boxY, float boxW, float boxH) {
        float inset = 2.0F;
        float availableH = Math.max(4.0F, boxH - inset * 2.0F);
        float barHeight = Math.max(4.0F, availableH * 0.65F);
        float minX = boxX + inset;
        float maxX = boxX + Math.max(inset, boxW - inset - barWidth);
        float minY = boxY + inset;
        float maxY = boxY + Math.max(inset, boxH - inset - barHeight);
        float baseX = minX;
        float baseY = minY + (availableH - barHeight) * 0.5F;
        float x = clampRange(baseX + EspConfig.hpOffsetX, minX, maxX);
        float y = clampRange(baseY + EspConfig.hpOffsetY, minY, maxY);
        return new float[]{x, y, barWidth, barHeight};
    }

    private static float clampRange(float value, float min, float max) {
        return Math.max(min, Math.min(Math.max(min, max), value));
    }

    public static String previewTagName() {
        return previewName;
    }

    public static String previewTagHp() {
        return EspConfig.hpText ? previewHp : "";
    }

    public static String previewTagPing() {
        return EspConfig.ping ? previewPingText : "";
    }

    public static int previewTagPingColor() {
        return previewPingColor;
    }

    public static int previewTagColor() {
        return EspConfig.color;
    }

    public static float[] previewClip() {
        return new float[]{clipMinX, clipMinY, clipMaxX, clipMaxY};
    }

    public static float[] previewClassicTagRect(float boxX, float boxY, float boxW, float boxH) {
        if (!NametagConfig.enabled) {
            return null;
        }

        MsdfFont font = Msdf.font("comfortaa");

        if (font == null) {
            return null;
        }

        String digits = EspConfig.hpText ? previewHp : "";
        String extra = EspConfig.ping ? previewPingText : "";
        return tagRect(font, previewName, digits, extra, boxX, boxY, boxW, boxH, false);
    }

    public static float[] previewClassicPartRect(int part, float boxX, float boxY, float boxW,
        float boxH) {
        if (!NametagConfig.enabled) {
            return null;
        }

        MsdfFont font = Msdf.font("comfortaa");

        if (font == null) {
            return null;
        }

        String digits = EspConfig.hpText ? previewHp : "";
        String extra = EspConfig.ping ? previewPingText : "";
        String[] texts = tagTexts(previewName, digits, extra);

        if (texts[part].isEmpty()) {
            return null;
        }

        float[] widths = tagWidths(font, texts);
        float[] rect = tagRect(font, previewName, digits, extra, boxX, boxY, boxW, boxH, false);
        float textH = Ui.textHeight(font, tagTextSize);
        float x = rect[0] + (EspConfig.tagBackground ? 4.0F : 0.0F);
        float y = rect[1] + (EspConfig.tagBackground ? (rect[3] - textH) * 0.5F : 0.0F);

        for (int index : EspConfig.tagOrder) {
            if (index == part) {
                return new float[]{x, y, widths[part], textH};
            }

            x += widths[index];
        }

        return null;
    }

    public static void swapTagParts(int first, int second) {
        if (first == second || first < 0 || second < 0 || first > 2 || second > 2) {
            return;
        }

        int[] order = EspConfig.tagOrder;
        int firstIndex = -1;
        int secondIndex = -1;

        for (int index = 0; index < order.length; index++) {
            if (order[index] == first) {
                firstIndex = index;
            }

            if (order[index] == second) {
                secondIndex = index;
            }
        }

        if (firstIndex < 0 || secondIndex < 0) {
            return;
        }

        int stored = order[firstIndex];
        order[firstIndex] = order[secondIndex];
        order[secondIndex] = stored;
    }

    public static float[] previewGearRect(float boxX, float boxY, float boxW, float boxH) {
        List<EnchLine> gear = previewGear();
        MsdfFont font = Msdf.font("comfortaa");

        if (gear.isEmpty() || font == null) {
            return null;
        }

        return gearBounds(font, boxX, boxY, boxW, gear);
    }

    public static float[] previewEffectsRect(float boxX, float boxY, float boxW, float boxH) {
        List<EffectLine> effects = previewEffects();
        MsdfFont font = Msdf.font("comfortaa");

        if (effects.isEmpty() || font == null) {
            return null;
        }

        return effectsBounds(font, boxX, boxY, boxW, previewGear(), effects);
    }

    public static float[] previewBarRect(float boxX, float boxY, float boxW, float boxH) {
        return EspConfig.hpBar ? barRect(boxX, boxY, boxW, boxH) : null;
    }

    public static float[] previewDistanceRect(float boxX, float boxY, float boxW, float boxH) {
        if (!EspConfig.distanceText) {
            return null;
        }

        MsdfFont font = Msdf.font("comfortaa");

        if (font == null) {
            return null;
        }

        String text = Integer.toString(Math.round(previewDistance)) + " м";
        List<float[]> blockers = new ArrayList<>();
        float[] gearRect = previewGearRect(boxX, boxY, boxW, boxH);

        if (gearRect != null) {
            blockers.add(gearRect);
        }

        float[] effectsRect = previewEffectsRect(boxX, boxY, boxW, boxH);

        if (effectsRect != null) {
            blockers.add(effectsRect);
        }

        return distanceRect(font, boxX, boxY, boxW, boxH, text, blockers);
    }

    public static String name(Entity entity) {
        return entity.getDisplayName() != null ? entity.getDisplayName().getString() : "?";
    }

    public static String fastHp(float value) {
        if (value == Math.floor(value) && !Float.isInfinite(value)) {
            return Integer.toString((int) value);
        }

        int tenth = Math.round(value * 10.0F);
        return (tenth / 10) + "." + Math.abs(tenth % 10);
    }

    private static boolean projectBox(Box box, double offsetX, double offsetY, double offsetZ,
        float width, float height) {
        projectedMinX = Float.MAX_VALUE;
        projectedMinY = Float.MAX_VALUE;
        projectedMaxX = -Float.MAX_VALUE;
        projectedMaxY = -Float.MAX_VALUE;

        for (int index = 0; index < 8; index++) {
            if (!projectCorner((index & 4) == 0 ? box.minX + offsetX : box.maxX + offsetX,
                (index & 2) == 0 ? box.minY + offsetY : box.maxY + offsetY,
                (index & 1) == 0 ? box.minZ + offsetZ : box.maxZ + offsetZ, width, height)) {
                return false;
            }
        }

        return true;
    }

    private static boolean projectCorner(double x, double y, double z, float width, float height) {
        projectedPoint.set((float) x, (float) y, (float) z, 1.0F).mul(projection);

        if (projectedPoint.w <= 0.05F) {
            return false;
        }

        float screenX = (projectedPoint.x / projectedPoint.w * 0.5F + 0.5F) * width;
        float screenY = (1.0F - (projectedPoint.y / projectedPoint.w * 0.5F + 0.5F)) * height;
        projectedMinX = Math.min(projectedMinX, screenX);
        projectedMinY = Math.min(projectedMinY, screenY);
        projectedMaxX = Math.max(projectedMaxX, screenX);
        projectedMaxY = Math.max(projectedMaxY, screenY);
        return true;
    }

    public static int edgeColor(Entity entity) {
        if (EspConfig.healthColor && entity instanceof LivingEntity living) {
            float max = Math.max(1.0F, living.getMaxHealth());
            return healthTint(MathHelper.clamp(living.getHealth() / max, 0.0F, 1.0F));
        }

        return EspConfig.color;
    }

    private static int healthTint(float fraction) {
        return fraction > 0.5F
            ? Ui.mix(0xFFFFFF55, 0xFF55FF55, (fraction - 0.5F) * 2.0F)
            : Ui.mix(0xFFFF5555, 0xFFFFFF55, fraction * 2.0F);
    }

    private record PanelInfo(float ratio, List<EnchLine> gear, List<EffectLine> effects, long time) {
    }

    private record EnchLine(ItemStack stack, String text) {
    }

    private record EffectLine(String effectId, String text, String time, boolean low) {
    }
}
