package wtf.vexance.ui;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.net.URI;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.ClientInfo;
import wtf.vexance.config.HudConfig;
import wtf.vexance.render.Batching;
import wtf.vexance.render.Motion;
import wtf.vexance.render.PlayerHeads;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.blur.KawasePipeline;
import wtf.vexance.render.image.ImagePipeline;
import wtf.vexance.render.image.ResourceTexture;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.shape.ShapePipeline;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.ui.clickgui.elements.ToggleElement;
import wtf.vexance.ui.vanilla.MenuBackdrop;

public class MainMenuScreen extends Screen {
    private static final float designHeight = 590.0F;
    private static final float wildDesignWidth = 2080.0F;
    private static final float wildDesignHeight = 990.0F;
    private static final float pageMargin = 56.0F;
    private static final float settingsPanelWidth = 548.0F;
    private static final float settingsPanelHeight = 416.0F;
    private static final float settingsPadding = 22.0F;
    private static final float settingsGap = 10.0F;
    private static final float settingsStyleHeight = 42.0F;
    private static final float settingsSwatchHeightRatio = 0.62F;
    private static final float settingsActionHeight = 40.0F;
    private static final float settingsSoundOffsetY = 292.0F;
    private static final float settingsSoundHeight = 28.0F;
    private static final float designWidth = 732.0F;
    private static final float cardGap = 12.0F;
    private static final float cardHeight = 136.0F;
    private static final float chipGap = 8.0F;
    private static final float chipHeight = 38.0F;
    private static final float contentWidth = 620.0F;
    private static final int iconSettings = 0xE57F;
    private static final int iconExit = 0xE3E0;
    private static final int iconLanguage = 0xE391;
    private static final int iconSolo = 0xE6DD;
    private static final int iconMulti = 0xE31F;
    private static final int iconUsers = 0xE6E3;
    private static final int iconTrash = 0xE6A1;
    private static final int iconCross = 0xE72B;
    private static final int iconCheck = 0xE155;
    private static final int iconArrow = 0xE050;
    private static final int iconChevronDown = 0xE15E;
    private static final int iconChevronRight = 0xE162;
    private static final int iconTelegram = 0xE574;
    private static final String telegramUrl = "https://t.me/vexancedlc";
    private static final String developerUrl = "https://t.me/hatedfame";

    private static final String[] chipLabels = {"Настройки", "Аккаунты", "Язык", "Выход"};
    private static final int[] chipIcons = {iconSettings, iconUsers, iconLanguage, iconExit};
    private static final String[] wildLabels = {"Одиночная игра", "Сетевая игра",
        "Аккаунты", "Выход"};
    private static final int[] wildIcons = {iconSolo, iconMulti, iconUsers, iconExit};
    private static final int[] wildTrailingIcons = {iconArrow, iconArrow, iconUsers, iconExit};
    private static final int[] wildHeaderIcons = {iconLanguage, iconUsers, iconSettings,
        iconExit};
    private static final String[] greetingMorning = {"Доброе утро,", "Чашечку кофе,",
        "Бодрое утро,"};
    private static final String[] greetingAfternoon = {"Добрый день,", "Поиграем,",
        "Чем займёмся,"};
    private static final String[] greetingEvening = {"Добрый вечер,", "Хороший вечер,",
        "Самое время поиграть,"};
    private static final String[] greetingNight = {"Доброй ночи,", "Ещё не спишь,",
        "Ночная сессия,"};

    private MsdfFont font;
    private MsdfFont titleFont;
    private MsdfFont glyphFont;
    private MsdfFont logoFont;

    private final float[] chipHover = new float[chipLabels.length];
    private final float[] wildHover = new float[wildLabels.length];
    private final float[] wildIconHover = new float[4];
    private final float[] wildIconX = new float[4];
    private float singleHover;
    private float multiHover;
    private float accountHover;
    private float telegramHover;
    private float developerHover;
    private float developerFade;
    private boolean developerOpen;
    private boolean wild;
    private float wildUnit;
    private float wildButtonW;
    private float wildButtonH;
    private float wildButtonRadius;
    private float wildButtonGap;
    private float wildButtonsY;
    private float wildTitleY;
    private float wildIconY;
    private float wildIconSize;

    private long lastNanos;
    private float frameDelta = 0.016F;
    private float appear;
    private float cursorX = 0.5F;
    private float cursorY = 0.5F;
    private float cursorTargetX = 0.5F;
    private float cursorTargetY = 0.5F;

    private float height;
    private float unit;
    private float heroX;
    private float heroW;
    private float headerCenterY;
    private float greetHeadY;
    private float greetNameY;
    private float subtitleY;
    private float cardsY;
    private float cardW;
    private float chipsY;
    private float chipW;
    private float footerY;

    private String greeting;

    private boolean altsLoaded;
    private boolean altsOpen;
    private float altsFade;
    private boolean menuSettingsOpen;
    private float menuSettingsFade;
    private float settingsPanelX;
    private float settingsPanelY;
    private float settingsPanelW;
    private float settingsPanelH;
    private float settingsPanelDrawY;
    private float settingsStyleOffsetY;
    private float settingsStyleW;
    private final float[] settingsStyleHover = new float[HudConfig.menuStyleNames.length];
    private float settingsSwatchOffsetY;
    private float settingsSwatchW;
    private float settingsSwatchH;
    private final float[] settingsSwatchHover = new float[MenuBackdrop.wallpaperCount()];
    private float settingsSoundHover;
    private String altInput = "";
    private boolean altFieldFocused;
    private int altScroll;
    private float altPanelX;
    private float altPanelY;
    private float altPanelW;
    private float altPanelH;
    private float altFieldY;
    private float altFieldH;
    private float altListY;
    private float altListH;
    private float altButtonsY;
    private float altRowH;
    private float altCloseX;
    private float altCloseY;
    private final float[] altRowHover = new float[12];
    private final float[] altButtonHover = new float[3];

