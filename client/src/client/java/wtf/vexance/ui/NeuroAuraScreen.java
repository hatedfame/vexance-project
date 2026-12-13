package wtf.vexance.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.combat.neuro.Neuro;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.impl.combat.NeuroAura;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.StevePreview;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfGlyph;

public final class NeuroAuraScreen extends Screen {
    private static final float designWidth = 760.0F;
    private static final float designHeight = 480.0F;
    private static final float viewportMargin = 40.0F;
    private static final float panelRadius = 20.0F;
    private static final float cardRadius = 10.0F;
    private static final float buttonRadius = 8.0F;
    private static final float headerHeight = 56.0F;
    private static final float sidePadding = 16.0F;
    private static final float leftWidth = 376.0F;
    private static final float previewX = sidePadding * 2.0F + leftWidth;
    private static final float previewTop = 68.0F;
    private static final float previewBottom = 436.0F;
    private static final float previewInset = 8.0F;
    private static final float previewHeader = 30.0F;
    private static final float previewFooter = 24.0F;
    private static final float statusTop = 68.0F;
    private static final float statusHeight = 128.0F;
    private static final float buttonsTop = 208.0F;
    private static final float buttonHeight = 30.0F;
    private static final float buttonGap = 6.0F;
    private static final float paramsTop = 320.0F;
    private static final float paramsHeight = 94.0F;
    private static final float sliderTop = 26.0F;
    private static final float sliderStride = 30.0F;
    private static final float sliderHeight = 30.0F;
    private static final float sliderKnob = 11.0F;
    private static final float trackHeight = 4.0F;
    private static final float progressKnob = 9.0F;
    private static final float bindTop = 422.0F;
    private static final float bindHeight = 30.0F;
    private static final float bindChipWidth = 120.0F;
    private static final float bindChipHeight = 22.0F;
    private static final float hintCenterY = 466.0F;
    private static final float innerPadding = 12.0F;
    private static final float statColumn = 120.0F;

    private static final int buttonRecord = 0;
    private static final int buttonTrain = 1;
    private static final int buttonFineTune = 2;
    private static final int buttonDelete = 3;
    private static final int buttonStop = 4;
    private static final int sliderEpochs = 0;
    private static final int sliderRate = 1;

    private static final int minEpochs = 10;
    private static final int maxEpochs = 400;
    private static final int epochStep = 10;
    private static final int minAttacks = Neuro.minAttacks;
    private static final int minSamples = Neuro.minSamples;
    private static final int maxHitDots = 32;
    private static final int minSeeds = 1;
    private static final int maxSeeds = 8;
    private static final long deleteConfirmMillis = 3000L;
    private static final int iconClose = 0xE72B;
    private static final int iconSpark = 0xE5C3;
    private static final int accentInk = 0xFF0C0D12;

    private static final float openSpring = 90.0F;
    private static final float openDamping = 13.0F;
    private static final float closeSpeed = 18.0F;
    private static final float openEpsilon = 0.002F;
    private static final float openVelocityEpsilon = 0.01F;
    private static final float closeThreshold = 0.03F;
    private static final float slideInDistance = 14.0F;
    private static final float scaleInStart = 0.94F;
    private static final float scaleInRange = 0.06F;
    private static final float hoverSpeed = 14.0F;
    private static final float sliderDamp = 12.0F;

    private static float size;
    private float panelX;
    private float panelY;
    private float panelW;
    private float panelH;
    private float lastMouseX;
    private float lastMouseY;
    private float frameDelta;
    private long lastFrameNanos;
    private float openProgress;
    private float openVelocity;
    private boolean closing;
    private long deleteArmedUntil;
    private int heldSlider = -1;
    private boolean rotating;
    private boolean binding;
    private float epochsShown = -1.0F;
    private float rateShown = -1.0F;

    private MsdfFont textFont;
    private MsdfFont titleFont;
    private MsdfFont iconFont;

    private final List<Region> regions = new ArrayList<>();
    private final Map<Integer, Float> hovers = new HashMap<>();

    public NeuroAuraScreen() {
        super(Text.literal("NeuroAura"));
        StevePreview.resetRotation();
    }

    @Override
    public void close() {
        beginClose();
    }

