package wtf.vexance.modules.impl.render;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import wtf.vexance.helpers.tracers.Lines;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.modules.impl.combat.Aura;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.item.ItemIcons;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;

public final class TargetEsp extends Module {
    private static final int modeSetting = 0;
    private static final int colorSetting = 1;
    private static final int markerSizeSetting = 2;
    private static final int boltCountSetting = 3;
    private static final int boltWidthSetting = 4;
    private static final int hurtColorSetting = 5;
    private static final int opacitySetting = 6;
    private static final int spinSetting = 7;
    private static final int markerSkinSetting = 8;
    private static final int bloomCountSetting = 9;
    private static final int bloomSizeSetting = 10;
    private static final int bloomSpeedSetting = 11;
    private static final int swordSpeedSetting = 12;
    private static final String markerMode = "Маркер";
    private static final String ringMode = "Кольцо";
    private static final String ghostsMode = "Призраки";
    private static final String constellationMode = "Созвездие";
    private static final String bloomMode = "Bloom";
    private static final String swordsMode = "Мечи";
    private static final String lightningMode = "Молнии";
    private static final String maximizeSkin = "Максимайз";
    private static final String markerSkinName = "Маркер";
    private static final String targetSkinName = "Цель";
    private static final String targetNSkinName = "TargetN";
    private static final String targetN2SkinName = "TargetN2";
    private static final String maximizeGlyph = "\uE408";
    private static final Identifier markerTextureId =
        Identifier.of("vexance", "textures/targetesp/marker.png");
    private static final Identifier targetTextureId =
        Identifier.of("vexance", "textures/targetesp/target.png");
    private static final Identifier targetNTextureId =
        Identifier.of("vexance", "textures/targetesp/targetn.png");
    private static final Identifier targetN2TextureId =
        Identifier.of("vexance", "textures/targetesp/targetn2.png");
    private static final Identifier ghostTextureId =
        Identifier.of("vexance", "textures/targetesp/ghost.png");
    private static final Identifier glowTextureId =
        Identifier.of("vexance", "textures/helpers/glow.png");
    private static final Identifier starTextureId =
        Identifier.of("vexance", "textures/targetesp/star.png");
    private static final float markerBoxFactor = 0.38F;
    private static final float markerReferenceSize = 30.0F;
    private static final float glowRadiusFactor = 0.55F;
    private static final float glowPower = 0.5F;
    private static final int glowAlpha = 51;
    private static final float markerAppearSpeed = 9.0F;
    private static final float markerFadeThreshold = 0.02F;
    private static final float markerAppearSizeBase = 0.85F;
    private static final float markerAppearSizeScale = 0.15F;
    private static final int hurtRed = 0xFFFF3C3C;
    private static final float appearSpeed = 8.0F;
    private static final float outerThickness = 2.6F;
    private static final float midThickness = 1.6F;
    private static final float coreThickness = 0.7F;
    private static final float nodePointSize = 0.06F;
    private static final int outerAlpha = 45;
    private static final int midAlpha = 95;
    private static final int coreAlpha = 235;
    private static final int nodeAlpha = 120;
    private static final float circleStepRate = 0.06F;
    private static final float circleSpeedLimit = 25.0F;
    private static final float circleSpeedAccel = 0.5F;
    private static final float circleStepSpeedFactor = 8.0E-4F;
    private static final int ringSegments = 64;
    private static final int ringRows = 3;
    private static final float ringRowAlphaStep = 0.4F;
    private static final float ringHurtPulse = 0.18F;
    private static final int ghostLanes = 3;
    private static final int ghostTrailParticles = 30;
    private static final int ghostHistorySize = 256;
    private static final long ghostParticleDelayMs = 18L;
    private static final float ghostOrbitRadius = 0.72F;
    private static final float ghostSizeBase = 0.27F;
    private static final float ghostSizeTrail = 0.16F;
    private static final float ghostPerspectiveFactor = 0.105F;
    private static final float ghostMinPerspectiveSize = 7.0F;
    private static final float ghostMaxPerspectiveSize = 25.0F;
    private static final int maxBloomParticles = 64;
    private static final float bloomWideScale = 1.55F;
    private static final float bloomWideAlpha = 0.43F;
    private static final float bloomCoreAlpha = 0.86F;
    private static final float bloomPixelScale = 320.0F;
    private static final float bloomMinPixel = 2.5F;
    private static final float bloomMaxPixel = 15.0F;
    private static final int bloomHurtRed = 0xFFFF5569;
    private static final int constellationStars = 8;
    private static final float constellationSpeed = 1.0F;
    private static final float constellationOrbitFactor = 1.2F;
    private static final float constellationPointSize = 0.27F;
    private static final float constellationGlow = 0.5F;
    private static final float constellationLineAlpha = 0.55F;
    private static final float constellationLineHalfWidth = 0.8F;
    private static final float constellationPixelScale = 34.0F;
    private static final float constellationMinPixel = 4.0F;
    private static final float constellationMaxPixel = 16.0F;
    private static final int maxSwords = 12;
    private static final float swordsTau = (float) (Math.PI * 2.0);
    private static final int swordCountDefault = 8;
    private static final float swordRadiusFactor = 1.0F;
    private static final float swordSizeFactor = 1.0F;
    private static final float swordBobAmp = 0.12F;
    private static final float swordRadiusPadding = 0.35F;
    private static final float swordHalfWidthFactor = 0.20F;
    private static final float swordHalfHeightFactor = 0.40F;
    private static final float swordGlowScale = 1.35F;
    private static final float swordGlowAlpha = 0.43F;
    private static final float swordPixelScale = 300.0F;
    private static final float swordMinPixel = 4.0F;
    private static final float swordMaxPixel = 30.0F;
    private static final int swordHurtRed = 0xFFFF4178;
    private static final BloomSeed[] bloomSeeds = createBloomSeeds();