    public MainMenuScreen() {
        super(Text.literal(ClientInfo.fullTitle()));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (!loadFonts()) {
            return;
        }

        wild = HudConfig.menuStyle == HudConfig.menuWild;
        cursorTargetX = Math.max(0.0F, Math.min(1.0F, mouseX / RenderUtil.scaledWidth()));
        cursorTargetY = Math.max(0.0F, Math.min(1.0F, mouseY / RenderUtil.scaledHeight()));
        long now = System.nanoTime();
        frameDelta = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        appear = Motion.damp(appear, 1.0F, 5.5F, frameDelta);
        altsFade = Motion.damp(altsFade, (altsOpen ? 1.0F : 0.0F), 12.0F, frameDelta);
        menuSettingsFade = Motion.damp(menuSettingsFade, (menuSettingsOpen ? 1.0F : 0.0F), 12.0F, frameDelta);
        boolean modal = menuSettingsFade > 0.05F || altsFade > 0.05F;
        developerFade = Motion.damp(developerFade, (developerOpen && !modal ? 1.0F : 0.0F),
            12.0F, frameDelta);

        if (!altsLoaded) {
            Alts.load();
            altsLoaded = true;
            greeting = pickGreeting();
        }

        layout();

        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix, mouseX, mouseY));
    }

    private boolean loadFonts() {
        if (font == null) {
            font = Msdf.font("inter");
            titleFont = Msdf.font("inter-semibold");
            glyphFont = Msdf.font("icons");
            logoFont = Msdf.font("logo");
        }

        return font != null && titleFont != null && glyphFont != null && logoFont != null;
    }

    private String pickGreeting() {
        int hour = LocalTime.now().getHour();
        String[] phrases = hour >= 5 && hour < 12 ? greetingMorning
            : hour < 17 ? greetingAfternoon
            : hour < 22 ? greetingEvening
            : greetingNight;
        return phrases[(int) (Math.random() * phrases.length)];
    }

    private void layout() {
        float width = RenderUtil.scaledWidth();
        height = RenderUtil.scaledHeight();
        unit = Math.min(height / designHeight, width / designWidth);

        heroW = contentWidth * unit;
        heroX = (width - heroW) / 2.0F;

        headerCenterY = 42.0F * unit;
        greetHeadY = 114.0F * unit;
        greetNameY = 152.0F * unit;
        subtitleY = 202.0F * unit;
        cardsY = 236.0F * unit;
        cardW = (heroW - cardGap * unit) / 2.0F;
        chipsY = cardsY + cardHeight * unit + 16.0F * unit;
        chipW = (heroW - chipGap * unit * 3.0F) / 4.0F;
        footerY = height - 26.0F * unit;

        float padding = 22.0F * unit;
        altPanelW = Math.min(520.0F * unit, width - 80.0F * unit);
        altPanelH = Math.min(338.0F * unit, height - 80.0F * unit);
        altPanelX = (width - altPanelW) / 2.0F;
        altPanelY = (height - altPanelH) / 2.0F;
        altFieldY = altPanelY + 66.0F * unit;
        altFieldH = 42.0F * unit;
        altListY = altFieldY + altFieldH + 12.0F * unit;
        altButtonsY = altPanelY + altPanelH - 54.0F * unit;
        altListH = altButtonsY - altListY - 12.0F * unit;
        altRowH = 44.0F * unit;
        altCloseX = altPanelX + altPanelW - padding - 22.0F * unit;
        altCloseY = altPanelY + padding + 2.0F * unit;

        wildUnit = Math.min(width / wildDesignWidth, height / wildDesignHeight);
        wildButtonW = 300.0F * wildUnit;
        wildButtonH = 48.0F * wildUnit;
        wildButtonRadius = wildButtonH / 2.0F;
        wildButtonGap = 7.0F * wildUnit;
        wildTitleY = height * 0.385F;
        wildButtonsY = height * 0.435F;
        wildIconSize = 30.0F * unit;
        wildIconY = 20.0F * unit;
        float iconStep = wildIconSize + 8.0F * unit;
        float lastX = width - pageMargin * unit - wildIconSize;

        for (int index = 0; index < wildIconX.length; index++) {
            wildIconX[index] = lastX - (wildIconX.length - 1 - index) * iconStep;
        }

        settingsPanelW = Math.min(settingsPanelWidth * unit, width - 80.0F * unit);
        settingsPanelH = Math.min(settingsPanelHeight * unit, height - 80.0F * unit);
        settingsPanelX = (width - settingsPanelW) / 2.0F;
        settingsPanelY = (height - settingsPanelH) / 2.0F;
        settingsPanelDrawY = settingsPanelY;
        settingsStyleOffsetY = 96.0F * unit;
        settingsStyleW = (settingsPanelW - padding * 2.0F - settingsGap * unit) / 2.0F;
        settingsSwatchOffsetY = 180.0F * unit;
        settingsSwatchW = (settingsPanelW - padding * 2.0F - 3.0F * settingsGap * unit) / 4.0F;
        settingsSwatchH = settingsSwatchW * settingsSwatchHeightRatio;
    }

    private void draw(Matrix4f matrix, int mouseX, int mouseY) {
        float eased = ease(appear);
        float width = RenderUtil.scaledWidth();
        float sceneScale = 1.0F + (1.0F - eased) * 0.018F;
        float centerX = width / 2.0F;
        float centerY = height / 2.0F;
        cursorX = Motion.damp(cursorX, cursorTargetX, 6.0F, frameDelta);
        cursorY = Motion.damp(cursorY, cursorTargetY, 6.0F, frameDelta);

        Matrix4f scene = new Matrix4f(matrix);
        scene.translate(centerX, centerY, 0.0F);
        scene.scale(sceneScale);
        scene.translate(-centerX, -centerY, 0.0F);

        if (wild) {
            MenuBackdrop.drawWild(scene, eased, cursorX, cursorY);
        } else {
            MenuBackdrop.draw(scene, eased);
        }

        if (menuSettingsFade > 0.004F || altsFade > 0.004F) {
            Batching.drain();
            KawasePipeline.capture(MinecraftClient.getInstance());
            float dim = Math.max(ease(menuSettingsFade), ease(altsFade));
            RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, width, height, 0.0F,
                color(0xFF05060A, dim * 0.62F));
        }

        if (wild) {
            drawWildHeader(scene, mouseX, mouseY, eased);
            drawWildButtons(scene, mouseX, mouseY, eased);
        } else {
            drawHeader(scene, mouseX, mouseY, eased);
            drawHero(scene, mouseX, mouseY, eased);
        }

        drawFooter(scene, eased, mouseX, mouseY);

        if (menuSettingsFade > 0.004F) {
            drawMenuSettings(scene, mouseX, mouseY);
        } else if (altsFade > 0.004F) {
            drawAlts(scene, mouseX, mouseY);
        }
    }

    private void drawWildHeader(Matrix4f matrix, int mouseX, int mouseY, float alpha) {
        float centerX = RenderUtil.scaledWidth() / 2.0F;
        float logoSize = 34.0F * wildUnit;
        Ui.glyph(matrix, logoFont, "A", centerX, wildTitleY - 42.0F * wildUnit,
            logoSize, color(Theme.textColor(), alpha * 0.92F));

        float titleSize = 40.0F * wildUnit;
        String title = ClientInfo.clientName;
        text(matrix, titleFont, title, centerX - Ui.width(titleFont, title, titleSize) / 2.0F,
            wildTitleY, titleSize, color(Theme.textColor(), alpha));

        for (int index = 0; index < wildHeaderIcons.length; index++) {
            drawWildIcon(matrix, wildIconX[index], mouseX, mouseY,
                wildHeaderIcons[index], index, alpha);
        }
    }

    private void drawWildIcon(Matrix4f matrix, float x, int mouseX, int mouseY,
        int icon, int index, float alpha) {
        boolean hovered = !altsOpen && !menuSettingsOpen
            && inside(mouseX, mouseY, x, wildIconY, wildIconSize, wildIconSize);
        wildIconHover[index] = Motion.damp(wildIconHover[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
        float hover = wildIconHover[index];
        boolean danger = index == wildHeaderIcons.length - 1;

        float radius = wildIconSize / 2.0F;

        RenderUtil.drawRoundedRect(matrix, x, wildIconY, wildIconSize, wildIconSize,
            radius, color(Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover),
            alpha * 0.94F));
        ShapePipeline.outline(matrix, x, wildIconY, wildIconSize, wildIconSize,
            radius, 1.0F * wildUnit,
            color(Theme.cardBorder(), Math.round((48.0F + 32.0F * hover) * alpha)));
        Ui.glyph(matrix, glyphFont, glyph(icon), x + wildIconSize / 2.0F,
            wildIconY + wildIconSize / 2.0F, 13.0F * unit,
            color(danger && hover > 0.4F ? Theme.danger() : Theme.textColor(), alpha));
    }

    private void drawWildButtons(Matrix4f matrix, int mouseX, int mouseY, float alpha) {
        float x = (RenderUtil.scaledWidth() - wildButtonW) / 2.0F;

        for (int index = 0; index < wildLabels.length; index++) {
            float y = wildButtonsY + index * (wildButtonH + wildButtonGap);
            boolean hovered = !altsOpen && !menuSettingsOpen
                && inside(mouseX, mouseY, x, y, wildButtonW, wildButtonH);
            wildHover[index] = Motion.damp(wildHover[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
            float hover = wildHover[index];
            boolean danger = index == wildLabels.length - 1;
            int fill = Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover);

            RenderUtil.drawRoundedRect(matrix, x, y, wildButtonW, wildButtonH,
                wildButtonRadius, color(fill, alpha * 0.95F));
            ShapePipeline.outline(matrix, x, y, wildButtonW, wildButtonH,
                wildButtonRadius, 1.0F * wildUnit,
                color(Theme.cardBorder(), Math.round((50.0F + 35.0F * hover) * alpha)));

            float iconSize = 14.0F * wildUnit;
            float iconX = x + 20.0F * wildUnit + iconSize / 2.0F;
            Ui.glyph(matrix, glyphFont, glyph(wildIcons[index]), iconX,
                y + wildButtonH / 2.0F, iconSize,
                color(danger ? Theme.danger() : Theme.textColor(), alpha * (0.72F + 0.28F * hover)));

            float labelSize = 12.0F * wildUnit;
            float labelX = iconX + iconSize / 2.0F + 14.0F * wildUnit;
            float labelMax = wildButtonW - (labelX - x) - 52.0F * wildUnit;
            String label = Ui.ellipsize(font, wildLabels[index], labelSize, labelMax);
            text(matrix, font, label, labelX, y + wildButtonH / 2.0F, labelSize,
                color(danger && hover > 0.4F ? Theme.danger() : Theme.textColor(), alpha));

            float trailingSize = 24.0F * wildUnit;
            float trailingX = x + wildButtonW - 16.0F * wildUnit - trailingSize;
            float trailingY = y + (wildButtonH - trailingSize) / 2.0F;
            float trailingRadius = trailingSize / 2.0F;
            RenderUtil.drawRoundedRect(matrix, trailingX, trailingY, trailingSize, trailingSize,
                trailingRadius, color(Theme.panelBackground(), alpha * 0.82F));
            ShapePipeline.outline(matrix, trailingX, trailingY, trailingSize, trailingSize,
                trailingRadius, 1.0F * wildUnit,
                color(Theme.cardBorder(), Math.round((45.0F + 30.0F * hover) * alpha)));
            Ui.glyph(matrix, glyphFont, glyph(wildTrailingIcons[index]),
                trailingX + trailingSize / 2.0F, y + wildButtonH / 2.0F,
                11.0F * wildUnit, color(danger ? Theme.danger() : Theme.textColor(),
                alpha * (0.75F + 0.25F * hover)));
        }
    }

    private void drawHeader(Matrix4f matrix, int mouseX, int mouseY, float alpha) {
        float logoSize = 20.0F * unit;
        float logoX = heroX + logoSize / 2.0F;
        Ui.glyph(matrix, logoFont, "A", logoX, headerCenterY, logoSize,
            color(Theme.accent(), alpha));

        float brandSize = 13.0F * unit;
        float brandX = heroX + logoSize + 9.0F * unit;
        text(matrix, titleFont, ClientInfo.clientName, brandX, headerCenterY, brandSize,
            color(Theme.textColor(), alpha));

        float chipW = 152.0F * unit;
        float chipH = 34.0F * unit;
        float chipX = RenderUtil.scaledWidth() - pageMargin * unit - chipW;
        float chipY = headerCenterY - chipH / 2.0F;
        boolean hovered = !altsOpen && !menuSettingsOpen && inside(mouseX, mouseY, chipX, chipY, chipW, chipH);

        accountHover = Motion.damp(accountHover, (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);

        MenuBackdrop.frosted(matrix, chipX, chipY, chipW, chipH, 10.0F * unit, alpha * 0.9F);
        int fill = Ui.mix(Theme.cardBackground(), Theme.cardHover(), accountHover);
        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipW, chipH, 10.0F * unit,
            color(fill, alpha * (0.62F + 0.12F * accountHover)));
        Ui.border(matrix, chipX, chipY, chipW, chipH, 10.0F * unit, alpha * 0.55F);

        String nick = Alts.displayName();
        float head = 22.0F * unit;
        float headX = chipX + 7.0F * unit;
        float headY = chipY + (chipH - head) / 2.0F;
        GpuTextureView headView = PlayerHeads.head(nick);

        if (headView != null) {
            ImagePipeline.drawTexture(headView, matrix, headX, headY, head, head, head / 2.0F,
                alpha);
        } else {
            RenderUtil.drawRoundedRect(matrix, headX, headY, head, head, head / 2.0F,
                color(Theme.accent(), alpha * 0.22F));
            Ui.glyph(matrix, glyphFont, glyph(iconUsers), headX + head / 2.0F,
                headY + head / 2.0F, 11.0F * unit, color(Theme.accent(), alpha * 0.9F));
        }

        float nickSize = fitSize(titleFont, nick, 9.5F * unit, chipW - 46.0F * unit);
        text(matrix, titleFont, nick, headX + head + 8.0F * unit, chipY + chipH / 2.0F,
            nickSize, color(Theme.textColor(), alpha));
        text(matrix, glyphFont, glyph(iconChevronDown), chipX + chipW - 16.0F * unit,
            chipY + chipH / 2.0F, 9.0F * unit, color(Theme.mutedColor(), alpha * 0.8F));
    }

    private void drawHero(Matrix4f matrix, int mouseX, int mouseY, float alpha) {
        text(matrix, font, greeting, heroX, greetHeadY, 25.0F * unit,
            color(Theme.textColor(), alpha * 0.82F));

        String nick = Alts.displayName();
        float nameSize = fitSize(titleFont, nick, 40.0F * unit, heroW);
        float nameW = Ui.width(titleFont, nick, nameSize);
        text(matrix, titleFont, nick, heroX, greetNameY, nameSize, color(Theme.accent(), alpha));
        RenderUtil.drawRoundedRect(matrix, heroX + nameW + 3.0F * unit,
            greetNameY + nameSize * 0.18F, 6.0F * unit, 6.0F * unit, 3.0F * unit,
            color(Theme.accent(), alpha));

        text(matrix, font, "Выбери режим и начнём.", heroX,
            subtitleY, 9.5F * unit, color(Theme.hudTextDim(), alpha * 0.92F));

        drawModeCard(matrix, heroX, cardsY, cardW, 0, "Одиночная игра",
            "Создать или продолжить мир", singlePhoto(), mouseX, mouseY, alpha);
        drawModeCard(matrix, heroX + cardW + cardGap * unit, cardsY, cardW, 1,
            "Сетевая игра", "Сервера, друзья, пвп", multiPhoto(), mouseX, mouseY, alpha);

        float gap = chipGap * unit;

        for (int index = 0; index < chipLabels.length; index++) {
            float x = heroX + index * (chipW + gap);
            boolean hovered = !altsOpen && !menuSettingsOpen && inside(mouseX, mouseY, x, chipsY, chipW,
                chipHeight * unit);
            chipHover[index] = Motion.damp(chipHover[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
            float hover = chipHover[index];
            boolean danger = index == chipLabels.length - 1;
            int base = Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover);
            int fill = danger
                ? Ui.mix(base, Theme.danger(), hover * 0.22F)
                : base;

            MenuBackdrop.frosted(matrix, x, chipsY, chipW, chipHeight * unit, 9.0F * unit,
                alpha * (0.82F + 0.14F * hover));
            RenderUtil.drawRoundedRect(matrix, x, chipsY, chipW, chipHeight * unit,
                9.0F * unit, color(fill, alpha * (0.64F + 0.16F * hover)));
            Ui.border(matrix, x, chipsY, chipW, chipHeight * unit, 9.0F * unit,
                alpha * (0.4F + 0.3F * hover));

            float iconSize = 12.0F * unit;
            float iconX = x + 14.0F * unit + iconSize / 2.0F;
            float centerY = chipsY + chipHeight * unit / 2.0F;
            Ui.glyph(matrix, glyphFont, glyph(chipIcons[index]), iconX, centerY, iconSize,
                color(danger ? Theme.danger() : Theme.textColor(), alpha * 0.9F));
            text(matrix, font, chipLabels[index], iconX + iconSize / 2.0F + 8.0F * unit,
                centerY, 8.5F * unit,
                color(danger ? Theme.danger() : Theme.textColor(), alpha));
        }
    }

    private void drawModeCard(Matrix4f matrix, float x, float y, float width, int index,
        String title, String subtitle, ResourceTexture photo, int mouseX, int mouseY,
        float alpha) {
        float h = cardHeight * unit;
        boolean hovered = !altsOpen && !menuSettingsOpen && inside(mouseX, mouseY, x, y, width, h);
        float target = hovered ? 1.0F : 0.0F;

        if (index == 0) {
            singleHover = Motion.damp(singleHover, target, 11.0F, frameDelta);
            target = singleHover;
        } else {
            multiHover = Motion.damp(multiHover, target, 11.0F, frameDelta);
            target = multiHover;
        }

        float hover = target;
        float lift = hover * 2.0F * unit;
        float radius = 16.0F * unit;

        if (!photo.drawRegion(matrix, x, y - lift, width, h, 0.0F, 0.0F, 1.0F, 1.0F,
            radius, alpha)) {
            RenderUtil.drawRoundedRect(matrix, x, y - lift, width, h, radius,
                color(Theme.cardBackground(), alpha));
        }

        RenderUtil.drawRoundedGradient(matrix, x, y - lift + h * 0.3F, width, h * 0.7F,
            radius, 0x0005060A, color(0xE605060A, alpha));
        Ui.ring(matrix, x, y - lift, width, h, radius, Theme.cardBorder(),
            Math.round((44.0F + 34.0F * hover) * alpha));

        float iconBox = 30.0F * unit;
        float iconX = x + 14.0F * unit;
        float iconY = y - lift + h - 14.0F * unit - iconBox;
        RenderUtil.drawRoundedRect(matrix, iconX, iconY, iconBox, iconBox, 9.0F * unit,
            color(0xFF0C0D12, alpha * 0.55F));
        Ui.glyph(matrix, glyphFont, glyph(index == 0 ? iconSolo : iconMulti),
            iconX + iconBox / 2.0F, iconY + iconBox / 2.0F, 14.0F * unit,
            color(Theme.accent(), alpha));

        text(matrix, titleFont, title, iconX + iconBox + 9.0F * unit,
            iconY + iconBox / 2.0F - 6.0F * unit, 11.5F * unit,
            color(Theme.textColor(), alpha));
        text(matrix, font, subtitle, iconX + iconBox + 9.0F * unit,
            iconY + iconBox / 2.0F + 8.0F * unit, 7.5F * unit,
            color(Theme.hudTextDim(), alpha * 0.92F));

        float arrowBox = 22.0F * unit;
        float arrowX = x + width - 14.0F * unit - arrowBox;
        float arrowY = y - lift + 14.0F * unit;
        RenderUtil.drawRoundedRect(matrix, arrowX, arrowY, arrowBox, arrowBox, 7.0F * unit,
            color(0xFF0C0D12, alpha * (0.34F + 0.3F * hover)));
        Ui.glyph(matrix, glyphFont, glyph(iconArrow), arrowX + arrowBox / 2.0F,
            arrowY + arrowBox / 2.0F, 9.0F * unit,
            color(hover > 0.4F ? Theme.accent() : Theme.hudText(), alpha * (0.65F + 0.3F * hover)));
    }

    private ResourceTexture singlePhoto() {
        return photo("single");
    }

    private ResourceTexture multiPhoto() {
        return photo("multi");
    }

    private ResourceTexture photo(String name) {
        int index = name.equals("single") ? 4 : 5;

        if (photos[index] == null) {
            photos[index] = new ResourceTexture(Identifier.of("vexance",
                "textures/gui/menu/" + name + ".png"));
        }

        return photos[index];
    }

    private final ResourceTexture[] photos = new ResourceTexture[6];


    private void drawFooter(Matrix4f matrix, float alpha, int mouseX, int mouseY) {
        float[] telegram = telegramBox();
        float[] developer = developerBox();
        telegramHover = Motion.damp(telegramHover, (inside(mouseX, mouseY, telegram[0], telegram[1], telegram[2], telegram[3]) ? 1.0F : 0.0F), 13.0F, frameDelta);
        developerHover = Motion.damp(developerHover, (inside(mouseX, mouseY, developer[0], developer[1], developer[2], developer[3]) ? 1.0F : 0.0F), 13.0F, frameDelta);

        drawFooterButton(matrix, telegram, telegramHover, alpha);
        Ui.glyph(matrix, glyphFont, glyph(iconTelegram), telegram[0] + telegram[2] / 2.0F,
            telegram[1] + telegram[3] / 2.0F, 13.0F * unit,
            color(Theme.textColor(), alpha * (0.8F + 0.2F * telegramHover)));

        drawFooterButton(matrix, developer, developerHover, alpha);
        Ui.centered(matrix, font, "Разработчик", developer[0] + developer[2] / 2.0F,
            developer[1] + developer[3] / 2.0F, 8.0F * unit, developer[2] - 14.0F * unit,
            color(Theme.textColor(), alpha * (0.8F + 0.2F * developerHover)));

        drawDeveloperCard(matrix, alpha);

        String right = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            + "  ·  Minecraft " + ClientInfo.minecraftTarget;
        float rightW = Ui.width(font, right, 7.5F * unit);
        text(matrix, font, right, RenderUtil.scaledWidth() - pageMargin * unit - rightW,
            footerY, 7.5F * unit, color(Theme.mutedColor(), alpha * 0.7F));
    }

    private void drawFooterButton(Matrix4f matrix, float[] box, float hover, float alpha) {
        float radius = box[3] / 2.0F;
        RenderUtil.drawRoundedRect(matrix, box[0], box[1], box[2], box[3], radius,
            color(Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover),
            alpha * (0.7F + 0.2F * hover)));
        ShapePipeline.outline(matrix, box[0], box[1], box[2], box[3], radius, 1.0F * unit,
            color(Theme.cardBorder(), Math.round((42.0F + 42.0F * hover) * alpha)));
    }

    private void drawDeveloperCard(Matrix4f matrix, float alpha) {
        float open = ease(developerFade);

        if (open <= 0.004F) {
            return;
        }

        float width = 218.0F * unit;
        float height = 74.0F * unit;
        float x = telegramBox()[0];
        float y = footerY - height - 12.0F * unit - (1.0F - open) * 10.0F * unit;
        float radius = 12.0F * unit;

        MenuBackdrop.frosted(matrix, x, y, width, height, radius, open * 0.9F);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            color(Theme.panelBackground(), open * 0.86F));
        ShapePipeline.outline(matrix, x, y, width, height, radius, 1.0F * unit,
            color(Theme.panelBorder(), Math.round(70.0F * open)));

        float avatarSize = 50.0F * unit;
        float avatarX = x + 12.0F * unit;
        float avatarY = y + (height - avatarSize) / 2.0F;
        ImagePipeline.draw(matrix, avatarX, avatarY, avatarSize, avatarSize,
            avatarSize / 2.0F, open);

        float textX = avatarX + avatarSize + 12.0F * unit;
        text(matrix, font, "made with love by silence", textX, y + 28.0F * unit,
            8.5F * unit, color(Theme.textColor(), open));
        text(matrix, font, "t.me/hatedfame", textX, y + 47.0F * unit,
            8.5F * unit, color(Theme.accent(), open));
    }

    private float[] telegramBox() {
        float size = 26.0F * unit;
        float x = wild ? pageMargin * unit : heroX;
        return new float[]{x, footerY - size / 2.0F, size, size};
    }

    private float[] developerBox() {
        float[] telegram = telegramBox();
        float height = 26.0F * unit;
        float width = Ui.width(font, "Разработчик", 8.0F * unit) + 20.0F * unit;
        return new float[]{telegram[0] + telegram[2] + 8.0F * unit,
            footerY - height / 2.0F, width, height};
    }

    private void drawAlts(Matrix4f matrix, int mouseX, int mouseY) {
        float open = ease(altsFade);
        float shift = (1.0F - open) * 12.0F * unit;
        float panelY = altPanelY + shift;
        float radius = 18.0F * unit;

        RenderUtil.drawBlur(matrix, altPanelX, panelY, altPanelW, altPanelH,
            radius, HudConfig.blurStrength, open, 1.0F, 0.94F);
        RenderUtil.drawRoundedRect(matrix, altPanelX, panelY, altPanelW, altPanelH, radius,
            color(Theme.panelBackground(), open * 0.24F));
        ShapePipeline.outline(matrix, altPanelX, panelY, altPanelW, altPanelH, radius,
            1.0F * unit, color(Theme.panelBorder(), Math.round(48.0F * open)));

        float padding = 22.0F * unit;
        text(matrix, titleFont, "Аккаунты", altPanelX + padding, panelY + 24.0F * unit,
            14.0F * unit, color(Theme.textColor(), open));
        text(matrix, font, "Управление никами", altPanelX + padding, panelY + 43.0F * unit,
            7.5F * unit, color(Theme.mutedColor(), open * 0.85F));

        float closeX = altCloseX;
        float closeY = panelY + (altCloseY - altPanelY);
        boolean closeHovered = inside(mouseX, mouseY, closeX, closeY, 22.0F * unit,
            22.0F * unit);
        RenderUtil.drawRoundedRect(matrix, closeX, closeY, 22.0F * unit, 22.0F * unit,
            7.0F * unit, color(closeHovered ? Theme.cardHover() : Theme.cardBackground(),
            open * 0.8F));
        Ui.glyph(matrix, glyphFont, glyph(iconCross), closeX + 11.0F * unit,
            closeY + 11.0F * unit, 9.0F * unit,
            color(closeHovered ? Theme.textColor() : Theme.hudTextDim(), open));

        float fieldY = panelY + (altFieldY - altPanelY);
        float fieldX = altPanelX + padding;
        float fieldW = altPanelW - padding * 2.0F;
        RenderUtil.drawRoundedRect(matrix, fieldX, fieldY, fieldW, altFieldH, 10.0F * unit,
            color(Theme.searchBackground(), open * 0.9F));
        Ui.ring(matrix, fieldX, fieldY, fieldW, altFieldH, 10.0F * unit,
            altFieldFocused ? Theme.accent() : Theme.searchBorder(),
            Math.round((altFieldFocused ? 190.0F : 65.0F) * open));

        boolean empty = altInput.isEmpty();
        float inputSize = 10.0F * unit;
        float inputY = fieldY + altFieldH / 2.0F;
        text(matrix, font, empty ? "Введите ник" : altInput, fieldX + 13.0F * unit, inputY,
            inputSize, color(empty ? Theme.searchPlaceholder() : Theme.searchText(), open));

        if (altFieldFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
            float caretX = fieldX + 13.0F * unit + Ui.width(font, altInput, inputSize)
                + 1.0F * unit;
            RenderUtil.drawRoundedRect(matrix, caretX, inputY - 7.0F * unit, 1.5F * unit,
                14.0F * unit, unit, color(Theme.accent(), open));
        }

        drawAltList(matrix, mouseX, mouseY, panelY, open);
        drawAltButtons(matrix, mouseX, mouseY, panelY, open);
    }

    private void drawMenuSettings(Matrix4f matrix, int mouseX, int mouseY) {
        float open = ease(menuSettingsFade);
        float panelY = settingsPanelY + (1.0F - open) * 12.0F * unit;
        settingsPanelDrawY = panelY;
        float radius = 20.0F * unit;
        float padding = settingsPadding * unit;
        float contentX = settingsPanelX + padding;
        float contentW = settingsPanelW - padding * 2.0F;

        RenderUtil.drawBlur(matrix, settingsPanelX, panelY, settingsPanelW, settingsPanelH,
            radius, HudConfig.blurStrength, open, 1.0F, 0.94F);
        RenderUtil.drawRoundedRect(matrix, settingsPanelX, panelY, settingsPanelW, settingsPanelH,
            radius, color(Theme.panelBackground(), open * 0.24F));
        ShapePipeline.outline(matrix, settingsPanelX, panelY, settingsPanelW, settingsPanelH,
            radius, 1.0F * unit, color(Theme.panelBorder(), Math.round(48.0F * open)));

        text(matrix, titleFont, "Настройки меню", contentX, panelY + 25.0F * unit,
            16.0F * unit, color(Theme.textColor(), open));
        text(matrix, font, "Оформление и быстрые действия", contentX, panelY + 47.0F * unit,
            8.0F * unit, color(Theme.mutedColor(), open * 0.9F));

        float[] close = menuSettingsCloseBox(panelY);
        boolean closeHovered = inside(mouseX, mouseY, close[0], close[1], close[2], close[3]);
        RenderUtil.drawRoundedRect(matrix, close[0], close[1], close[2], close[3],
            close[3] / 2.0F, color(closeHovered ? Theme.cardHover() : Theme.cardBackground(),
            open * 0.85F));
        Ui.glyph(matrix, glyphFont, glyph(iconCross), close[0] + close[2] / 2.0F,
            close[1] + close[3] / 2.0F, 9.0F * unit,
            color(closeHovered ? Theme.textColor() : Theme.mutedColor(), open));

        drawSettingsDivider(matrix, contentX, panelY + 68.0F * unit, contentW, open);
        drawSettingsCaption(matrix, "СТИЛЬ", contentX, panelY + 84.0F * unit, open);

        for (int index = 0; index < HudConfig.menuStyleNames.length; index++) {
            float[] box = menuSettingsStyleBox(panelY, index);
            boolean hovered = inside(mouseX, mouseY, box[0], box[1], box[2], box[3]);
            settingsStyleHover[index] = Motion.damp(settingsStyleHover[index],
                hovered ? 1.0F : 0.0F, 15.0F, frameDelta);
            float hover = Motion.smoothstep(settingsStyleHover[index]);
            boolean selectedStyle = HudConfig.menuStyle == index;
            int fill = Ui.mix(Theme.cardBackground(), Theme.cardHover(),
                selectedStyle ? 0.55F : hover * 0.8F);
            float styleRadius = 11.0F * unit;

            RenderUtil.drawRoundedRect(matrix, box[0], box[1], box[2], box[3],
                styleRadius, color(fill, open * 0.94F));
            ShapePipeline.outline(matrix, box[0], box[1], box[2], box[3],
                styleRadius, 1.0F * unit,
                color(selectedStyle ? Theme.accent() : Theme.cardBorder(),
                Math.round((selectedStyle ? 130.0F : 42.0F + 40.0F * hover) * open)));

            Ui.centered(matrix, font, HudConfig.menuStyleNames[index],
                box[0] + box[2] / 2.0F, box[1] + box[3] / 2.0F, 10.0F * unit,
                box[2] - 16.0F * unit,
                color(selectedStyle ? Theme.textColor() : Theme.mutedColor(), open));
        }

        drawSettingsDivider(matrix, contentX, panelY + 154.0F * unit, contentW, open);

        if (!wild) {
            drawSettingsCaption(matrix, "ФОН", contentX, panelY + 168.0F * unit, open);

            int selected = Math.max(0, Math.min(MenuBackdrop.wallpaperCount() - 1,
                HudConfig.menuWallpaper));

            for (int index = 0; index < MenuBackdrop.wallpaperCount(); index++) {
                float[] box = menuSettingsSwatchBox(panelY, index);
                boolean hovered = inside(mouseX, mouseY, box[0], box[1], box[2], box[3]);
                settingsSwatchHover[index] = Motion.damp(settingsSwatchHover[index],
                    hovered ? 1.0F : 0.0F, 15.0F, frameDelta);
                float hover = Motion.smoothstep(settingsSwatchHover[index]);
                float round = Math.min(12.0F * unit, Math.min(box[2], box[3]) / 2.0F);

                if (!MenuBackdrop.wallpaper(index).drawRegion(matrix, box[0], box[1],
                    box[2], box[3], 0.0F, 0.0F, 1.0F, 1.0F, round, open)) {
                    RenderUtil.drawRoundedRect(matrix, box[0], box[1], box[2], box[3],
                        round, color(Theme.cardBackground(), open));
                }

                ShapePipeline.outline(matrix, box[0], box[1], box[2], box[3], round,
                    1.0F * unit,
                    color(index == selected ? Theme.accent() : Theme.cardBorder(),
                    Math.round((index == selected ? 150.0F : 42.0F + 40.0F * hover) * open)));

                if (index == selected) {
                    float check = Math.min(18.0F * unit, box[3] * 0.4F);
                    RenderUtil.drawRoundedRect(matrix, box[0] + box[2] - check - 6.0F * unit,
                        box[1] + 6.0F * unit, check, check, check / 2.0F,
                        color(Theme.accent(), open * 0.95F));
                    Ui.glyph(matrix, glyphFont, glyph(iconCheck),
                        box[0] + box[2] - check / 2.0F - 6.0F * unit,
                        box[1] + 6.0F * unit + check / 2.0F, 9.0F * unit,
                        color(0xFF0C0D12, open));
                }
            }

            text(matrix, font, "Выберите фон — он применится сразу", contentX,
                panelY + settingsSwatchOffsetY + settingsSwatchH + 18.0F * unit, 8.0F * unit,
                color(Theme.mutedColor(), open * 0.9F));
        } else {
            text(matrix, font, "Фон доступен в запасном стиле меню", contentX,
                panelY + 170.0F * unit, 8.5F * unit, color(Theme.mutedColor(), open * 0.9F));
        }

        float[] soundBox = menuSettingsSoundBox(panelY);
        settingsSoundHover = Motion.damp(settingsSoundHover,
            inside(mouseX, mouseY, soundBox[0], soundBox[1], soundBox[2], soundBox[3])
                ? 1.0F : 0.0F, 15.0F, frameDelta);
        float soundHover = Motion.smoothstep(settingsSoundHover);

        RenderUtil.drawRoundedRect(matrix, soundBox[0], soundBox[1], soundBox[2], soundBox[3],
            11.0F * unit, color(Ui.mix(Theme.cardBackground(), Theme.cardHover(), soundHover),
            open * 0.9F));
        ShapePipeline.outline(matrix, soundBox[0], soundBox[1], soundBox[2], soundBox[3],
            11.0F * unit, 1.0F * unit,
            color(Theme.cardBorder(), Math.round((42.0F + 40.0F * soundHover) * open)));
        text(matrix, font, "Звуки интерфейса", soundBox[0] + 14.0F * unit,
            soundBox[1] + soundBox[3] / 2.0F, 9.5F * unit,
            color(Theme.textColor(), open));
        ToggleElement.drawSwitch(matrix, HudConfig.interfaceSounds ? 1.0F : 0.0F,
            soundBox[0] + soundBox[2] - 50.0F * unit,
            soundBox[1] + (soundBox[3] - 14.0F * unit) / 2.0F,
            36.0F * unit, 14.0F * unit, 10.0F * unit, open);

        String[] actionLabels = {"Настройки игры", "Язык", "Готово"};
        for (int index = 0; index < actionLabels.length; index++) {
            float[] box = menuSettingsActionBox(panelY, index);
            drawMenuSettingsButton(matrix, actionLabels[index], box[0], box[1], box[2], box[3],
                mouseX, mouseY, open, index == actionLabels.length - 1);
        }
    }

    private void drawSettingsCaption(Matrix4f matrix, String caption, float x, float y,
        float alpha) {
        text(matrix, font, caption, x, y, 8.0F * unit, color(Theme.mutedColor(), alpha * 0.95F));
    }

    private void drawSettingsDivider(Matrix4f matrix, float x, float y, float width,
        float alpha) {
        RenderUtil.drawRoundedRect(matrix, x, y, width, 1.0F * unit, 0.5F * unit,
            color(Theme.panelBorder(), Math.round(70.0F * alpha)));
    }

    private void drawMenuSettingsButton(Matrix4f matrix, String label, float x, float y,
        float width, float height, int mouseX, int mouseY, float open, boolean primary) {
        boolean hovered = inside(mouseX, mouseY, x, y, width, height);
        int fill = Ui.mix(Theme.cardBackground(), Theme.cardHover(),
            primary ? 0.55F : hovered ? 1.0F : 0.0F);
        float radius = height / 2.0F;

        RenderUtil.drawRoundedRect(matrix, x, y, width, height, radius,
            color(fill, open * 0.9F));
        ShapePipeline.outline(matrix, x, y, width, height, radius, 1.0F * unit,
            color(primary ? Theme.cardBorderHover() : Theme.cardBorder(),
            Math.round((primary ? 70.0F : hovered ? 70.0F : 42.0F) * open)));

        Ui.centered(matrix, font, label, x + width / 2.0F, y + height / 2.0F, 9.5F * unit,
            width - 14.0F * unit, color(Theme.textColor(), open));
    }

    private float[] menuSettingsCloseBox(float panelY) {
        float size = 22.0F * unit;
        return new float[]{settingsPanelX + settingsPanelW - settingsPadding * unit - size,
            panelY + settingsPadding * unit + 2.0F * unit, size, size};
    }

    private float[] menuSettingsStyleBox(float panelY, int index) {
        return new float[]{settingsPanelX + settingsPadding * unit
            + index * (settingsStyleW + settingsGap * unit),
            panelY + settingsStyleOffsetY, settingsStyleW, settingsStyleHeight * unit};
    }

    private float[] menuSettingsSwatchBox(float panelY, int index) {
        return new float[]{settingsPanelX + settingsPadding * unit
            + index * (settingsSwatchW + settingsGap * unit),
            panelY + settingsSwatchOffsetY, settingsSwatchW, settingsSwatchH};
    }

    private float[] menuSettingsSoundBox(float panelY) {
        return new float[]{settingsPanelX + settingsPadding * unit,
            panelY + settingsSoundOffsetY * unit,
            settingsPanelW - settingsPadding * unit * 2.0F, settingsSoundHeight * unit};
    }

    private float[] menuSettingsActionBox(float panelY, int index) {
        float padding = settingsPadding * unit;
        float gap = settingsGap * unit;
        float totalWidth = settingsPanelW - padding * 2.0F;
        float buttonWidth = (totalWidth - gap * 2.0F) / 3.0F;
        return new float[]{settingsPanelX + padding + index * (buttonWidth + gap),
            panelY + settingsPanelH - settingsActionHeight * unit - 16.0F * unit,
            buttonWidth, settingsActionHeight * unit};
    }

    private void drawAltList(Matrix4f matrix, int mouseX, int mouseY, float panelY, float open) {
        float padding = 22.0F * unit;
        float listX = altPanelX + padding;
        float listY = panelY + (altListY - altPanelY);
        float listW = altPanelW - padding * 2.0F;
        List<String> names = Alts.list();
        String current = Alts.current();
        int visible = Math.max(1, (int) (altListH / altRowH));
        int maxScroll = Math.max(0, names.size() - visible);
        altScroll = Math.max(0, Math.min(maxScroll, altScroll));

        RenderUtil.pushScissor(listX, listY, listW, altListH);

        for (int index = 0; index < visible && index + altScroll < names.size(); index++) {
            int realIndex = index + altScroll;
            String nick = names.get(realIndex);
            float rowY = listY + index * altRowH;
            float rowH = altRowH - 4.0F * unit;
            boolean hovered = inside(mouseX, mouseY, listX, rowY, listW, rowH);
            altRowHover[index] = Motion.damp(altRowHover[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
            float hover = altRowHover[index];
            boolean active = nick.equals(current);
            int fill = active ? Ui.withAlpha(Theme.accent(), Math.round(32.0F * open))
                : color(Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover),
                open * 0.74F);

            RenderUtil.drawRoundedRect(matrix, listX, rowY, listW, rowH, 9.0F * unit, fill);

            if (active) {
                Ui.ring(matrix, listX, rowY, listW, rowH, 9.0F * unit, Theme.accent(),
                    Math.round(85.0F * open));
            }

            float head = 26.0F * unit;
            float headX = listX + 7.0F * unit;
            float headY = rowY + (rowH - head) / 2.0F;
            GpuTextureView view = PlayerHeads.head(nick);

            if (view != null) {
                ImagePipeline.drawTexture(view, matrix, headX, headY, head, head, head / 2.0F,
                    open);
            } else {
                RenderUtil.drawRoundedRect(matrix, headX, headY, head, head, head / 2.0F,
                    color(Theme.accent(), open * 0.22F));
                Ui.glyph(matrix, glyphFont, glyph(iconUsers), headX + head / 2.0F,
                    headY + head / 2.0F, 13.0F * unit, color(Theme.accent(), open * 0.85F));
            }

            text(matrix, font, nick, headX + head + 10.0F * unit, rowY + rowH / 2.0F,
                9.5F * unit, color(active ? Theme.accent() : Theme.hudText(), open));

            float actionX = listX + listW - 26.0F * unit;
            boolean trashHovered = inside(mouseX, mouseY, actionX, rowY + (rowH - 22.0F * unit)
                / 2.0F, 22.0F * unit, 22.0F * unit);

            if (active) {
                Ui.glyph(matrix, glyphFont, glyph(iconCheck), actionX + 11.0F * unit,
                    rowY + rowH / 2.0F, 10.0F * unit, color(Theme.accent(), open));
            } else {
                Ui.glyph(matrix, glyphFont, glyph(iconTrash), actionX + 11.0F * unit,
                    rowY + rowH / 2.0F, 10.0F * unit,
                    color(trashHovered ? Theme.danger() : Theme.hudTextDim(),
                        open * (trashHovered ? 1.0F : 0.55F)));
            }
        }

        RenderUtil.popScissor();

        if (names.isEmpty()) {
            float centerX = listX + listW / 2.0F;
            float iconBox = 38.0F * unit;
            float blockH = iconBox + 16.0F * unit + 32.0F * unit;
            float iconY = listY + (altListH - blockH) / 2.0F;
            RenderUtil.drawRoundedRect(matrix, centerX - iconBox / 2.0F, iconY, iconBox, iconBox,
                12.0F * unit, color(Theme.cardBackground(), open * 0.9F));
            Ui.glyph(matrix, glyphFont, glyph(iconUsers), centerX, iconY + iconBox / 2.0F,
                17.0F * unit, color(Theme.accent(), open * 0.85F));
            text(matrix, titleFont, "Пока никого нет", centerX,
                iconY + iconBox + 16.0F * unit, 9.0F * unit,
                color(Theme.textColor(), open * 0.92F));
            text(matrix, font, "Введите ник и нажмите «Добавить»", centerX,
                iconY + iconBox + 32.0F * unit, 7.0F * unit,
                color(Theme.mutedColor(), open * 0.8F));
        }
    }

    private void drawAltButtons(Matrix4f matrix, int mouseX, int mouseY, float panelY, float open) {
        float padding = 22.0F * unit;
        float buttonsY = panelY + (altButtonsY - altPanelY);
        float totalW = altPanelW - padding * 2.0F;
        float gap = 8.0F * unit;
        float buttonW = (totalW - gap * 2.0F) / 3.0F;
        String[] labels = {"Добавить", "Случайный", "Очистить"};

        for (int index = 0; index < labels.length; index++) {
            float x = altPanelX + padding + index * (buttonW + gap);
            float y = buttonsY;
            float h = 38.0F * unit;
            boolean hovered = inside(mouseX, mouseY, x, y, buttonW, h);
            altButtonHover[index] = Motion.damp(altButtonHover[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
            float hover = altButtonHover[index];
            boolean primary = index == 0;
            boolean danger = index == 2;
            int fill = Ui.mix(Theme.cardBackground(), Theme.cardHover(),
                primary ? 0.55F : hover);

            RenderUtil.drawRoundedRect(matrix, x, y, buttonW, h, 9.0F * unit,
                color(fill, open * 0.92F));
            ShapePipeline.outline(matrix, x, y, buttonW, h, 9.0F * unit, 1.0F * unit,
                color(danger ? Theme.danger() : primary ? Theme.cardBorderHover()
                    : Theme.cardBorder(),
                Math.round((danger ? 80.0F : primary ? 70.0F : 42.0F + 32.0F * hover) * open)));

            Ui.centered(matrix, font, labels[index], x + buttonW / 2.0F, y + h / 2.0F,
                8.5F * unit, buttonW - 12.0F * unit,
                color(danger ? Theme.danger() : Theme.textColor(), open));
        }
    }

    private void text(Matrix4f matrix, MsdfFont textFont, String value, float x, float centerY,
        float size, int color) {
        Ui.text(matrix, textFont, value, x, Ui.textTop(textFont, centerY, size), size, color);
    }

    private float fitSize(MsdfFont textFont, String value, float size, float available) {
        float width = Ui.width(textFont, value, size);
        return width > available && width > 0.0F ? size * available / width : size;
    }

    private static String glyph(int codepoint) {
        return String.valueOf((char) codepoint);
    }

    private static int color(int argb, float alpha) {
        int base = argb >>> 24;
        int scaled = Math.round(base * Math.max(0.0F, Math.min(1.0F, alpha)));
        return (scaled << 24) | (argb & 0xFFFFFF);
    }

    private float track(float[] values, int index, boolean hovered) {
        values[index] = Motion.damp(values[index], (hovered ? 1.0F : 0.0F), 13.0F, frameDelta);
        return values[index];
    }

    private void openAlts() {
        menuSettingsOpen = false;
        altsOpen = true;
        altFieldFocused = false;
        developerOpen = false;
    }

    private void openMenuSettings() {
        altsOpen = false;
        altFieldFocused = false;
        menuSettingsOpen = true;
        developerOpen = false;
    }

    private static float ease(float value) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }

        float mouseX = (float) click.x();
        float mouseY = (float) click.y();
        boolean wasDeveloperOpen = developerOpen;
        developerOpen = false;

        if (menuSettingsFade > 0.05F) {
            clickMenuSettings(mouseX, mouseY);
            return true;
        }

        if (altsFade > 0.05F) {
            if (inside(mouseX, mouseY, altPanelX, altPanelY, altPanelW, altPanelH)) {
                clickAlts(mouseX, mouseY);
            } else {
                altsOpen = false;
                altFieldFocused = false;
            }

            return true;
        }

        float[] telegram = telegramBox();

        if (inside(mouseX, mouseY, telegram[0], telegram[1], telegram[2], telegram[3])) {
            openLink(telegramUrl);
            return true;
        }

        float[] developer = developerBox();

        if (inside(mouseX, mouseY, developer[0], developer[1], developer[2], developer[3])) {
            developerOpen = !wasDeveloperOpen;
            return true;
        }

        if (wild) {
            for (int index = 0; index < wildIconX.length; index++) {
                if (!inside(mouseX, mouseY, wildIconX[index], wildIconY,
                    wildIconSize, wildIconSize)) {
                    continue;
                }

                switch (index) {
                    case 0 -> openLanguage();
                    case 1 -> openAlts();
                    case 2 -> openMenuSettings();
                    default -> client.scheduleStop();
                }

                return true;
            }

            float wildX = (RenderUtil.scaledWidth() - wildButtonW) / 2.0F;

            for (int index = 0; index < wildLabels.length; index++) {
                float wildY = wildButtonsY + index * (wildButtonH + wildButtonGap);

                if (!inside(mouseX, mouseY, wildX, wildY, wildButtonW, wildButtonH)) {
                    continue;
                }

                switch (index) {
                    case 0 -> openSingleplayer();
                    case 1 -> openMultiplayer();
                    case 2 -> {
                        altsOpen = true;
                        altFieldFocused = false;
                    }
                    default -> client.scheduleStop();
                }

                return true;
            }

            return super.mouseClicked(click, doubled);
        }

        float accountChipW = 152.0F * unit;
        float accountChipH = 34.0F * unit;
        float accountChipX = RenderUtil.scaledWidth() - pageMargin * unit - accountChipW;
        float accountChipY = headerCenterY - accountChipH / 2.0F;

        if (inside(mouseX, mouseY, accountChipX, accountChipY, accountChipW, accountChipH)) {
            openAlts();
            return true;
        }

        if (inside(mouseX, mouseY, heroX, cardsY, cardW, cardHeight * unit)) {
            openSingleplayer();
            return true;
        }

        if (inside(mouseX, mouseY, heroX + cardW + cardGap * unit, cardsY, cardW,
            cardHeight * unit)) {
            openMultiplayer();
            return true;
        }

        for (int index = 0; index < chipLabels.length; index++) {
            float x = heroX + index * (chipW + chipGap * unit);

            if (!inside(mouseX, mouseY, x, chipsY, chipW, chipHeight * unit)) {
                continue;
            }

            switch (index) {
                case 0 -> openMenuSettings();
                case 1 -> openAlts();
                case 2 -> openLanguage();
                default -> client.scheduleStop();
            }

            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    private void clickMenuSettings(float mouseX, float mouseY) {
        float panelY = settingsPanelDrawY;

        if (!inside(mouseX, mouseY, settingsPanelX, panelY, settingsPanelW, settingsPanelH)) {
            menuSettingsOpen = false;
            return;
        }

        float[] close = menuSettingsCloseBox(panelY);

        if (inside(mouseX, mouseY, close[0], close[1], close[2], close[3])) {
            menuSettingsOpen = false;
            return;
        }

        for (int index = 0; index < HudConfig.menuStyleNames.length; index++) {
            float[] box = menuSettingsStyleBox(panelY, index);

            if (inside(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
                if (HudConfig.menuStyle != index) {
                    HudConfig.menuStyle = index;
                    wild = index == HudConfig.menuWild;
                    layout();
                }

                return;
            }
        }

        if (!wild) {
            for (int index = 0; index < MenuBackdrop.wallpaperCount(); index++) {
                float[] box = menuSettingsSwatchBox(panelY, index);

                if (inside(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
                    HudConfig.menuWallpaper = index;
                    return;
                }
            }
        }

        float[] soundBox = menuSettingsSoundBox(panelY);

        if (inside(mouseX, mouseY, soundBox[0], soundBox[1], soundBox[2], soundBox[3])) {
            HudConfig.interfaceSounds = !HudConfig.interfaceSounds;
            VexanceSounds.guiClick();
            return;
        }

        for (int index = 0; index < 3; index++) {
            float[] box = menuSettingsActionBox(panelY, index);

            if (!inside(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
                continue;
            }

            switch (index) {
                case 0 -> client.setScreen(new OptionsScreen(this, client.options));
                case 1 -> openLanguage();
                default -> menuSettingsOpen = false;
            }

            return;
        }
    }

    private void clickAlts(float mouseX, float mouseY) {
        float padding = 22.0F * unit;

        if (inside(mouseX, mouseY, altCloseX, altCloseY, 22.0F * unit, 22.0F * unit)) {
            altsOpen = false;
            altFieldFocused = false;
            return;
        }

        float fieldX = altPanelX + padding;
        float fieldW = altPanelW - padding * 2.0F;

        if (inside(mouseX, mouseY, fieldX, altFieldY, fieldW, altFieldH)) {
            altFieldFocused = true;
            return;
        }

        altFieldFocused = false;
        List<String> names = Alts.list();
        int visible = Math.max(1, (int) (altListH / altRowH));

        for (int index = 0; index < visible && index + altScroll < names.size(); index++) {
            int realIndex = index + altScroll;
            float rowY = altListY + index * altRowH;
            float rowH = altRowH - 4.0F * unit;

            if (inside(mouseX, mouseY, fieldX, rowY, fieldW, rowH)) {
                if (inside(mouseX, mouseY, fieldX + fieldW - 32.0F * unit, rowY,
                    26.0F * unit, rowH)) {
                    Alts.remove(realIndex);
                } else {
                    Alts.select(realIndex);
                }

                return;
            }
        }

        float gap = 8.0F * unit;
        float buttonW = (fieldW - gap * 2.0F) / 3.0F;

        for (int index = 0; index < 3; index++) {
            float x = fieldX + index * (buttonW + gap);

            if (inside(mouseX, mouseY, x, altButtonsY, buttonW, 38.0F * unit)) {
                if (index == 0) {
                    if (!altInput.isBlank() && Alts.add(altInput)) {
                        altInput = "";
                    }
                } else if (index == 1) {
                    String nick = Alts.randomNick();

                    if (Alts.add(nick)) {
                        Alts.select(Alts.list().size() - 1);
                    }
                } else {
                    Alts.clear();
                }

                return;
            }
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (menuSettingsOpen) {
                menuSettingsOpen = false;
                return true;
            }

            if (altFieldFocused) {
                altFieldFocused = false;
                return true;
            }

            if (altsOpen) {
                altsOpen = false;
                return true;
            }

            return true;
        }

        if (altsOpen && altFieldFocused) {
            if (input.key() == GLFW.GLFW_KEY_ENTER) {
                if (!altInput.isBlank() && Alts.add(altInput)) {
                    altInput = "";
                }

                altFieldFocused = false;
                return true;
            }

            if (input.key() == GLFW.GLFW_KEY_BACKSPACE && !altInput.isEmpty()) {
                altInput = altInput.substring(0, altInput.length() - 1);
            }

            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (altsOpen && altFieldFocused && input.isValidChar()) {
            int codepoint = input.codepoint();
            boolean allowed = Character.isLetterOrDigit(codepoint) || codepoint == '_';

            if (allowed && altInput.length() < 16) {
                altInput += new String(Character.toChars(codepoint));
            }

            return true;
        }

        return super.charTyped(input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal,
        double vertical) {
        if (menuSettingsOpen) {
            return true;
        }

        if (altsOpen && inside((float) mouseX, (float) mouseY, altPanelX, altListY,
            altPanelW - 44.0F * unit, altListH)) {
            altScroll += vertical > 0.0 ? -1 : 1;
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private void openSingleplayer() {
        client.setScreen(new SelectWorldScreen(this));
    }

    private void openMultiplayer() {
        client.setScreen(new MultiplayerScreen(this));
    }

    private void openLanguage() {
        client.setScreen(new LanguageOptionsScreen(this, client.options,
            client.getLanguageManager()));
    }

    private void openLink(String url) {
        try {
            Util.getOperatingSystem().open(URI.create(url));
        } catch (RuntimeException ignored) {
        }
    }

    private boolean inside(float mouseX, float mouseY, float x, float y, float width,
        float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
