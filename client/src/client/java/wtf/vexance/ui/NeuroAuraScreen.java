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
import wtf.vexance.combat.neuro.NeuroModel;
import wtf.vexance.config.HudConfig;
import wtf.vexance.modules.impl.combat.NeuroAura;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.msdf.MsdfGlyph;

public final class NeuroAuraScreen extends Screen {
    private static final float designWidth = 720.0F;
    private static final float designHeight = 520.0F;
    private static final float viewportMargin = 40.0F;
    private static final float panelRadius = 24.0F;
    private static final float sidePadding = 36.0F;
    private static final float goalTop = 78.0F;
    private static final float goalHeight = 118.0F;
    private static final float primaryWidth = 340.0F;
    private static final float primaryHeight = 50.0F;
    private static final float primaryTop = 212.0F;
    private static final float secondaryTop = 276.0F;
    private static final float secondaryHeight = 38.0F;
    private static final float secondaryGap = 12.0F;
    private static final float trainWidth = 200.0F;
    private static final float actionWidth = 150.0F;
    private static final float noteTop = 322.0F;
    private static final float noteHeight = 18.0F;
    private static final float sparkHeight = 30.0F;
    private static final float modelLineHeight = 22.0F;
    private static final float sliderHeight = 38.0F;
    private static final float sliderGap = 24.0F;
    private static final float footerHeight = 28.0F;
    private static final float sliderKnob = 11.0F;
    private static final float trackHeight = 4.0F;
    private static final float rowsPerSecond = 20.0F;
    private static final int buttonRecord = 0;
    private static final int buttonTrain = 1;
    private static final int buttonFineTune = 2;
    private static final int buttonDelete = 3;
    private static final int sliderEpochs = 0;
    private static final int sliderSeeds = 1;
    private static final int minEpochs = Neuro.minEpochs;
    private static final int maxEpochs = Neuro.maxEpochs;
    private static final int epochStep = 10;
    private static final int minSeeds = Neuro.minSeeds;
    private static final int maxSeeds = Neuro.maxSeeds;
    private static final long deleteConfirmMillis = 3000L;
    private static final int iconClose = 0xE72B;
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
    private boolean binding;
    private long deleteArmedUntil;
    private int heldSlider = -1;
    private float epochsShown = -1.0F;
    private float seedsShown = -1.0F;

    private MsdfFont textFont;
    private MsdfFont titleFont;
    private MsdfFont iconFont;

    private final List<Region> regions = new ArrayList<>();
    private final Map<Integer, Float> hovers = new HashMap<>();

    public NeuroAuraScreen() {
        super(Text.literal("NeuroAura"));
    }

    @Override
    public void close() {
        beginClose();
    }