    private void beginClose() {
        closing = true;
        binding = false;
        heldSlider = -1;
        rotating = false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (!loadFonts()) {
            return;
        }

        lastMouseX = mouseX;
        lastMouseY = mouseY;
        update();

        if (closing && openProgress <= 0.0F) {
            return;
        }

        place();
        buildLayout();

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));
    }

    private boolean loadFonts() {
        if (textFont == null) {
            textFont = Msdf.font("inter");
            titleFont = Msdf.font("inter-semibold");
            iconFont = Msdf.font("icons");
        }

        return textFont != null && titleFont != null && iconFont != null;
    }

    private void update() {
        long now = System.nanoTime();
        frameDelta = lastFrameNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;

        if (closing) {
            openProgress = Motion.damp(openProgress, 0.0F, closeSpeed, frameDelta);
            openVelocity = 0.0F;

            if (openProgress < closeThreshold) {
                openProgress = 0.0F;
                MinecraftClient.getInstance().setScreen(null);
                return;
            }
        } else {
            openVelocity += (1.0F - openProgress) * openSpring * frameDelta;
            openVelocity *= (float) Math.exp(-openDamping * frameDelta);
            openProgress += openVelocity * frameDelta;

            if (Math.abs(1.0F - openProgress) < openEpsilon
                && Math.abs(openVelocity) < openVelocityEpsilon) {
                openProgress = 1.0F;
                openVelocity = 0.0F;
            }
        }

        if (heldSlider >= 0) {
            applySlider(heldSlider, lastMouseX);
        }
    }

    private void place() {
        size = (scaleInStart + scaleInRange * openProgress) * Ui.scale;
        size = Math.min(size, Math.min((RenderUtil.scaledWidth() - viewportMargin) / designWidth,
            (RenderUtil.scaledHeight() - viewportMargin) / designHeight));
        panelW = designWidth;
        panelH = designHeight;
        panelX = (RenderUtil.scaledWidth() - panelW * size) / 2.0F;
        panelY = (RenderUtil.scaledHeight() - panelH * size) / 2.0F
            + (1.0F - openProgress) * slideInDistance;
    }

    private void buildLayout() {
        regions.clear();
        float alpha = easeOut(openProgress);
        float halfButton = (leftWidth - buttonGap) / 2.0F;
        float secondColumn = sidePadding + halfButton + buttonGap;
        float secondRow = buttonsTop + buttonHeight + buttonGap;
        float thirdRow = secondRow + buttonHeight + buttonGap;
        float sliderX = sidePadding + innerPadding;
        float sliderWidth = leftWidth - innerPadding * 2.0F;
        boolean training = Neuro.training();
        boolean model = Neuro.hasModel();

        add(RegionType.dim, 0, -panelX / size, -panelY / size,
            RenderUtil.scaledWidth() / size, RenderUtil.scaledHeight() / size, alpha, false);
        add(RegionType.panel, 0, 0.0F, 0.0F, panelW, panelH, alpha, false);
        add(RegionType.close, 0, panelW - 38.0F, 14.0F, 22.0F, 22.0F, alpha, true);
        add(RegionType.status, 0, sidePadding, statusTop, leftWidth, statusHeight, alpha, false);

        add(RegionType.button, buttonRecord, sidePadding, buttonsTop, halfButton, buttonHeight,
            alpha, !training);
        add(RegionType.button, buttonTrain, secondColumn, buttonsTop, halfButton, buttonHeight,
            alpha, !training && Neuro.recordedAttacks() >= minAttacks
                && Neuro.datasetSamples() >= minSamples);
        add(RegionType.button, buttonFineTune, sidePadding, secondRow, halfButton, buttonHeight,
            alpha, model && !training && Neuro.datasetSamples() >= minSamples);
        add(RegionType.button, buttonDelete, secondColumn, secondRow, halfButton, buttonHeight,
            alpha, model && !training);
        add(RegionType.button, buttonStop, sidePadding, thirdRow, leftWidth, buttonHeight,
            alpha, training);

        add(RegionType.params, 0, sidePadding, paramsTop, leftWidth, paramsHeight, alpha, false);
        add(RegionType.slider, sliderEpochs, sliderX, paramsTop + sliderTop, sliderWidth,
            sliderHeight, alpha, !training);
        add(RegionType.slider, sliderRate, sliderX, paramsTop + sliderTop + sliderStride,
            sliderWidth, sliderHeight, alpha, !training);

        add(RegionType.bind, 0, sidePadding, bindTop, leftWidth, bindHeight, alpha, true);
        add(RegionType.preview, 0, previewX, previewTop,
            panelW - previewX - sidePadding, previewBottom - previewTop, alpha, true);
        add(RegionType.hint, 0, sidePadding, hintCenterY - 8.0F,
            designWidth - sidePadding * 2.0F, 16.0F, alpha, false);
    }

    private Region add(RegionType type, int id, float x, float y, float width, float height,
        float alpha, boolean enabled) {
        Region region = new Region(type, id);
        region.x = panelX + x * size;
        region.y = panelY + y * size;
        region.width = width * size;
        region.height = height * size;
        region.alpha = alpha;
        region.enabled = enabled;

        if (type.interactive) {
            region.hover = trackHover(type, id, inside(lastMouseX, lastMouseY, region.x, region.y,
                region.width, region.height));
        }

        regions.add(region);
        return region;
    }

    private float trackHover(RegionType type, int id, boolean pointer) {
        int key = type.ordinal() * 32 + id;
        float target = pointer ? 1.0F : 0.0F;
        float current = hovers.getOrDefault(key, target);
        float next = Motion.damp(current, target, hoverSpeed, frameDelta);

        if (Math.abs(target - next) < 0.002F) {
            next = target;
        }

        hovers.put(key, next);
        return next;
    }

    private void draw(Matrix4f matrix) {
        for (Region region : regions) {
            if (region.alpha <= 0.01F) {
                continue;
            }

            switch (region.type) {
                case dim -> drawDim(matrix, region);
                case panel -> drawPanel(matrix, region);
                case close -> drawClose(matrix, region);
                case status -> drawStatus(matrix, region);
                case button -> drawButton(matrix, region);
                case params -> drawParams(matrix, region);
                case slider -> drawSlider(matrix, region);
                case bind -> drawBind(matrix, region);
                case preview -> drawPreview(matrix, region);
                case hint -> drawHint(matrix, region);
            }
        }
    }

    private void drawDim(Matrix4f matrix, Region region) {
        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, RenderUtil.scaledWidth(),
            RenderUtil.scaledHeight(), 0.0F,
            Ui.withAlpha(Theme.dim(), Math.round(52.0F * region.alpha)));
    }

    private void drawPanel(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        float radius = panelRadius * size;

        if (HudConfig.blurEnabled) {
            RenderUtil.drawBlur(matrix, region.x, region.y, region.width, region.height, radius,
                0.9F * HudConfig.blurStrength, alpha);
        }

        Ui.ring(matrix, region.x, region.y, region.width, region.height, radius,
            Theme.hudBorder(), Math.round(26.0F * alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height, radius,
            Ui.withAlpha(Theme.panelBackground(), Math.round(244.0F * alpha)));
        RenderUtil.drawRoundedRect(matrix, region.x + radius, region.y + 0.5F * size,
            region.width - radius * 2.0F, size, 0.0F,
            Ui.withAlpha(Theme.hudBorder(), Math.round(14.0F * alpha)));

        float logoSize = 26.0F * size;
        float logoX = region.x + 16.0F * size;
        float logoY = region.y + 15.0F * size;
        RenderUtil.drawGlow(matrix, logoX + logoSize / 2.0F, logoY + logoSize / 2.0F,
            logoSize * 0.9F, 1.7F, Ui.withAlpha(Theme.accent(), Math.round(30.0F * alpha)));
        RenderUtil.drawRoundedRect(matrix, logoX, logoY, logoSize, logoSize, 8.0F * size,
            Ui.withAlpha(Theme.accent(), Math.round(30.0F * alpha)));
        Ui.glyph(matrix, iconFont, glyph(iconSpark), logoX + logoSize / 2.0F,
            logoY + logoSize / 2.0F, 12.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        float textX = region.x + 50.0F * size;
        rtitleCenter(matrix, "NeuroAura", textX, region.y + 26.0F * size, 12.0F,
            ct(Theme.textColor(), alpha));
        rtextCenter(matrix, "ИИ-ротация по твоему пвп", textX, region.y + 41.0F * size, 7.2F,
            ct(Theme.mutedColor(), alpha * 0.9F));

        RenderUtil.drawRoundedRect(matrix, region.x + radius, region.y + headerHeight * size,
            region.width - radius * 2.0F, size, 0.0F,
            Ui.withAlpha(Theme.topbarBorder(), Math.round(120.0F * alpha)));
    }

    private void drawClose(Matrix4f matrix, Region region) {
        if (region.hover > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                7.0F * size, Ui.withAlpha(Theme.segmentHoverBackground(),
                Math.round(170.0F * region.hover * region.alpha)));
        }

        int tint = Ui.mix(Theme.mutedColor(), Theme.textColor(), region.hover);
        Ui.glyph(matrix, iconFont, glyph(iconClose), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 9.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    private void drawStatus(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        float left = region.x + innerPadding * size;
        float right = region.x + region.width - innerPadding * size;
        float headerY = region.y + 16.0F * size;
        drawCard(matrix, region.x, region.y, region.width, region.height, alpha);

        rtextCenter(matrix, "Состояние", left, headerY, 7.2F,
            ct(Theme.mutedColor(), alpha * 0.9F));

        float chipRight = right;

        if (Neuro.recording()) {
            chipRight -= drawChip(matrix, chipRight, headerY, "запись", false, true, alpha)
                + 6.0F * size;
        }

        boolean model = Neuro.hasModel();
        drawChip(matrix, chipRight, headerY, model ? "модель готова" : "нет модели", model,
            false, alpha);

        String status = fitTitle(titleFont, Neuro.trainingStatus(), 11.0F,
            leftWidth - innerPadding * 2.0F - 4.0F);
        rtitleCenter(matrix, status, left, region.y + 44.0F * size, 11.0F,
            ct(Theme.textColor(), alpha));

        int attacks = Neuro.recordedAttacks();
        float labelY = region.y + 72.0F * size;
        float valueY = region.y + 88.0F * size;
        drawStat(matrix, "Удары", attacks + " / " + minAttacks, left, labelY, valueY,
            attacks >= minAttacks ? Theme.accent() : Theme.textColor(), alpha);
        drawStat(matrix, "Сэмплов", String.valueOf(Neuro.datasetSamples()),
            left + statColumn * size, labelY, valueY, Theme.textColor(), alpha);
        drawStat(matrix, "Сессия", String.valueOf(Neuro.recordedSamples()),
            left + statColumn * 2.0F * size, labelY, valueY, Theme.textColor(), alpha);

        float infoY = region.y + 110.0F * size;
        float barY = region.y + 118.0F * size;
        float barW = right - left;

        if (Neuro.training()) {
            int total = Math.max(1, Neuro.epochs());
            int epoch = Math.min(total, Math.round(Neuro.trainingProgress() * total));
            rtextCenter(matrix, "эпоха " + epoch + " / " + total, left, infoY, 7.0F,
                ct(Theme.mutedColor(), alpha));
            String loss = "loss " + String.format(Locale.ROOT, "%.4f", Neuro.trainingLoss());
            float lossW = Ui.width(textFont, loss, 7.0F * size);
            rtextCenter(matrix, loss, right - lossW, infoY, 7.0F, ct(Theme.accent(), alpha));
            drawProgress(matrix, left, barY, barW, clamp01(Neuro.trainingProgress()), alpha);
        } else {
            String summary = "эпох " + Neuro.epochs() + " · попыток " + Neuro.seeds();
            rtextCenter(matrix, summary, left, infoY, 7.0F, ct(Theme.mutedColor(), alpha * 0.85F));
            RenderUtil.drawRoundedRect(matrix, left, barY, barW, trackHeight * size,
                trackHeight * size / 2.0F,
                Ui.withAlpha(Theme.trackRest(), Math.round(80.0F * alpha)));
        }
    }

    private void drawStat(Matrix4f matrix, String label, String value, float x, float labelY,
        float valueY, int valueColor, float alpha) {
        rtextCenter(matrix, label, x, labelY, 6.8F, ct(Theme.mutedColor(), alpha * 0.85F));
        rtitleCenter(matrix, value, x, valueY, 10.0F, ct(valueColor, alpha));
    }

    private float drawChip(Matrix4f matrix, float right, float centerY, String label,
        boolean accent, boolean pulsing, float alpha) {
        float width = (dw(label, 6.5F) + 20.0F) * size;
        float height = 16.0F * size;
        float x = right - width;
        float y = centerY - height / 2.0F;
        int fill;

        if (pulsing) {
            fill = Ui.withAlpha(Theme.accent(), Math.round((34.0F + 26.0F * pulse()) * alpha));
        } else if (accent) {
            fill = Ui.withAlpha(Theme.accent(), Math.round(30.0F * alpha));
        } else {
            fill = Ui.withAlpha(Theme.segmentIdleBackground(), opaque(alpha));
        }

        RenderUtil.drawRoundedRect(matrix, x, y, width, height, height / 2.0F, fill);

        if (accent || pulsing) {
            Ui.ring(matrix, x, y, width, height, height / 2.0F, Theme.accent(),
                Math.round(110.0F * alpha));
        }

        float dotX = x + 8.0F * size;
        float dotY = centerY;
        RenderUtil.drawCircle(matrix, dotX, dotY, 2.0F * size,
            Ui.withAlpha(accent || pulsing ? Theme.accent() : Theme.mutedColor(), opaque(alpha)));
        rtextCenter(matrix, label, dotX + 5.0F * size, centerY, 6.5F,
            ct(accent || pulsing ? Theme.accent() : Theme.mutedColor(), alpha));
        return width;
    }

    private void drawProgress(Matrix4f matrix, float x, float y, float width, float progress,
        float alpha) {
        float height = trackHeight * size;
        float radius = height / 2.0F;
        float knobRadius = progressKnob * size / 2.0F;
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.trackRest(), Math.round(140.0F * alpha)));

        if (progress <= 0.0F) {
            return;
        }

        float fill = Math.max(height, width * progress);
        float knobX = x + fill;
        float knobY = y + height / 2.0F;
        RenderUtil.drawRoundedRect(matrix, x, y, fill, height, radius,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));
        RenderUtil.drawGlow(matrix, knobX, knobY, progressKnob * size, 1.6F,
            Ui.withAlpha(Theme.accent(), Math.round(56.0F * alpha)));
        RenderUtil.drawCircle(matrix, knobX, knobY, knobRadius,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));
    }

    private void drawButton(Matrix4f matrix, Region region) {
        int id = region.id;
        boolean enabled = region.enabled;
        boolean recording = id == buttonRecord && Neuro.recording();
        boolean primary = id == buttonTrain && enabled;
        boolean armed = id == buttonDelete && enabled && deleteArmed();
        float hover = region.hover;
        float alpha = region.alpha;
        float radius = buttonRadius * size;
        int fill;

        if (recording) {
            fill = Ui.withAlpha(Theme.accent(), Math.round((206.0F + 26.0F * hover) * alpha));
        } else if (!enabled) {
            fill = Ui.withAlpha(Theme.cardBackground(), Math.round(140.0F * alpha));
        } else if (primary || armed) {
            fill = Ui.withAlpha(Theme.accent(), Math.round((26.0F + 34.0F * hover) * alpha));
        } else {
            fill = Ui.withAlpha(Ui.mix(Theme.cardDisabled(), Theme.cardHover(), hover * 0.85F),
                opaque(alpha));
        }

        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height, radius,
            fill);

        if (!enabled) {
            Ui.border(matrix, region.x, region.y, region.width, region.height, radius,
                alpha * 0.16F);
        } else if (primary || armed) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, radius,
                Theme.accent(), Math.round((70.0F + 40.0F * hover) * alpha));
        } else {
            Ui.border(matrix, region.x, region.y, region.width, region.height, radius,
                alpha * (0.35F + 0.45F * hover));
        }

        if (recording) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, radius,
                Theme.accent(), Math.round(150.0F * alpha));
        }

        String label = buttonLabel(id);
        float textW = Ui.width(textFont, label, 8.0F * size);
        float centerX = region.x + region.width / 2.0F;
        float centerY = region.y + region.height / 2.0F;
        int tint;
        float textAlpha = alpha;

        if (recording) {
            tint = accentInk;
        } else if (!enabled) {
            tint = Theme.mutedColor();
            textAlpha = alpha * 0.45F;
        } else if (primary || armed) {
            tint = Theme.accent();
        } else {
            tint = Ui.mix(Theme.mutedColor(), Theme.textColor(), hover);
        }

        if (recording) {
            float dotX = centerX - textW / 2.0F - 8.0F * size;
            RenderUtil.drawCircle(matrix, dotX, centerY, 2.4F * size,
                Ui.withAlpha(accentInk, Math.round((120.0F + 120.0F * pulse()) * alpha)));
        }

        rtextCenter(matrix, label, centerX - textW / 2.0F, centerY, 8.0F, ct(tint, textAlpha));
    }

    private String buttonLabel(int id) {
        return switch (id) {
            case buttonRecord -> Neuro.recording() ? "Остановить" : "Тренировка";
            case buttonTrain -> "Обучить";
            case buttonFineTune -> "Дообучить";
            case buttonDelete -> deleteArmed() ? "Точно удалить?" : "Удалить модель";
            default -> "Стоп";
        };
    }

    private void drawParams(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        drawCard(matrix, region.x, region.y, region.width, region.height, alpha);
        rtextCenter(matrix, "Обучение", region.x + innerPadding * size,
            region.y + 16.0F * size, 7.2F, ct(Theme.mutedColor(), alpha * 0.9F));
    }

    private void drawSlider(Matrix4f matrix, Region region) {
        boolean held = heldSlider == region.id;
        boolean enabled = region.enabled;
        float alpha = region.alpha * (enabled ? 1.0F : 0.44F);
        float target = region.id == sliderEpochs ? epochsFraction() : seedsFraction();
        float shown = animateSlider(region.id, target, held);
        String label = region.id == sliderEpochs ? "Эпохи" : "Попытки";
        String value = region.id == sliderEpochs ? String.valueOf(Neuro.epochs())
            : String.valueOf(Neuro.seeds());
        float labelY = region.y + 8.0F * size;
        float trackY = region.y + 20.0F * size;
        float height = trackHeight * size;
        float radius = height / 2.0F;

        rtextCenter(matrix, label, region.x, labelY, 7.0F, ct(Theme.mutedColor(), alpha));
        float valueW = Ui.width(textFont, value, 7.0F * size);
        rtextCenter(matrix, value, region.x + region.width - valueW, labelY, 7.0F,
            ct(Theme.accent(), alpha));

        RenderUtil.drawRoundedRect(matrix, region.x, trackY, region.width, height, radius,
            Ui.withAlpha(Theme.trackRest(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, region.x, trackY, region.width * shown, height, radius,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        float knob = sliderKnob * size;
        float knobX = region.x + knob / 2.0F + shown * (region.width - knob);
        float knobY = trackY + height / 2.0F;

        if (held || region.hover > 0.01F) {
            float strength = Math.max(region.hover, held ? 1.0F : 0.0F);
            RenderUtil.drawGlow(matrix, knobX, knobY, knob * 1.2F, 1.6F,
                Ui.withAlpha(Theme.accent(), Math.round(50.0F * strength * alpha)));
        }

        RenderUtil.drawCircle(matrix, knobX, knobY, knob / 2.0F,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));
    }

    private float animateSlider(int id, float target, boolean immediate) {
        if (id == sliderEpochs) {
            epochsShown = immediate || epochsShown < 0.0F ? target
                : snapDamp(epochsShown, target, sliderDamp, frameDelta);
            return epochsShown;
        }

        rateShown = immediate || rateShown < 0.0F ? target
            : snapDamp(rateShown, target, sliderDamp, frameDelta);
        return rateShown;
    }

    private void drawBind(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        float centerY = region.y + region.height / 2.0F;
        float radius = 8.0F * size;
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            radius, Ui.withAlpha(Theme.cardBackground(), Math.round(246.0F * alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, radius, alpha * 0.5F);
        rtextCenter(matrix, "Бинд", region.x + innerPadding * size, centerY, 8.0F,
            ct(Theme.mutedColor(), alpha));

        float chipW = bindChipWidth * size;
        float chipH = bindChipHeight * size;
        float chipX = region.x + region.width - innerPadding * size - chipW;
        float chipY = centerY - chipH / 2.0F;
        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipW, chipH, chipH / 2.0F,
            Ui.withAlpha(Theme.segmentIdleBackground(), opaque(alpha)));

        if (binding) {
            Ui.ring(matrix, chipX, chipY, chipW, chipH, chipH / 2.0F, Theme.accent(),
                Math.round(170.0F * alpha));
        } else {
            Ui.ring(matrix, chipX, chipY, chipW, chipH, chipH / 2.0F, Theme.bindBorder(),
                Math.round((40.0F + 60.0F * region.hover) * alpha));
        }

        String label = binding ? "нажми клавишу…" : bindLabel();
        float textW = Ui.width(textFont, label, 7.0F * size);
        int tint = binding ? Theme.accent()
            : NeuroAura.instance.bind != GLFW.GLFW_KEY_UNKNOWN ? Theme.bindKey()
            : Theme.mutedColor();
        rtextCenter(matrix, label, chipX + (chipW - textW) / 2.0F, centerY, 7.0F,
            ct(tint, alpha));
    }

    private void drawPreview(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        drawCard(matrix, region.x, region.y, region.width, region.height, alpha);

        List<float[]> points = List.of();
        float left = region.x + innerPadding * size;
        float headerY = region.y + 16.0F * size;
        rtextCenter(matrix, "Точки попаданий", left, headerY, 7.2F,
            ct(Theme.mutedColor(), alpha * 0.9F));
        String count = Math.min(points.size(), maxHitDots) + " / " + maxHitDots;
        float countW = Ui.width(textFont, count, 7.0F * size);
        rtextCenter(matrix, count, region.x + region.width - innerPadding * size - countW,
            headerY, 7.0F, ct(Theme.accent(), alpha));

        float stageX = region.x + previewInset * size;
        float stageY = region.y + previewHeader * size;
        float stageW = region.width - previewInset * 2.0F * size;
        float stageH = region.height - (previewHeader + previewFooter) * size;
        float stageRadius = 8.0F * size;
        RenderUtil.drawRoundedRect(matrix, stageX, stageY, stageW, stageH, stageRadius,
            Ui.withAlpha(Theme.cardDisabled(), Math.round(170.0F * alpha)));
        Ui.border(matrix, stageX, stageY, stageW, stageH, stageRadius, alpha * 0.3F);

        if (region.hover > 0.01F) {
            Ui.ring(matrix, stageX, stageY, stageW, stageH, stageRadius, Theme.accent(),
                Math.round(36.0F * region.hover * alpha));
        }

        RenderUtil.drawGlow(matrix, stageX + stageW / 2.0F, stageY + stageH * 0.94F,
            stageW * 0.34F, 1.6F, Ui.withAlpha(Theme.accent(), Math.round(24.0F * alpha)));

        rtextCenter(matrix, "зажми и крути", left, region.y + region.height - 12.0F * size,
            6.5F, ct(Theme.mutedColor(), alpha * 0.6F));

        StevePreview.hitPoints(points);
        StevePreview.requestNeutral(stageX, stageY, stageW, stageH, alpha);
    }

    private void drawHint(Matrix4f matrix, Region region) {
        String hint = "В Aura выбери ротацию «Нейро»";
        float width = Ui.width(textFont, hint, 7.5F * size);
        rtextCenter(matrix, hint, region.x + (region.width - width) / 2.0F,
            region.y + region.height / 2.0F, 7.5F, ct(Theme.mutedColor(), region.alpha * 0.85F));
    }

    private void drawCard(Matrix4f matrix, float x, float y, float width, float height,
        float alpha) {
        float radius = cardRadius * size;
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            Ui.withAlpha(Theme.cardBackground(), Math.round(246.0F * alpha)));
        Ui.border(matrix, x, y, width, height, radius, alpha * 0.5F);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) {
            return true;
        }

        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }

        for (int index = regions.size() - 1; index >= 0; index--) {
            Region region = regions.get(index);

            if (region.alpha <= 0.01F
                || !inside(click.x(), click.y(), region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (clickRegion(region, click.x())) {
                return true;
            }
        }

        binding = false;

        if (inside(click.x(), click.y(), panelX, panelY, panelW * size, panelH * size)) {
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    private boolean clickRegion(Region region, double mouseX) {
        switch (region.type) {
            case close -> {
                beginClose();
                return true;
            }
            case button -> {
                binding = false;

                if (region.enabled) {
                    runButton(region.id);
                }

                return true;
            }
            case slider -> {
                binding = false;

                if (region.enabled) {
                    heldSlider = region.id;
                    applySlider(region.id, mouseX);
                }

                return true;
            }
            case bind -> {
                binding = !binding;
                return true;
            }
            case preview -> {
                binding = false;
                rotating = true;
                return true;
            }
            case panel -> {
                binding = false;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void runButton(int id) {
        switch (id) {
            case buttonRecord -> {
                if (Neuro.recording()) {
                    Neuro.stopRecording();
                } else {
                    Neuro.startRecording();
                }
            }
            case buttonTrain -> Neuro.train(true);
            case buttonFineTune -> Neuro.train(false);
            case buttonDelete -> {
                if (deleteArmed()) {
                    Neuro.deleteModel();
                    deleteArmedUntil = 0L;
                } else {
                    deleteArmedUntil = System.currentTimeMillis() + deleteConfirmMillis;
                }
            }
            case buttonStop -> Neuro.stopTraining();
        }
    }

    private boolean deleteArmed() {
        return System.currentTimeMillis() < deleteArmedUntil;
    }

    private void applySlider(int id, double mouseX) {
        float knob = sliderKnob * size;
        float x = panelX + (sidePadding + innerPadding) * size;
        float width = (leftWidth - innerPadding * 2.0F) * size;

        if (width <= knob) {
            return;
        }

        float fraction = clamp01((float) ((mouseX - x - knob / 2.0F) / (width - knob)));

        if (id == sliderEpochs) {
            int steps = (maxEpochs - minEpochs) / epochStep;
            Neuro.setEpochs(minEpochs + Math.round(fraction * steps) * epochStep);
            return;
        }

        Neuro.setSeeds(minSeeds + Math.round(fraction * (maxSeeds - minSeeds)));
    }

    private float epochsFraction() {
        return clamp01((Neuro.epochs() - minEpochs) / (float) (maxEpochs - minEpochs));
    }

    private float seedsFraction() {
        return clamp01((Neuro.seeds() - minSeeds) / (float) (maxSeeds - minSeeds));
    }

    private static String bindLabel() {
        int bind = NeuroAura.instance.bind;

        if (bind == GLFW.GLFW_KEY_UNKNOWN) {
            return "нет";
        }

        String name = InputUtil.fromKeyCode(new KeyInput(bind, 0, 0)).getLocalizedText()
            .getString();
        return name.isEmpty() ? "клавиша" : name;
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (heldSlider >= 0) {
            applySlider(heldSlider, click.x());
            return true;
        }

        if (rotating) {
            StevePreview.rotate((float) deltaX, (float) deltaY);
            return true;
        }

        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        heldSlider = -1;
        rotating = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding) {
            if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
                NeuroAura.instance.bind = input.key();
                NeuroAura.instance.bindDown = true;
            }

            binding = false;
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            beginClose();
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private float dw(String value, float fontSize) {
        return fontWidth(textFont, value, fontSize);
    }

    private float fontWidth(MsdfFont font, String value, float fontSize) {
        return Ui.width(font, value, fontSize * size) / Math.max(0.01F, size);
    }

    private String fitTitle(MsdfFont font, String value, float fontSize, float maxWidth) {
        if (fontWidth(font, value, fontSize) <= maxWidth) {
            return value;
        }

        for (int cut = value.length() - 1; cut > 0; cut--) {
            String candidate = value.substring(0, cut).stripTrailing() + "...";

            if (fontWidth(font, candidate, fontSize) <= maxWidth) {
                return candidate;
            }
        }

        return "...";
    }

    private float capPx(MsdfFont font, float fontSize) {
        MsdfGlyph cap = font.getGlyph('H');
        return (cap == null ? 0.7F : cap.bearingY) * fontSize * size / font.getEmSize();
    }

    private void textAt(Matrix4f matrix, MsdfFont font, String value, float x, float y,
        float fontSize, int color) {
        MsdfGlyph cap = font.getGlyph('H');
        float capH = cap == null ? 0.7F : cap.bearingY;
        float px = fontSize * size;
        Ui.text(matrix, font, value, x, y - (font.getAscender() - capH) * px / font.getEmSize(),
            px, color);
    }

    private void rtextCenter(Matrix4f matrix, String value, float x, float centerY,
        float fontSize, int color) {
        textAt(matrix, textFont, value, x, centerY - capPx(textFont, fontSize) / 2.0F, fontSize,
            color);
    }

    private void rtitleCenter(Matrix4f matrix, String value, float x, float centerY,
        float fontSize, int color) {
        textAt(matrix, titleFont, value, x, centerY - capPx(titleFont, fontSize) / 2.0F, fontSize,
            color);
    }

    private int ct(int color, float alpha) {
        return Ui.withAlpha(color, opaque(alpha));
    }

    private static String glyph(int codepoint) {
        return String.valueOf((char) codepoint);
    }

    private static float pulse() {
        return 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() * 0.006F);
    }

    private static int opaque(float alpha) {
        return Math.round(255.0F * alpha);
    }

    private static boolean inside(double mouseX, double mouseY, float x, float y, float width,
        float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private static float easeOut(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float snapDamp(float current, float target, float speed, float delta) {
        if (Math.abs(target - current) < 0.002F) {
            return target;
        }

        return target + (current - target) * (float) Math.exp(-speed * delta);
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static final class Region {
        private final RegionType type;
        private final int id;
        private float x;
        private float y;
        private float width;
        private float height;
        private float alpha;
        private float hover;
        private boolean enabled = true;

        private Region(RegionType type, int id) {
            this.type = type;
            this.id = id;
        }
    }

    private enum RegionType {
        dim(false),
        panel(false),
        close(true),
        status(false),
        button(true),
        params(false),
        slider(true),
        bind(true),
        preview(true),
        hint(false);

        private final boolean interactive;

        RegionType(boolean interactive) {
            this.interactive = interactive;
        }
    }
}