    private final List<Bolt> bolts = new ArrayList<>();
    private final Vector4f projectedPoint = new Vector4f();
    private final ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);
    private final Vec3d[] ghostHistory = new Vec3d[ghostHistorySize];
    private final long[] ghostHistoryTimes = new long[ghostHistorySize];
    private final SwordState[] swordStates = new SwordState[maxSwords];
    private final Vec3d[] swordWorld = new Vec3d[maxSwords];
    private final int[] swordColors = new int[maxSwords];
    private final float[] swordRolls = new float[maxSwords];
    private float appearValue;
    private float frameSeconds;
    private float markerAppear;
    private LivingEntity markerLastTarget;
    private long markerLastFrameNanos;
    private LivingEntity lastTarget;
    private Vec3d lastTargetPos;
    private long lastAttackTimeMs;
    private LivingEntity lastAttacked;
    private long lastBoltSpawnMs;
    private long lastFrameNanos;
    private float circleStep;
    private float circleSpeed;
    private boolean reverseSpeed;
    private double smoothY;
    private double smoothY2;
    private int ghostHistoryCursor = -1;
    private int ghostHistoryCount;
    private LivingEntity ghostTrackedTarget;
    private long ghostEpochMs;
    private LivingEntity swordTarget;
    private int swordPrevHurt;
    private long swordLastUpdate;
    private float swordHalfW;
    private float swordHalfH;

    {
        for (int index = 0; index < maxSwords; index++) {
            swordStates[index] = new SwordState();
            swordWorld[index] = Vec3d.ZERO;
        }
    }

    private record Bolt(List<Vec3d> points, List<List<Vec3d>> branches, long spawnMs,
        long lifeMs, float phase) {
    }

    private record BloomSeed(float heightBase, float radiusFactor, float angleOffset,
        float orbitSpeed, float verticalSpeed, float pulseSpeed, float pulsePhase,
        float spinSpeed, float spinSeed, float sizeFactor, float radialFreq,
        float radialAmp) {
    }

    private static final class SwordState {
        private double x;
        private double y;
        private double z;
        private double vx;
        private double vy;
        private double vz;
        private float roll;
        private boolean initialized;
    }

    private static BloomSeed[] createBloomSeeds() {
        BloomSeed[] seeds = new BloomSeed[maxBloomParticles];

        for (int index = 0; index < maxBloomParticles; index++) {
            long seed = (long) index * 2654435761L + 987654321L;
            Random random = new Random(seed);
            float heightBase = (float) index / maxBloomParticles
                + (random.nextFloat() - 0.5F) * 0.06F;
            float radiusFactor = 0.45F + random.nextFloat() * 0.55F;
            float angleOffset = random.nextFloat() * (float) (Math.PI * 2.0);
            float direction = index % 2 == 0 ? 1.0F : -1.0F;
            seeds[index] = new BloomSeed(
                heightBase,
                radiusFactor,
                angleOffset,
                direction * (0.8F + random.nextFloat() * 1.2F),
                0.25F + random.nextFloat() * 0.45F,
                2.0F + random.nextFloat() * 3.5F,
                random.nextFloat() * (float) (Math.PI * 2.0),
                (random.nextFloat() - 0.5F) * 90.0F,
                random.nextFloat() * 360.0F,
                0.75F + random.nextFloat() * 0.5F,
                1.2F + random.nextFloat() * 2.0F,
                0.04F + random.nextFloat() * 0.09F);
        }

        return seeds;
    }

    public TargetEsp() {
        super(5, "TargetESP",
            "Маркер, кольцо, призраки, созвездие, bloom, мечи или молнии на цели", 0xE211, false,
            Setting.choice("Режим", "Маркер", "Маркер", "Кольцо", "Призраки", "Созвездие",
                "Bloom", "Мечи", "Молнии"),
            Setting.color("Цвет", 0x55FFFF),
            Setting.slider("Размер маркера", 12.0F, 64.0F, 2.0F, 30.0F, "px"),
            Setting.slider("Молний", 1.0F, 10.0F, 1.0F, 4.0F, null),
            Setting.slider("Толщина молний", 0.5F, 2.5F, 0.1F, 1.0F, null),
            Setting.check("Красный при ударе", true),
            Setting.slider("Прозрачность", 0.1F, 1.0F, 0.05F, 1.0F, null),
            Setting.check("Кручение маркера", true),
            Setting.choice("Скин маркера", maximizeSkin, maximizeSkin, markerSkinName,
                targetSkinName, targetNSkinName, targetN2SkinName),
            Setting.slider("Количество", 12.0F, 64.0F, 2.0F, 36.0F, null),
            Setting.slider("Размер", 0.08F, 0.5F, 0.02F, 0.2F, null),
            Setting.slider("Скорость", 0.2F, 3.0F, 0.1F, 1.0F, null),
            Setting.slider("Скорость", 200.0F, 4000.0F, 50.0F, 1200.0F, null));

        settings.get(markerSizeSetting).visibleWhen(() -> isMode(markerMode));
        settings.get(boltCountSetting).visibleWhen(() -> isMode(lightningMode));
        settings.get(boltWidthSetting).visibleWhen(() -> isMode(lightningMode));
        settings.get(opacitySetting).visibleWhen(() -> isMode(markerMode));
        settings.get(spinSetting).visibleWhen(() -> isMode(markerMode));
        settings.get(markerSkinSetting).visibleWhen(() -> isMode(markerMode));
        settings.get(bloomCountSetting).visibleWhen(() -> isMode(bloomMode));
        settings.get(bloomSizeSetting).visibleWhen(() -> isMode(bloomMode));
        settings.get(bloomSpeedSetting).visibleWhen(() -> isMode(bloomMode));
        settings.get(swordSpeedSetting).visibleWhen(() -> isMode(swordsMode));
    }

    @Override
    public void onAttack(Entity entity) {
        if (entity instanceof LivingEntity living) {
            lastAttacked = living;
            lastAttackTimeMs = System.currentTimeMillis();
        }
    }

    private LivingEntity currentTarget(MinecraftClient client) {
        LivingEntity auraTarget = Aura.instance.getCurrentTarget();

        if (auraTarget != null && auraTarget.isAlive()) {
            return auraTarget;
        }

        if (client.crosshairTarget instanceof EntityHitResult hit
            && hit.getEntity() instanceof LivingEntity living && living.isAlive()) {
            return living;
        }

        return null;
    }

    private boolean isMode(String mode) {
        return mode.equals(settings.get(modeSetting).selected.get(0));
    }

    private float frameDelta(long now) {
        float delta = lastFrameNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;
        return delta;
    }

    private float hurtProgress(LivingEntity target) {
        if (!settings.get(hurtColorSetting).checked) {
            return 0.0F;
        }

        float fromHurt = 0.0F;

        if (target != null && target.hurtTime > 0) {
            float partial = MinecraftClient.getInstance().getRenderTickCounter()
                .getTickProgress(false);
            float hurtTicks = MathHelper.clamp(target.hurtTime - partial, 0.0F, 10.0F);
            fromHurt = hurtTicks / 10.0F;
        }

        float fromAttack = 0.0F;
        long elapsed = System.currentTimeMillis() - lastAttackTimeMs;

        if (elapsed < 420L && (target == null || target == lastAttacked || target == lastTarget)) {
            fromAttack = 1.0F - elapsed / 420.0F;
        }

        float progress = Math.max(fromHurt, fromAttack);
        return MathHelper.clamp(progress * progress * (3.0F - 2.0F * progress), 0.0F, 1.0F);
    }

    private int[] espPalette(LivingEntity target) {
        float hurtAmount = hurtProgress(target);
        int first = Ui.mix(0xFF000000 | settings.get(colorSetting).color, hurtRed, hurtAmount);
        int second = Ui.mix(Theme.accent(), hurtRed, hurtAmount);
        return new int[]{first, second};
    }

    private float[] projectPoint(Vec3d world, float width, float height) {
        projectedPoint.set((float) world.x, (float) world.y, (float) world.z, 1.0F)
            .mul(Esp.viewProjection());

        if (projectedPoint.w <= 0.05F) {
            return null;
        }

        float screenX = (projectedPoint.x / projectedPoint.w * 0.5F + 0.5F) * width;
        float screenY = (1.0F - (projectedPoint.y / projectedPoint.w * 0.5F + 0.5F)) * height;
        return new float[]{screenX, screenY};
    }

    private void drawSprite(GpuTextureView texture, float centerX, float centerY, float width,
        float height, float angleDegrees, int color) {
        if (texture == null || width <= 0.0F || height <= 0.0F) {
            return;
        }

        Matrix4f rotated = new Matrix4f(RenderUtil.projection())
            .translate(centerX, centerY, 0.0F)
            .rotateZ((float) Math.toRadians(angleDegrees))
            .translate(-centerX, -centerY, 0.0F);
        ImagePipeline.drawRegionTinted(texture, rotated, centerX - width * 0.5F,
            centerY - height * 0.5F, width, height, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, color);
    }

    private static int faded(int color, float alpha) {
        float clamped = MathHelper.clamp(alpha, 0.0F, 1.0F);
        return Ui.withAlpha(color, Math.round(255.0F * clamped));
    }

    private float[] markerParameters(String skin) {
        return switch (skin) {
            case targetSkinName -> new float[]{220.0F, 2.2F, 0.0F, 2.4F, 0.07F, 4.0F};
            case targetNSkinName -> new float[]{-180.0F, 2.6F, 1.0F, 1.8F, 0.12F, 0.0F};
            case targetN2SkinName -> new float[]{140.0F, 3.0F, 2.0F, 1.2F, 0.1F, 6.0F};
            default -> new float[]{110.0F, 2.8F, 0.5F, 1.6F, 0.06F, 3.0F};
        };
    }

    private Identifier markerTexture(String skin) {
        return switch (skin) {
            case markerSkinName -> markerTextureId;
            case targetSkinName -> targetTextureId;
            case targetNSkinName -> targetNTextureId;
            case targetN2SkinName -> targetN2TextureId;
            default -> null;
        };
    }

    private void resetMarkerState() {
        markerAppear = 0.0F;
        markerLastTarget = null;
        markerLastFrameNanos = 0L;
    }

    private void resetGhostHistory() {
        ghostHistoryCursor = -1;
        ghostHistoryCount = 0;
        ghostTrackedTarget = null;
        ghostEpochMs = System.currentTimeMillis();
    }

    private void resetRingMotion() {
        circleStep = 0.0F;
        circleSpeed = 0.0F;
        reverseSpeed = false;
        smoothY = 0.0;
        smoothY2 = 0.0;
    }

    private void resetSwords() {
        swordTarget = null;
        swordPrevHurt = 0;
        swordLastUpdate = 0L;

        for (SwordState state : swordStates) {
            state.initialized = false;
            state.vx = 0.0;
            state.vy = 0.0;
            state.vz = 0.0;
            state.roll = 0.0F;
        }
    }

    private void tickCircleMotion() {
        float frame = MathHelper.clamp(frameSeconds, 0.001F, 0.1F) * 60.0F;
        circleStep += circleStepRate * frame;

        if (circleSpeed > circleSpeedLimit) {
            reverseSpeed = true;
        }

        if (circleSpeed < -circleSpeedLimit) {
            reverseSpeed = false;
        }

        circleSpeed += (reverseSpeed ? -circleSpeedAccel : circleSpeedAccel) * frame;
        circleStep += circleSpeed * circleStepSpeedFactor * frame;
    }

    @Override
    public void renderMain(WorldRenderContext context) {
        if (!enabled) {
            resetMarkerState();
            return;
        }

        if (isMode(markerMode)) {
            renderMarker(context);
            return;
        }

        resetMarkerState();

        if (isMode(lightningMode)) {
            return;
        }

        renderScreenMode(context);
    }

    private void renderMarker(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            resetMarkerState();
            return;
        }

        LivingEntity target = currentTarget(client);
        long now = System.nanoTime();
        float delta = markerLastFrameNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - markerLastFrameNanos) / 1.0E9F);
        markerLastFrameNanos = now;
        markerAppear = Motion.damp(markerAppear, target != null ? 1.0F : 0.0F,
            markerAppearSpeed, delta);

        if (target != null) {
            markerLastTarget = target;
        }

        if (markerAppear <= markerFadeThreshold) {
            if (target == null) {
                markerLastTarget = null;
            }
            return;
        }

        if (markerLastTarget == null) {
            return;
        }

        float partial = client.getRenderTickCounter().getTickProgress(false);
        Esp.initProjection(client, partial);
        float[] box = Esp.projectedEntityBox(markerLastTarget,
            markerLastTarget.getLerpedPos(partial),
            RenderUtil.scaledWidth(), RenderUtil.scaledHeight());

        if (box == null) {
            return;
        }

        String skin = settings.get(markerSkinSetting).selected.get(0);
        float[] parameters = markerParameters(skin);
        float swingAmplitude = parameters[0];
        float swingPeriod = parameters[1];
        float swingPhase = parameters[2];
        float pulseFrequency = parameters[3];
        float pulseAmount = parameters[4];
        float swayAmount = parameters[5];
        double time = System.nanoTime() * 1.0E-9;
        float pulse = 1.0F + pulseAmount
            * (float) Math.sin(time * pulseFrequency * (Math.PI * 2.0));
        float hurtAmount = hurtProgress(markerLastTarget);
        float boxHeight = Math.max(4.0F, box[3] - box[1]);
        float size = boxHeight * markerBoxFactor
            * (settings.get(markerSizeSetting).number / markerReferenceSize) * pulse
            * (1.0F + 0.25F * hurtAmount)
            * (markerAppearSizeBase + markerAppearSizeScale * markerAppear);
        int baseColor = 0xFF000000 | settings.get(colorSetting).color;
        int color = Ui.mix(baseColor, hurtRed, hurtAmount);
        float centerX = (box[0] + box[2]) * 0.5F;
        float centerY = (box[1] + box[3]) * 0.5F;
        float opacity = settings.get(opacitySetting).number * markerAppear;
        Matrix4f matrix = RenderUtil.projection();
        ShapePipeline.glow(matrix, centerX, centerY, size * glowRadiusFactor, glowPower,
            Ui.withAlpha(color, Math.round(glowAlpha * opacity)));
        float angle = 0.0F;

        if (settings.get(spinSetting).checked) {
            float omega = (float) (Math.PI * 2.0 / swingPeriod);
            angle = -(swingAmplitude / omega)
                * (float) Math.cos(omega * (time + swingPhase))
                + swayAmount * (float) Math.sin(time * 0.7);
        }

        int drawColor = Ui.withAlpha(color, Math.round(255.0F * opacity));
        Identifier textureId = markerTexture(skin);

        if (textureId == null) {
            MsdfFont icons = Msdf.font("icons");

            if (icons == null || !icons.isLoaded()) {
                return;
            }

            Matrix4f rotated = new Matrix4f(matrix)
                .translate(centerX, centerY, 0.0F)
                .rotateZ((float) Math.toRadians(angle))
                .translate(-centerX, -centerY, 0.0F);
            Ui.glyph(rotated, icons, maximizeGlyph, centerX, centerY, size, drawColor);
            return;
        }

        drawSprite(ImagePipeline.load(textureId), centerX, centerY, size, size, angle, drawColor);
    }

    @Override
    public void renderWorld(WorldRenderContext context) {
        if (!enabled) {
            bolts.clear();
            appearValue = 0.0F;
            resetMarkerState();
            resetRingMotion();
            resetGhostHistory();
            resetSwords();
            lastFrameNanos = 0L;
            return;
        }

        if (isMode(lightningMode)) {
            renderLightning(context);
        } else {
            bolts.clear();
        }
    }

    private boolean updateAppear(MinecraftClient client, float partial) {
        long now = System.nanoTime();
        float delta = frameDelta(now);
        frameSeconds = delta;
        LivingEntity target = currentTarget(client);
        boolean hasTarget = target != null;
        appearValue = Motion.damp(appearValue, hasTarget ? 1.0F : 0.0F, appearSpeed, delta);

        if (hasTarget) {
            lastTarget = target;
            lastTargetPos = target.getLerpedPos(partial);
        }

        if (appearValue <= 0.001F) {
            bolts.clear();

            if (!hasTarget) {
                lastTarget = null;
                lastTargetPos = null;

                if (isMode(ghostsMode)) {
                    resetGhostHistory();
                }
            }

            return false;
        }

        return true;
    }

    private Vec3d basePos(float partial) {
        return lastTarget != null && lastTarget.isAlive()
            ? lastTarget.getLerpedPos(partial) : lastTargetPos;
    }

    private void renderScreenMode(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        float partial = client.getRenderTickCounter().getTickProgress(false);

        if (!updateAppear(client, partial)) {
            return;
        }

        Vec3d base = basePos(partial);

        if (base == null || lastTarget == null) {
            return;
        }

        Esp.initProjection(client, partial);
        float width = RenderUtil.scaledWidth();
        float height = RenderUtil.scaledHeight();

        if (isMode(ringMode)) {
            renderRing(base, width, height);
        } else if (isMode(ghostsMode)) {
            renderGhosts(base, width, height);
        } else if (isMode(constellationMode)) {
            renderConstellation(base, width, height);
        } else if (isMode(bloomMode)) {
            renderBloom(base, width, height);
        } else if (isMode(swordsMode)) {
            renderSwords(base, width, height);
        }
    }

    private void renderRing(Vec3d base, float width, float height) {
        tickCircleMotion();
        float entityHeight = lastTarget.getHeight();
        double wave = 0.5 - 0.5 * Math.cos(circleStep);
        double wave2 = 0.5 - 0.5 * Math.cos(circleStep - 0.35);
        smoothY += (wave * entityHeight - smoothY) * 0.12;
        smoothY2 += (wave2 * entityHeight - smoothY2) * 0.1;
        float hurtAmount = hurtProgress(lastTarget);
        float radius = lastTarget.getWidth()
            * (1.0F + (float) Math.sin(Math.min(hurtAmount * 2.0F, 1.0F) * Math.PI)
                * ringHurtPulse);
        int[] palette = espPalette(lastTarget);

        for (int index = 0; index < ringSegments; index++) {
            double angle1 = index * Math.PI * 2.0 / ringSegments;
            double angle2 = (index + 1) * Math.PI * 2.0 / ringSegments;
            float[][] firstPoints = new float[ringRows + 1][];
            float[][] secondPoints = new float[ringRows + 1][];
            boolean visible = true;

            for (int row = 0; row <= ringRows; row++) {
                double offsetY = smoothY + (smoothY2 - smoothY) * ((double) row / ringRows);
                Vec3d firstWorld = new Vec3d(
                    base.x + Math.cos(angle1) * radius,
                    base.y + offsetY,
                    base.z + Math.sin(angle1) * radius);
                Vec3d secondWorld = new Vec3d(
                    base.x + Math.cos(angle2) * radius,
                    base.y + offsetY,
                    base.z + Math.sin(angle2) * radius);
                firstPoints[row] = projectPoint(firstWorld, width, height);
                secondPoints[row] = projectPoint(secondWorld, width, height);

                if (firstPoints[row] == null || secondPoints[row] == null) {
                    visible = false;
                    break;
                }
            }

            if (!visible) {
                continue;
            }

            double middleAngle = (angle1 + angle2) * 0.5;
            float gradient = (float) (0.5 - 0.5 * Math.cos(middleAngle));
            int segmentColor = Ui.mix(palette[0], palette[1], gradient);

            for (int row = 0; row < ringRows; row++) {
                float rowAlpha = (1.0F - row * ringRowAlphaStep) * appearValue;
                int color = faded(segmentColor, rowAlpha);
                ShapePipeline.quad(
                    firstPoints[row][0], firstPoints[row][1],
                    secondPoints[row][0], secondPoints[row][1],
                    secondPoints[row + 1][0], secondPoints[row + 1][1],
                    firstPoints[row + 1][0], firstPoints[row + 1][1], color);
            }
        }
    }

    private void rememberGhostAnchor(long now, Vec3d position) {
        if (ghostHistoryCount > 0 && ghostHistoryTimes[ghostHistoryCursor] == now) {
            ghostHistory[ghostHistoryCursor] = position;
        } else {
            ghostHistoryCursor = (ghostHistoryCursor + 1) % ghostHistorySize;
            ghostHistory[ghostHistoryCursor] = position;
            ghostHistoryTimes[ghostHistoryCursor] = now;

            if (ghostHistoryCount < ghostHistorySize) {
                ghostHistoryCount++;
            }
        }
    }

    private Vec3d sampleGhostHistory(long sampleTime, Vec3d fallback) {
        if (ghostHistoryCount == 0 || ghostHistoryCursor < 0) {
            return fallback;
        }

        int newest = ghostHistoryCursor;

        if (sampleTime >= ghostHistoryTimes[newest]) {
            return ghostHistory[newest];
        }

        for (int index = 0; index < ghostHistoryCount - 1; index++) {
            int newer = (newest - index + ghostHistorySize) % ghostHistorySize;
            int older = (newer - 1 + ghostHistorySize) % ghostHistorySize;
            long newerTime = ghostHistoryTimes[newer];
            long olderTime = ghostHistoryTimes[older];

            if (sampleTime >= olderTime) {
                double progress = newerTime == olderTime ? 1.0
                    : (double) (sampleTime - olderTime) / (double) (newerTime - olderTime);
                Vec3d from = ghostHistory[older];
                Vec3d to = ghostHistory[newer];
                return new Vec3d(
                    from.x + (to.x - from.x) * progress,
                    from.y + (to.y - from.y) * progress,
                    from.z + (to.z - from.z) * progress);
            }
        }

        int oldest = (newest - ghostHistoryCount + 1 + ghostHistorySize) % ghostHistorySize;
        return ghostHistory[oldest];
    }

    private void renderGhosts(Vec3d base, float width, float height) {
        long now = System.currentTimeMillis();

        if (ghostTrackedTarget != lastTarget) {
            ghostTrackedTarget = lastTarget;
            ghostHistoryCursor = -1;
            ghostHistoryCount = 0;
            ghostEpochMs = now;
        }

        rememberGhostAnchor(now, base);
        float time = (float) (now - ghostEpochMs) / 1000.0F;
        float hurtAmount = hurtProgress(lastTarget);
        float hurtScale = 1.0F + hurtAmount * 0.18F;
        int[] palette = espPalette(lastTarget);
        float entityHeight = lastTarget.getHeight();
        float[] bottomPoint = projectPoint(base, width, height);
        float[] topPoint = projectPoint(base.add(0.0, entityHeight, 0.0), width, height);
        float perspectiveSize = bottomPoint != null && topPoint != null
            ? MathHelper.clamp(Math.abs(bottomPoint[1] - topPoint[1]) * ghostPerspectiveFactor,
                ghostMinPerspectiveSize, ghostMaxPerspectiveSize)
            : 13.0F;
        GpuTextureView ghostTexture = ImagePipeline.load(ghostTextureId);

        if (ghostTexture == null) {
            return;
        }

        for (int lane = 0; lane < ghostLanes; lane++) {
            float laneOffset = lane * (float) (Math.PI * 2.0 / ghostLanes);

            for (int particle = 0; particle < ghostTrailParticles; particle++) {
                float trail = particle / (float) (ghostTrailParticles - 1);
                long delay = particle * ghostParticleDelayMs;
                float delayedTime = (float) (now - delay - ghostEpochMs) / 1000.0F;
                Vec3d historyBase = sampleGhostHistory(now - delay, base);
                float phase = delayedTime * 0.72F + laneOffset - trail * 0.32F;
                float radius = (ghostOrbitRadius + 0.1F
                    * (float) Math.sin(delayedTime * 1.4F + lane)) * hurtScale;
                double worldX = historyBase.x + Math.sin(phase) * radius;
                double worldZ = historyBase.z + Math.cos(phase) * radius;
                double worldY = historyBase.y
                    + entityHeight * (0.24F + lane * 0.24F)
                    + Math.sin(delayedTime * 1.35F + particle * 0.12F + laneOffset) * 0.13F;
                float[] point = projectPoint(new Vec3d(worldX, worldY, worldZ), width, height);

                if (point == null) {
                    continue;
                }

                float pulse = 0.94F + 0.06F
                    * (float) Math.sin(time * 4.2F + laneOffset - trail * 2.0F);
                float worldSize = (ghostSizeBase - trail * ghostSizeTrail) * pulse
                    * (1.0F + hurtAmount * 0.22F);
                float pixelSize = perspectiveSize * (1.0F - trail * 0.58F)
                    * (ghostSizeBase - trail * ghostSizeTrail) / ghostSizeBase;
                float tailAlpha = 0.08F + 0.92F * (float) Math.pow(1.0F - trail, 1.45F);
                float gradient = 0.5F + 0.5F
                    * (float) Math.sin(phase + trail * 2.0F);
                int particleColor = Ui.mix(palette[0], palette[1], gradient);
                float rotation = time * 16.0F + particle * 5.0F + lane * 18.0F;
                float size = Math.max(1.0F, pixelSize * 2.0F);

                if (particle == 0) {
                    drawSprite(ghostTexture, point[0], point[1], size * 1.35F, size * 1.35F,
                        rotation * 0.72F, faded(particleColor, tailAlpha * appearValue * 0.22F));
                }

                drawSprite(ghostTexture, point[0], point[1], size, size, rotation,
                    faded(particleColor, tailAlpha * appearValue));
            }
        }
    }

    private Vec3d[] constellationPoints(Vec3d base, float time, int stars) {
        Vec3d[] points = new Vec3d[stars];
        float tau = (float) (Math.PI * 2.0);
        float spin = time * constellationSpeed * 1.2F;
        float orbit = constellationOrbitFactor * lastTarget.getWidth();
        float halfHeight = lastTarget.getHeight() * 0.5F;

        for (int index = 0; index < stars; index++) {
            float fraction = (float) index / stars;
            float foundation = fraction * tau;
            float inclination = (float)
                (Math.PI * 0.35F * Math.sin(fraction * (float) Math.PI * 1.5F + 0.5F));
            float angle = spin + foundation;
            float radius = orbit * (0.85F + 0.15F * (float) Math.sin(foundation * 2.3F));
            points[index] = new Vec3d(
                base.x + Math.cos(angle) * radius,
                base.y + halfHeight + Math.sin(angle) * Math.sin(inclination) * radius * 0.7F
                    + Math.sin(time * 1.2F + fraction * tau) * 0.2F,
                base.z + Math.sin(angle) * Math.cos(inclination) * radius);
        }

        return points;
    }

    private int constellationColor(float fraction, float time, int[] palette) {
        float tau = (float) (Math.PI * 2.0);
        float wave = 0.5F + 0.5F * (float) Math.sin(fraction * tau * 2.0F + time * 1.4F);
        return Ui.mix(palette[0], palette[1], wave);
    }

    private void renderConstellation(Vec3d base, float width, float height) {
        long now = System.currentTimeMillis();
        float time = (float) ((now % 36000000L) / 1000.0);
        int stars = constellationStars;
        Vec3d[] points = constellationPoints(base, time, stars);
        int[] palette = espPalette(lastTarget);
        float hurtAmount = hurtProgress(lastTarget);
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        float[][] screenPoints = new float[stars][];
        GpuTextureView starTexture = ImagePipeline.load(starTextureId);
        GpuTextureView glowTexture = ImagePipeline.load(glowTextureId);

        for (int index = 0; index < stars; index++) {
            screenPoints[index] = projectPoint(points[index], width, height);
        }

        for (int index = 0; index < stars; index++) {
            float[] point = screenPoints[index];

            if (point == null) {
                continue;
            }

            float fraction = (float) index / stars;
            int color = constellationColor(fraction, time, palette);
            float pulse = 0.75F + 0.25F
                * (float) Math.sin(time * 3.0F + fraction * (float) (Math.PI * 2.0) * 1.7F);
            double distance = Math.max(1.0, cameraPos.distanceTo(points[index]));
            float size = MathHelper.clamp(
                constellationPixelScale * constellationPointSize / (float) distance,
                constellationMinPixel, constellationMaxPixel) * pulse
                * (1.0F + hurtAmount * 0.2F);
            float rotation = time * 40.0F + index * 12.0F;
            float totalAlpha = appearValue;

            if (glowTexture != null) {
                drawSprite(glowTexture, point[0], point[1], size * 3.2F, size * 3.2F,
                    -rotation * 0.6F, faded(color, constellationGlow * 0.3F * totalAlpha));
            }

            drawSprite(starTexture, point[0], point[1], size, size, rotation,
                faded(color, totalAlpha));
        }

        for (int index = 0; index < stars; index++) {
            float[] first = screenPoints[index];
            float[] second = screenPoints[(index + 1) % stars];

            if (first == null || second == null) {
                continue;
            }

            float dx = second[0] - first[0];
            float dy = second[1] - first[1];
            float length = (float) Math.sqrt(dx * dx + dy * dy);

            if (length < 0.5F) {
                continue;
            }

            float offsetX = -dy / length * constellationLineHalfWidth;
            float offsetY = dx / length * constellationLineHalfWidth;
            int firstColor = constellationColor((float) index / stars, time, palette);
            int lineColor = faded(firstColor, constellationLineAlpha * appearValue);
            ShapePipeline.quad(
                first[0] - offsetX, first[1] - offsetY,
                second[0] - offsetX, second[1] - offsetY,
                second[0] + offsetX, second[1] + offsetY,
                first[0] + offsetX, first[1] + offsetY, lineColor);
        }
    }

    private void renderBloom(Vec3d base, float width, float height) {
        float entityHeight = lastTarget.getHeight();
        float entityWidth = lastTarget.getWidth();
        int[] palette = espPalette(lastTarget);
        int theme = Ui.mix(palette[0], palette[1], 0.5F);
        float hurtAmount = hurtProgress(lastTarget);
        int particleColor = Ui.mix(theme, bloomHurtRed, hurtAmount);
        double time = (System.currentTimeMillis() % 36000000L) / 1000.0
            * settings.get(bloomSpeedSetting).number;
        int count = Math.min(maxBloomParticles,
            Math.max(8, Math.round(settings.get(bloomCountSetting).number)));
        float userSize = settings.get(bloomSizeSetting).number;
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        GpuTextureView glowTexture = ImagePipeline.load(glowTextureId);

        if (glowTexture == null) {
            return;
        }

        for (int index = 0; index < count; index++) {
            BloomSeed seed = bloomSeeds[index];
            float rawH = (float) ((seed.heightBase() + time * seed.verticalSpeed() * 0.22) % 1.15);

            if (rawH < 0.0F) {
                rawH += 1.15F;
            }

            float heightFade = 1.0F;

            if (rawH < 0.12F) {
                heightFade = rawH / 0.12F;
            } else if (rawH > 0.92F) {
                heightFade = Math.max(0.0F, (1.15F - rawH) / 0.23F);
            }

            double angle = seed.angleOffset() + time * seed.orbitSpeed()
                + Math.sin(time * seed.radialFreq() + seed.pulsePhase()) * 0.35;
            double radius = entityWidth * 0.65F * seed.radiusFactor()
                + Math.sin(time * seed.radialFreq() * 1.4 + seed.pulsePhase()) * seed.radialAmp();
            double worldX = base.x + Math.cos(angle) * radius;
            double worldY = base.y + rawH * entityHeight;
            double worldZ = base.z + Math.sin(angle) * radius;
            Vec3d world = new Vec3d(worldX, worldY, worldZ);
            float[] point = projectPoint(world, width, height);

            if (point == null) {
                continue;
            }

            float pulse = 0.78F + 0.32F
                * (float) Math.sin(time * seed.pulseSpeed() + seed.pulsePhase());
            float worldSize = userSize * seed.sizeFactor() * pulse * (1.0F + hurtAmount * 0.2F);
            float alphaFactor = heightFade
                * (0.6F + 0.4F * (float) Math.cos(time * seed.pulseSpeed() + seed.pulsePhase()));

            if (alphaFactor <= 0.01F || worldSize <= 0.01F) {
                continue;
            }

            double distance = Math.max(4.0, cameraPos.distanceTo(world));
            float pixelSize = MathHelper.clamp(
                (float) (worldSize * bloomPixelScale / distance),
                bloomMinPixel, bloomMaxPixel);
            float rotation = seed.spinSeed() + (float) (time * seed.spinSpeed());
            drawSprite(glowTexture, point[0], point[1], pixelSize * bloomWideScale,
                pixelSize * bloomWideScale, rotation,
                faded(particleColor, alphaFactor * bloomWideAlpha * appearValue));
            drawSprite(glowTexture, point[0], point[1], pixelSize, pixelSize, rotation,
                faded(particleColor, alphaFactor * bloomCoreAlpha * appearValue));
        }
    }

    private int simulateSwords(Vec3d base, long now, float yawDegrees) {
        int count = Math.max(2, Math.min(maxSwords, swordCountDefault));
        double speedValue = Math.max(200.0, settings.get(swordSpeedSetting).number);
        double centerY = base.y + lastTarget.getHeight() * 0.45;
        double actualRadius = (lastTarget.getWidth() + swordRadiusPadding) * swordRadiusFactor;

        if (swordLastUpdate == 0L) {
            swordLastUpdate = now;
        }

        float dt = (now - swordLastUpdate) / 1000.0F;
        swordLastUpdate = now;

        if (dt > 0.1F) {
            dt = 0.1F;
        }

        float step = Math.min(2.0F, Math.max(0.2F, dt * 60.0F));

        if (swordTarget != lastTarget) {
            swordTarget = lastTarget;
            swordPrevHurt = lastTarget.hurtTime;
            double initOrbit = ((double) (now % Math.max(200L, Math.round(speedValue)))
                / Math.max(200L, Math.round(speedValue))) * swordsTau;

            for (int index = 0; index < count; index++) {
                SwordState state = swordStates[index];
                double angle = initOrbit + index * (swordsTau / count);
                state.x = base.x + Math.cos(angle) * actualRadius;
                state.y = centerY;
                state.z = base.z + Math.sin(angle) * actualRadius;
                state.vx = 0.0;
                state.vy = 0.0;
                state.vz = 0.0;
                state.roll = 0.0F;
                state.initialized = true;
            }
        }

        double orbitAngle = ((double) (now % (long) speedValue) / speedValue) * swordsTau;
        int currentHurt = lastTarget.hurtTime;
        boolean justDamaged = currentHurt > swordPrevHurt && currentHurt >= 9;
        swordPrevHurt = currentHurt;
        float hurtPulse = currentHurt > 0
            ? (float) Math.sin(currentHurt * (Math.PI / 10.0)) : 0.0F;
        float yawRad = (float) Math.toRadians(yawDegrees);
        int[] palette = espPalette(lastTarget);

        for (int index = 0; index < count; index++) {
            SwordState state = swordStates[index];
            double swordAngle = orbitAngle + index * (swordsTau / count);
            double bob = Math.sin(now * 0.0035 + index * (Math.PI / 4.0)) * swordBobAmp;
            double idealX = base.x + Math.cos(swordAngle) * actualRadius;
            double idealY = centerY + bob;
            double idealZ = base.z + Math.sin(swordAngle) * actualRadius;

            if (!state.initialized) {
                state.x = idealX;
                state.y = idealY;
                state.z = idealZ;
                state.vx = 0.0;
                state.vy = 0.0;
                state.vz = 0.0;
                state.roll = 0.0F;
                state.initialized = true;
            }

            if (justDamaged) {
                double dxFromTarget = state.x - base.x;
                double dzFromTarget = state.z - base.z;
                double length = Math.hypot(dxFromTarget, dzFromTarget);

                if (length > 0.001) {
                    double kick = 0.16 + ThreadLocalRandom.current().nextDouble() * 0.06;
                    state.vx += dxFromTarget / length * kick;
                    state.vz += dzFromTarget / length * kick;
                    state.vy += 0.07;
                }

                state.roll += (float)
                    ((ThreadLocalRandom.current().nextDouble() - 0.5) * 28.0);
            }

            double spring = 0.22 * step;
            double damping = Math.pow(0.78, step);
            state.vx = (state.vx + (idealX - state.x) * spring) * damping;
            state.vy = (state.vy + (idealY - state.y) * spring) * damping;
            state.vz = (state.vz + (idealZ - state.z) * spring) * damping;
            state.x += state.vx * step;
            state.y += state.vy * step;
            state.z += state.vz * step;
            double camRightVel = -state.vx * Math.cos(yawRad) - state.vz * Math.sin(yawRad);
            float targetRoll = (float) MathHelper.clamp(camRightVel * 130.0, -42.0, 42.0);
            state.roll += (targetRoll - state.roll) * MathHelper.clamp(0.25F * step, 0.0F, 1.0F);
            swordWorld[index] = new Vec3d(state.x, state.y, state.z);
            swordRolls[index] = state.roll;
            int theme = Ui.mix(palette[0], palette[1],
                0.5F + 0.5F * (float) Math.sin(index * 0.785F + now / 450.0));
            swordColors[index] = Ui.mix(theme, swordHurtRed, MathHelper.clamp(hurtPulse, 0.0F, 1.0F));
        }

        swordHalfW = swordHalfWidthFactor * swordSizeFactor;
        swordHalfH = swordHalfHeightFactor * swordSizeFactor;
        return count;
    }

    private void renderSwords(Vec3d base, float width, float height) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        float yawDegrees = client.player != null ? client.player.getYaw() : 0.0F;
        int count = simulateSwords(base, now, yawDegrees);
        Vec3d cameraPos = client.gameRenderer.getCamera().getCameraPos();
        GpuTextureView glowTexture = ImagePipeline.load(glowTextureId);
        Matrix4f matrix = RenderUtil.projection();

        for (int index = 0; index < count; index++) {
            Vec3d world = swordWorld[index];
            float[] point = projectPoint(world, width, height);

            if (point == null) {
                continue;
            }

            double distance = Math.max(4.0, cameraPos.distanceTo(world));
            float pixelHeight = MathHelper.clamp(
                (float) (swordHalfH * 2.0F * swordPixelScale / distance),
                swordMinPixel, swordMaxPixel);
            float pixelWidth = pixelHeight * 0.5F;

            if (glowTexture != null) {
                drawSprite(glowTexture, point[0], point[1], pixelWidth * swordGlowScale * 2.0F,
                    pixelHeight * swordGlowScale, swordRolls[index],
                    faded(swordColors[index], swordGlowAlpha * appearValue));
            }

            Matrix4f rotated = new Matrix4f(matrix)
                .translate(point[0], point[1], 0.0F)
                .rotateZ((float) Math.toRadians(swordRolls[index]))
                .translate(-point[0], -point[1], 0.0F);
            ItemIcons.draw(rotated, swordStack, point[0] - pixelWidth * 0.5F,
                point[1] - pixelHeight * 0.5F, pixelHeight);
        }
    }

    private void renderLightning(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        float partial = client.getRenderTickCounter().getTickProgress(false);

        if (!updateAppear(client, partial)) {
            return;
        }

        Vec3d base = basePos(partial);

        if (base == null) {
            return;
        }

        long nowMs = System.currentTimeMillis();
        float boltCount = settings.get(boltCountSetting).number;
        int maxBolts = Math.max(4, Math.round(boltCount) * 2);
        long spawnInterval = (long) Math.max(15.0F, 65.0F / (boltCount / 3.0F));

        if (lastTarget != null && lastTarget.isAlive()
            && nowMs - lastBoltSpawnMs > spawnInterval && bolts.size() < maxBolts) {
            bolts.add(spawnBolt(lastTarget));
            lastBoltSpawnMs = nowMs;
        }

        bolts.removeIf(bolt -> nowMs - bolt.spawnMs() > bolt.lifeMs());
        float hurtAmount = hurtProgress(lastTarget);
        int baseEsp = 0xFF000000 | settings.get(colorSetting).color;
        int glowColor = Ui.mix(baseEsp, hurtRed, hurtAmount);
        int coreColor = Ui.mix(0xFFFFFFFF, hurtRed, hurtAmount);
        float widthScale = settings.get(boltWidthSetting).number;

        for (Bolt bolt : bolts) {
            float alpha = boltAlpha(bolt, nowMs) * appearValue;

            if (alpha <= 0.02F) {
                continue;
            }

            drawBoltLayer(base, bolt.points, glowColor,
                Math.round(alpha * outerAlpha), outerThickness * widthScale);
            drawBoltLayer(base, bolt.points, glowColor,
                Math.round(alpha * midAlpha), midThickness * widthScale);
            drawBoltLayer(base, bolt.points, coreColor,
                Math.round(alpha * coreAlpha), coreThickness * widthScale);
        }

        for (Bolt bolt : bolts) {
            float alpha = boltAlpha(bolt, nowMs) * appearValue;

            if (alpha <= 0.02F) {
                continue;
            }

            for (List<Vec3d> branch : bolt.branches()) {
                drawBoltLayer(base, branch, glowColor,
                    Math.round(alpha * outerAlpha * 0.85F), outerThickness * 0.7F * widthScale);
                drawBoltLayer(base, branch, coreColor,
                    Math.round(alpha * coreAlpha * 0.85F), coreThickness * 0.7F * widthScale);
            }
        }

        for (Bolt bolt : bolts) {
            float alpha = boltAlpha(bolt, nowMs) * appearValue;

            if (alpha <= 0.03F) {
                continue;
            }

            int nodeColor = Ui.withAlpha(coreColor, Math.round(alpha * nodeAlpha));

            for (Vec3d point : bolt.points()) {
                Lines.point(base.add(point), nodeColor, nodePointSize * widthScale);
            }
        }
    }

    private void drawBoltLayer(Vec3d basePos, List<Vec3d> points, int color, int alpha,
        float thickness) {
        if (alpha <= 0 || points.size() < 2) {
            return;
        }

        int layerColor = Ui.withAlpha(color, alpha);

        for (int index = 0; index < points.size() - 1; index++) {
            Lines.line(basePos.add(points.get(index)), basePos.add(points.get(index + 1)),
                layerColor, thickness);
        }
    }

    private Bolt spawnBolt(LivingEntity target) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        float radius = target.getWidth() * 0.5F;
        float height = target.getHeight();
        double startAngle = random.nextDouble() * Math.PI * 2.0;
        double startY = 0.15 + random.nextDouble() * Math.max(0.2, height - 0.4);
        Vec3d start = new Vec3d(
            Math.cos(startAngle) * radius * 0.7,
            startY,
            Math.sin(startAngle) * radius * 0.7);
        double theta = random.nextDouble() * Math.PI * 2.0;
        double phi = Math.toRadians((random.nextDouble() - 0.5) * 150.0);
        Vec3d dir = new Vec3d(
            Math.cos(phi) * Math.cos(theta),
            Math.sin(phi) * 0.8 + 0.25,
            Math.cos(phi) * Math.sin(theta)).normalize();
        double length = 0.35 + random.nextDouble() * 0.45;
        Vec3d end = start.add(dir.multiply(length));
        List<Vec3d> points = displacePoints(new ArrayList<>(List.of(start, end)), 0.09, 3);
        List<List<Vec3d>> branches = new ArrayList<>();
        int branchCount = 1 + random.nextInt(3);

        for (int branchIndex = 0; branchIndex < branchCount; branchIndex++) {
            int anchorIndex = 1 + random.nextInt(Math.max(1, points.size() - 2));
            Vec3d anchor = points.get(anchorIndex);
            Vec3d branchDir = randomPerpendicular(dir);

            if (random.nextBoolean()) {
                branchDir = branchDir.multiply(-1.0);
            }

            double branchLength = 0.12 + random.nextDouble() * 0.18;
            Vec3d branchEnd = anchor.add(branchDir.multiply(branchLength));
            branches.add(displacePoints(new ArrayList<>(List.of(anchor, branchEnd)), 0.05, 2));
        }

        return new Bolt(points, branches, System.currentTimeMillis(),
            140L + random.nextLong(160L), random.nextFloat() * 6.28F);
    }

    private List<Vec3d> displacePoints(List<Vec3d> input, double amount, int passes) {
        List<Vec3d> points = new ArrayList<>(input);
        double currentAmount = amount;

        for (int pass = 0; pass < passes; pass++) {
            List<Vec3d> next = new ArrayList<>(points.size() * 2);

            for (int index = 0; index < points.size() - 1; index++) {
                Vec3d from = points.get(index);
                Vec3d to = points.get(index + 1);
                next.add(from);
                Vec3d direction = to.subtract(from);

                if (direction.lengthSquared() < 1.0E-7) {
                    next.add(from.add(to).multiply(0.5));
                    continue;
                }

                Vec3d perpendicular = randomPerpendicular(direction.normalize());
                double offset = (ThreadLocalRandom.current().nextDouble() - 0.5)
                    * 2.0 * currentAmount;
                next.add(from.add(to).multiply(0.5).add(perpendicular.multiply(offset)));
            }

            next.add(points.get(points.size() - 1));
            points = next;
            currentAmount *= 0.5;
        }

        return points;
    }

    private Vec3d randomPerpendicular(Vec3d dir) {
        Vec3d arbitrary = Math.abs(dir.y) < 0.9 ? new Vec3d(0, 1, 0) : new Vec3d(1, 0, 0);
        Vec3d first = dir.crossProduct(arbitrary).normalize();
        Vec3d second = dir.crossProduct(first).normalize();
        double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0;
        return first.multiply(Math.cos(angle)).add(second.multiply(Math.sin(angle)));
    }

    private float boltAlpha(Bolt bolt, long nowMs) {
        float life = MathHelper.clamp((nowMs - bolt.spawnMs()) / (float) bolt.lifeMs(),
            0.0F, 1.0F);
        float fade = life < 0.18F ? life / 0.18F : 1.0F - (life - 0.18F) / 0.82F;
        float flicker = 0.78F + 0.22F * (float) Math.sin(nowMs * 0.045F + bolt.phase());
        return MathHelper.clamp(fade, 0.0F, 1.0F) * flicker;
    }
}