    private void beginClose() {
        closing = true;
        binding = false;
        heldSlider = -1;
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

    private int goalCurrent() {
        int total = Neuro.datasetSamples();

        if (Neuro.recording()) {
            total = Math.max(total, Neuro.recordedSamples());
        }

        return Math.min(total, Neuro.requiredRows());
    }

    private void buildLayout() {
        regions.clear();
        float alpha = easeOut(openProgress);
        float contentWidth = panelW - sidePadding * 2.0F;
        boolean training = Neuro.training();
        boolean recording = Neuro.recording();
        boolean trainedModel = Neuro.trainedModelActive();
        boolean readyToTrain = !training && !recording && goalCurrent() >= Neuro.requiredRows();
        boolean hasHistory = Neuro.lossHistory().length > 0;
        float cursor = noteTop + noteHeight + 8.0F;
        float secondaryTotal = trainWidth + actionWidth * 2.0F + secondaryGap * 2.0F;
        float secondaryX = (panelW - secondaryTotal) / 2.0F;
        float halfSlider = (contentWidth - sliderGap) / 2.0F;

        add(RegionType.dim, 0, -panelX / size, -panelY / size,
            RenderUtil.scaledWidth() / size, RenderUtil.scaledHeight() / size, alpha, false);
        add(RegionType.panel, 0, 0.0F, 0.0F, panelW, panelH, alpha, false);
        add(RegionType.close, 0, panelW - 52.0F, 20.0F, 24.0F, 24.0F, alpha, true);
        add(RegionType.goal, 0, sidePadding, goalTop, contentWidth, goalHeight, alpha, false);
        add(RegionType.button, buttonRecord, (panelW - primaryWidth) / 2.0F, primaryTop,
            primaryWidth, primaryHeight, alpha, !training);
        add(RegionType.button, buttonTrain, secondaryX, secondaryTop, trainWidth, secondaryHeight,
            alpha, training || readyToTrain);
        add(RegionType.button, buttonFineTune, secondaryX + trainWidth + secondaryGap, secondaryTop,
            actionWidth, secondaryHeight,
            alpha, trainedModel && readyToTrain);
        add(RegionType.button, buttonDelete, secondaryX + trainWidth + actionWidth + secondaryGap * 2.0F,
            secondaryTop, actionWidth, secondaryHeight, alpha, trainedModel && !training);
        add(RegionType.note, 0, sidePadding, noteTop, contentWidth, noteHeight, alpha, false);

        if (hasHistory) {
            add(RegionType.spark, 0, sidePadding, cursor, contentWidth, sparkHeight, alpha, false);
            cursor += sparkHeight + 12.0F;
        }

        add(RegionType.modelLine, 0, sidePadding, cursor, contentWidth, modelLineHeight, alpha, false);
        cursor += modelLineHeight + 12.0F;
        add(RegionType.slider, sliderEpochs, sidePadding, cursor, halfSlider, sliderHeight,
            alpha, !training);
        add(RegionType.slider, sliderSeeds, sidePadding + halfSlider + sliderGap, cursor, halfSlider,
            sliderHeight, alpha, !training);
        cursor += sliderHeight + 14.0F;
        add(RegionType.footer, 0, sidePadding, cursor, contentWidth, footerHeight, alpha, true);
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
                case goal -> drawGoal(matrix, region);
                case button -> drawButton(matrix, region);
                case note -> drawNote(matrix, region);
                case spark -> drawSpark(matrix, region);
                case modelLine -> drawModelLine(matrix, region);
                case slider -> drawSlider(matrix, region);
                case footer -> drawFooter(matrix, region);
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

        float textX = region.x + sidePadding * size;
        rtitleCenter(matrix, "NeuroAura", textX, region.y + 36.0F * size, 20.0F,
            ct(Theme.textColor(), alpha));
        rtextCenter(matrix, "ИИ-ротация, которая учится на твоём бое", textX,
            region.y + 58.0F * size, 10.0F, ct(Theme.mutedColor(), alpha * 0.9F));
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

    private void drawGoal(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        float centerX = region.x + region.width / 2.0F;
        boolean training = Neuro.training();
        boolean recording = Neuro.recording();
        boolean fake = Neuro.fakeSessionActive();
        int goal = Neuro.requiredRows();
        int current = goalCurrent();
        boolean reached = current >= goal && !training;

        String label;

        if (training) {
            label = "ОБУЧЕНИЕ МОДЕЛИ";
        } else if (recording) {
            label = fake ? "БОЙ С ФЕЙКОМ · ИДЁТ ЗАПИСЬ" : "ЗАПИСЬ БОЯ · ИДЁТ";
        } else if (reached) {
            label = "ДАННЫХ ХВАТИТ";
        } else {
            label = fake ? "БОЙ С ФЕЙКОМ" : "ЗАПИСЬ БОЯ";
        }

        float labelW = Ui.width(textFont, label, 10.0F * size);
        rtextCenter(matrix, label, centerX - labelW / 2.0F, region.y + 22.0F * size, 10.0F,
            ct(reached ? Theme.accent() : Theme.mutedColor(), alpha * 0.9F));

        String big;

        if (training) {
            big = Math.round(clamp01(Neuro.trainingProgress()) * 100.0F) + "%";
        } else {
            big = formatClock((int) (current / rowsPerSecond)) + " / 0:30";
        }

        float bigW = Ui.width(titleFont, big, 44.0F * size);
        rtitleCenter(matrix, big, centerX - bigW / 2.0F, region.y + 62.0F * size, 44.0F,
            ct(Theme.textColor(), alpha));

        float barY = region.y + 90.0F * size;
        float barH = 6.0F * size;
        float fraction = training ? clamp01(Neuro.trainingProgress())
            : clamp01(current / (float) goal);
        RenderUtil.drawRoundedRect(matrix, region.x, barY, region.width, barH, barH / 2.0F,
            Ui.withAlpha(Theme.trackRest(), Math.round(140.0F * alpha)));

        if (fraction > 0.0F) {
            float fill = Math.max(barH, region.width * fraction);
            RenderUtil.drawRoundedRect(matrix, region.x, barY, fill, barH, barH / 2.0F,
                Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        String reason;
        int reasonColor = Theme.mutedColor();

        if (training) {
            int total = Math.max(1, Neuro.epochs());
            int epoch = Math.min(total, Neuro.trainingEpoch());
            int seed = Math.min(Math.max(1, Neuro.seeds()), Neuro.trainingSeed());
            reason = "попытка " + seed + " из " + Neuro.seeds() + " · эпоха " + epoch + "/" + total
                + " · val " + String.format(Locale.ROOT, "%.4f", Neuro.trainingLoss());
        } else if (recording) {
            reason = fake ? "бей фейка — остановлю сама на 30 секундах"
                : "бейся руками, как обычно — пишем всё движение мыши";
        } else if (reached) {
            reason = "можно обучать";
            reasonColor = Theme.accent();
        } else {
            reason = "не хватает ещё " + (int) Math.ceil((goal - current) / rowsPerSecond)
                + " сек боя" + (fake ? " с фейком" : "");
        }

        float reasonW = Ui.width(textFont, reason, 11.0F * size);
        rtextCenter(matrix, reason, centerX - reasonW / 2.0F, region.y + 112.0F * size, 11.0F,
            ct(reasonColor, alpha));
    }

    private void drawButton(Matrix4f matrix, Region region) {
        int id = region.id;
        boolean enabled = region.enabled;
        boolean recording = id == buttonRecord && Neuro.recording();
        boolean primary = id == buttonRecord;
        boolean trainingStop = id == buttonTrain && Neuro.training();
        boolean armed = id == buttonDelete && deleteArmed();
        float hover = region.hover;
        float alpha = region.alpha;
        float radius = region.height / 2.0F;
        int fill;

        if (primary && enabled) {
            fill = Ui.withAlpha(Theme.accent(), Math.round((208.0F + 30.0F * hover) * alpha));
        } else if (!enabled) {
            fill = Ui.withAlpha(Theme.cardBackground(), Math.round(140.0F * alpha));
        } else if (trainingStop || armed) {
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
        } else if (primary || trainingStop || armed) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, radius,
                Theme.accent(), Math.round((110.0F + 60.0F * hover) * alpha));
        } else {
            Ui.border(matrix, region.x, region.y, region.width, region.height, radius,
                alpha * (0.35F + 0.45F * hover));
        }

        String label = buttonLabel(id);
        float fontSize = primary ? 13.0F : 10.5F;
        float textW = Ui.width(textFont, label, fontSize * size);
        float centerX = region.x + region.width / 2.0F;
        float centerY = region.y + region.height / 2.0F;
        int tint;
        float textAlpha = alpha;

        if (primary && enabled) {
            tint = accentInk;
        } else if (!enabled) {
            tint = Theme.mutedColor();
            textAlpha = alpha * 0.45F;
        } else if (trainingStop || armed) {
            tint = Theme.accent();
        } else {
            tint = Ui.mix(Theme.mutedColor(), Theme.textColor(), hover);
        }

        if (recording) {
            float dotX = centerX - textW / 2.0F - 10.0F * size;
            RenderUtil.drawCircle(matrix, dotX, centerY, 3.0F * size,
                Ui.withAlpha(accentInk, Math.round((120.0F + 120.0F * pulse()) * alpha)));
        }

        float textX = centerX - textW / 2.0F;
        if (recording) {
            textX = centerX - textW / 2.0F + 4.0F * size;
        }

        rtextCenter(matrix, label, textX, centerY, fontSize, ct(tint, textAlpha));
    }

    private String buttonLabel(int id) {
        return switch (id) {
            case buttonRecord -> Neuro.recording() ? "Остановить запись" : "Записать бой";
            case buttonTrain -> Neuro.training() ? "Остановить обучение" : "Обучить модель";
            case buttonFineTune -> "Дообучить";
            case buttonDelete -> deleteArmed() ? "Точно удалить?" : "Удалить модель";
            default -> "";
        };
    }

    private void drawNote(Matrix4f matrix, Region region) {
        if (Neuro.training()) {
            return;
        }

        String text;

        if (Neuro.recording()) {
            text = "сначала останови запись — потом обучение";
        } else if (goalCurrent() < Neuro.requiredRows()) {
            text = "обучение включится после 30 сек боя"
                + (Neuro.fakeSessionActive() ? " с фейком" : "");
        } else if (!Neuro.trainedModelActive()) {
            text = "сначала обучи модель — потом можно дообучать и удалять";
        } else {
            return;
        }

        float textW = Ui.width(textFont, text, 10.0F * size);
        float x = region.x + (region.width - textW) / 2.0F;
        rtextCenter(matrix, text, x, region.y + region.height / 2.0F, 10.0F,
            ct(Theme.mutedColor(), region.alpha * 0.9F));
    }

    private void drawSpark(Matrix4f matrix, Region region) {
        float[] history = Neuro.lossHistory();

        if (history.length == 0) {
            return;
        }

        float minimum = Float.MAX_VALUE;
        float maximum = -Float.MAX_VALUE;
        for (float value : history) {
            minimum = Math.min(minimum, value);
            maximum = Math.max(maximum, value);
        }

        if (maximum - minimum < 1.0E-6F) {
            maximum = minimum + 1.0F;
        }

        float barGap = 2.0F * size;
        int maxBars = Math.max(1, (int) (region.width / (barGap + 1.0F)));
        int bars = Math.min(history.length, maxBars);
        float barW = (region.width - barGap * (bars - 1)) / bars;

        for (int bar = 0; bar < bars; bar++) {
            int source = bars == history.length ? bar
                : (int) ((long) bar * history.length / bars);
            float value = history[source];
            float fraction = (value - minimum) / (maximum - minimum);
            float barH = Math.max(3.0F * size, fraction * region.height);
            float barX = region.x + bar * (barW + barGap);
            float barY = region.y + region.height - barH;
            boolean last = bar == bars - 1 && bars == history.length;
            int color = last ? Theme.textColor() : Theme.accent();
            float radius = Math.min(barW, barH) / 2.0F;
            RenderUtil.drawRoundedRect(matrix, barX, barY, barW, barH, radius,
                Ui.withAlpha(color, Math.round((last ? 235.0F : 110.0F + 110.0F * fraction) * region.alpha)));
        }
    }

    private void drawModelLine(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        NeuroModel model = Neuro.activeModel();
        String text;

        if (model == null) {
            text = "модель: нет (базовый приор почти не работает)";
        } else if (model.trainingSamples() <= 0) {
            text = "модель: базовая · GRU H" + model.hiddenSize() + " · смесь K" + model.mixtureSize();
        } else {
            text = "модель: " + Neuro.activeModelName() + " · val "
                + String.format(Locale.ROOT, "%.4f", model.validationLoss())
                + " · GRU H" + model.hiddenSize() + " · смесь K" + model.mixtureSize()
                + " · обучена на " + model.trainingSamples() + " строк";
        }

        float textW = Ui.width(textFont, text, 10.5F * size);
        float x = region.x + (region.width - textW) / 2.0F;
        rtextCenter(matrix, text, x, region.y + region.height / 2.0F, 10.5F,
            ct(Theme.mutedColor(), alpha * 0.9F));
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
        float labelY = region.y + 10.0F * size;
        float trackY = region.y + 28.0F * size;
        float height = trackHeight * size;
        float radius = height / 2.0F;

        rtextCenter(matrix, label, region.x, labelY, 10.0F, ct(Theme.mutedColor(), alpha));
        float valueW = Ui.width(textFont, value, 10.0F * size);
        rtextCenter(matrix, value, region.x + region.width - valueW, labelY, 10.0F,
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

        seedsShown = immediate || seedsShown < 0.0F ? target
            : snapDamp(seedsShown, target, sliderDamp, frameDelta);
        return seedsShown;
    }

    private void drawFooter(Matrix4f matrix, Region region) {
        float alpha = region.alpha;
        float centerY = region.y + region.height / 2.0F;
        String hint = "В Aura выбери ротацию «Нейро»";
        rtextCenter(matrix, hint, region.x, centerY, 10.5F,
            ct(Theme.mutedColor(), alpha * 0.85F));

        float chipW = 150.0F * size;
        float chipH = 26.0F * size;
        float chipX = region.x + region.width - chipW;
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
        float textW = Ui.width(textFont, label, 10.0F * size);
        int tint = binding ? Theme.accent()
            : NeuroAura.instance.bind != GLFW.GLFW_KEY_UNKNOWN ? Theme.bindKey()
            : Theme.mutedColor();
        rtextCenter(matrix, label, chipX + (chipW - textW) / 2.0F, centerY, 10.0F,
            ct(tint, alpha));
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
            case footer -> {
                if (insideLastFooterChip()) {
                    binding = !binding;
                }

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

    private boolean insideLastFooterChip() {
        for (Region region : regions) {
            if (region.type == RegionType.footer) {
                float chipW = 150.0F * size;
                float chipX = region.x + region.width - chipW;
                return inside(lastMouseX, lastMouseY, chipX, region.y, chipW, region.height);
            }
        }

        return false;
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
            case buttonTrain -> {
                if (Neuro.training()) {
                    Neuro.stopTraining();
                } else {
                    Neuro.train(true);
                }
            }
            case buttonFineTune -> Neuro.train(false);
            case buttonDelete -> {
                if (deleteArmed()) {
                    Neuro.deleteModel();
                    deleteArmedUntil = 0L;
                } else {
                    deleteArmedUntil = System.currentTimeMillis() + deleteConfirmMillis;
                }
            }
        }
    }

    private boolean deleteArmed() {
        return System.currentTimeMillis() < deleteArmedUntil;
    }

    private void applySlider(int id, double mouseX) {
        Region region = null;

        for (Region candidate : regions) {
            if (candidate.type == RegionType.slider && candidate.id == id) {
                region = candidate;
                break;
            }
        }

        if (region == null) {
            return;
        }

        float knob = sliderKnob * size;

        if (region.width <= knob) {
            return;
        }

        float fraction = clamp01((float) ((mouseX - region.x - knob / 2.0F) / (region.width - knob)));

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
            return "нет клавиши";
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

        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        heldSlider = -1;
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

    private static String formatClock(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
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
        goal(false),
        button(true),
        note(false),
        spark(false),
        modelLine(false),
        slider(true),
        footer(true);

        private final boolean interactive;

        RegionType(boolean interactive) {
            this.interactive = interactive;
        }
    }
}
