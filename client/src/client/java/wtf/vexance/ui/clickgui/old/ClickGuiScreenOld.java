package wtf.vexance.ui.clickgui.old;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.ClientInfo;
import wtf.vexance.config.HudConfig;
import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.configs.ConfigCodec;
import wtf.vexance.configs.ConfigCloud;
import wtf.vexance.configs.ConfigStore;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.StevePreview;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.render.hud.media.SoundCloud;
import wtf.vexance.render.hud.media.TrackArt;
import wtf.vexance.render.hud.media.TrackLibrary;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.ui.GuiLayout;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.clickgui.ClickGuiModernScreen;

public class ClickGuiScreenOld extends Screen {
    private static final float maxPanelWidth = 640.0F;
    private static final float maxPanelHeight = 420.0F;
    private static final float topbarHeight = 40.0F;
    private static final float panelRadius = 12.0F;
    private static final float columnsPadding = 12.0F;
    private static final float columnGap = 8.0F;
    private static final float cardGap = 8.0F;
    private static final float cardPadding = 9.0F;
    private static final float cardPaddingBottom = 8.0F;
    private static final float headHeight = 14.0F;
    private static final float headGap = 10.0F;
    private static final float fieldGap = 9.0F;
    private static final float checkGap = 8.0F;
    private static final float labelHeight = 11.0F;
    private static final float labelGap = 5.0F;
    private static final float toggleWidth = 22.0F;
    private static final float toggleHeight = 12.0F;
    private static final float searchMax = 320.0F;
    private static final float scrollStep = 22.0F;
    private static final float fadeLength = 8.0F;
    private static final int columns = 3;

    private static final int dotBorder = 0x25FFFFFF;

    private static final int iconSearch = 0xE572;
    private static final int iconChevronLeft = 0xE161;
    private static final int iconSettings = 0xE57F;

    private static final int iconConfigs = 0xE2B1;
    private static final int iconLock = 0xE3DE;
    private static final int iconCheck = 0xE155;
    private static final int iconSparkle = 0xE5C3;
    private static final int[] rightIcons = {iconSettings, iconConfigs};

    private static final String[] shaderNames = {"Base", "Cloud", "System", "Atheryx", "Flow",
        "Swift", "Flower"};
    private static final int[] colorPresets = {0xFFFFFF, 0xFFE18A, 0xFF9F9F, 0xFFB8D5, 0xC8FF9D,
        0x91EAFF, 0x9D7BFF, 0xD98BFF};

    private static final int focusNone = 0;
    private static final int focusSearch = 1;
    private static final int focusText = 2;
    private static final int focusHex = 3;
    private static final int focusImport = 4;
    private static final int focusName = 5;
    private static final int focusTrack = 6;

    private static final int iconMusic = 0xE474;
    private static final int iconHud = 0xE3A1;
    private static final int iconHeart = 0xE356;
    private static final int iconPlay = 0xE4E6;
    private static final int iconPause = 0xE4BA;
    private static final int iconRepeat = 0xE52A;
    private static final int iconShuffle = 0xE5A6;
    private static final int iconLoader = 0xE3D5;
    private static final int iconSkipBack = 0xE5B1;
    private static final int iconSkipNext = 0xE5B2;

    private static final int iconConfigLoad = 0xE246;
    private static final int iconConfigSave = 0xE556;
    private static final int iconConfigAuto = 0xE523;
    private static final int iconConfigShare = 0xE581;
    private static final int iconConfigTrash = 0xE6A1;
    private static final int iconConfigShield = 0xE595;
    private static final int iconConfigShieldCheck = 0xE588;
    private static final int iconFilePlus = 0xE29C;
    private static final int iconPen = 0xE4C0;
    private static final int iconClose = 0xE72B;
    private static final int iconGear = 0xE5B6;

    private MsdfFont textFont;
    private MsdfFont iconFont;
    private MsdfFont logoFont;

    private static int savedCategory;
    private static int savedSettingsPage;
    private static float savedSettingsScroll;
    private static float savedCenterX = -1.0F;
    private static float savedCenterY = -1.0F;
    private static final float[] savedColScroll = new float[columns];
    private static final float[] blurHoverAnim = new float[shaderNames.length];
    private static long lastBlurAnimNanos;

    private int activeCategory;
    private String searchQuery = "";
    private Module bindingModule;
    private int focusType = focusNone;
    private Setting focusSetting;
    private String hexBuffer = "";
    private Module hintModule;
    private float hintAlpha;

    private final Object[] navOwners;
    private final Object[] rightOwners;
    private final List<Region> regions = new ArrayList<>();
    private final Set<Object> owners = new LinkedHashSet<>();
    private final Map<Object, Float> hovers = new HashMap<>();

    private final float[] colScroll = new float[columns];
    private final float[] colScrollTarget = new float[columns];
    private final float[] colContent = new float[columns];
    private final float[] colMaxScroll = new float[columns];

    private float size;
    private float panelX;
    private float panelY;
    private float panelW;
    private float panelH;
    private float colsLeft;
    private float colsTop;
    private float colsBottom;
    private float colWidth;

    private int lastMouseX;
    private int lastMouseY;
    private boolean draggingWindow;
    private float dragOffsetX;
    private float dragOffsetY;
    private Setting activeSlider;
    private boolean activeRangeHigh;

    private float centerX;
    private float centerY;
    private boolean placed;
    private float openProgress;
    private float openVelocity;
    private boolean closing;
    private float itemAnim = 1.0F;
    private long lastFrameNanos;
    private float bandY;

    private int openCategory = -1;
    private Module openExpand;
    private boolean settingsOpen;
    private int settingsPage;
    private float settingsAnim;

    private int settingsPageFrom;
    private float settingsPageAnim = 1.0F;
    private float settingsX;
    private float settingsY;
    private float settingsW;
    private float settingsH;
    private float settingsScroll;
    private float settingsScrollTarget;
    private float settingsMaxScroll;
    private int activeSettingsSlider = -1;

    private boolean configsOpen;
    private float configsAnim;
    private float configsScroll;
    private float configsScrollTarget;
    private float configsMaxScroll;
    private CloudConfigEntry configsSelected;
    private String importBuffer = "";
    private String nameBuffer = "";

    private GuiLayout.Block layoutBlock;
    private float layoutGrabX;
    private float layoutGrabY;
    private float layoutGrabDx;
    private float layoutGrabDy;
    private boolean layoutMode;
    private boolean bandBottom;
    private boolean bandVisualBottom;
    private static final float gridStep = 6.0F;
    private final Map<GuiLayout.Block, float[]> layoutBoxes = new EnumMap<>(GuiLayout.Block.class);

    private String trackQuery = "";
    private volatile java.util.List<SoundCloud.Track> trackResults = java.util.List.of();
    private volatile String trackStatus = "";
    private float trackSpinner;
    private boolean trackError;
    private long lastLibraryAnimNanos;

    private boolean shareDialog;
    private float shareAnim;

    private final float[] chipHover = new float[6];
    private final float[] rowHover = new float[64];
    private float statusAnim;

    private String statusShown = "";
    private volatile String configsStatus = "";
    private volatile boolean configsBusy;
    private final java.util.concurrent.ConcurrentLinkedQueue<String[]> configResults =
        new java.util.concurrent.ConcurrentLinkedQueue<>();
    private static final float settingsHeader = 46.0F;
    private static final int settingsColumns = 3;
    private static final float settingsGridGap = 7.0F;
    private static final float settingsCardHeight = 140.0F;
    private static final float settingsPreviewHeight = 100.0F;
    private static final float settingsSliderHeight = 36.0F;
    private static final float settingsSectionGap = 14.0F;

    public ClickGuiScreenOld() {
        this(-1, null);
    }

    public ClickGuiScreenOld(int category, Module expanded) {
        super(Text.literal(ClientInfo.clientName));
        openCategory = category;
        openExpand = expanded;
        activeCategory = savedCategory;
        settingsPage = savedSettingsPage;
        settingsScroll = savedSettingsScroll;
        settingsScrollTarget = savedSettingsScroll;
        System.arraycopy(savedColScroll, 0, colScroll, 0, columns);
        System.arraycopy(savedColScroll, 0, colScrollTarget, 0, columns);
        navOwners = new Object[Modules.categories.size()];
        rightOwners = new Object[rightIcons.length];

        for (int i = 0; i < navOwners.length; i++) {
            navOwners[i] = new Object();
        }

        for (int i = 0; i < rightOwners.length; i++) {
            rightOwners[i] = new Object();
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        savedCategory = activeCategory;
        savedSettingsPage = settingsPage;
        savedSettingsScroll = settingsScrollTarget;
        savedCenterX = centerX;
        savedCenterY = centerY;
        System.arraycopy(colScrollTarget, 0, savedColScroll, 0, columns);
        closing = true;
    }

    private void openModern() {
        savedCategory = activeCategory;
        savedSettingsPage = settingsPage;
        savedSettingsScroll = settingsScrollTarget;
        savedCenterX = centerX;
        savedCenterY = centerY;
        System.arraycopy(colScrollTarget, 0, savedColScroll, 0, columns);
        HudConfig.guiStyle = 1;
        MinecraftClient.getInstance().setScreen(new ClickGuiModernScreen());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (!loadFonts()) {
            return;
        }

        place();
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        update(mouseX, mouseY);

        if (closing && openProgress <= 0.0F) {
            return;
        }

        buildLayout();
        Matrix4f matrix = RenderUtil.projection();
        RenderUtil.submit(() -> draw(matrix));
    }

    private void draw(Matrix4f matrix) {
        for (Region region : regions) {
            if (region.alpha <= 0.01F) {
                continue;
            }

            switch (region.type) {
                case dim -> drawDim(matrix, region);
                case panel -> drawPanel(matrix, region);
                case topbar -> drawTopbar(matrix, region);
                case gear -> drawGear(matrix, region);
                case brand -> drawBrand(matrix, region);
                case nav -> drawNav(matrix, region);
                case search -> drawSearch(matrix, region);
                case right -> drawRight(matrix, region);
                case style -> drawIconButton(matrix, region, iconSparkle);
                case close -> drawIconButton(matrix, region, iconClose);
                case preview -> drawPreview(matrix, region);
                case card -> drawCard(matrix, region);
                case head -> drawHead(matrix, region);
                case bind -> drawBind(matrix, region);
                case toggle -> drawSwitch(matrix, region, ((Module) region.owner).toggle);
                case field -> drawField(matrix, region);
                case seg -> drawSegment(matrix, region);
                case slider -> drawSlider(matrix, region);
                case check -> drawCheck(matrix, region);
                case box -> drawBox(matrix, region);
                case colorbox -> drawColorbox(matrix, region);
                case hex -> drawHex(matrix, region);
                case dot -> drawDot(matrix, region);
                case scrollbar -> drawScrollbar(matrix, region);
                case empty -> drawEmpty(matrix, region);
            }
        }

        if (layoutMode) {
            drawLayoutOverlay(matrix);
            drawLayoutHint(matrix);
        }

        if (settingsAnim > 0.01F) {
            drawSettings(matrix);
        }

        if (configsAnim > 0.01F) {
            drawConfigs(matrix);
        }

        if (hintModule != null && hintAlpha > 0.01F) {
            drawHint(matrix);
        }
    }

    private void drawHint(Matrix4f matrix) {
        float fade = easeOut(openProgress);
        float alpha = hintAlpha * fade;
        String content = fit(textFont, hintModule.description, 8.0F * size,
            Math.max(80.0F * size, panelW * size - 40.0F * size));
        float textW = Ui.width(textFont, content, 8.0F * size);
        float chipW = textW + 24.0F * size;
        float chipH = 20.0F * size;
        float chipX = panelX + (panelW * size - chipW) / 2.0F;
        float drift = (1.0F - hintAlpha) * 4.0F * size;
        float chipY = panelY - 9.0F * size - chipH - drift;

        Ui.border(matrix, chipX, chipY, chipW, chipH, 8.0F * size, opaque(alpha));
        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipW, chipH, 8.0F * size,
            Ui.withAlpha(Theme.panelBackground(), opaque(alpha)));

        Ui.text(matrix, textFont, content, chipX + (chipW - textW) / 2.0F,
            Ui.textTop(textFont, chipY + chipH / 2.0F, 8.0F * size), 8.0F * size,
            Ui.withAlpha(Theme.textColor(), Math.round(215.0F * alpha)));
    }

    private void drawDim(Matrix4f matrix, Region region) {

        RenderUtil.drawRoundedRect(matrix, 0.0F, 0.0F, RenderUtil.scaledWidth(),
            RenderUtil.scaledHeight(), 0.0F, Ui.withAlpha(Theme.dim(), Math.round(52.0F * region.alpha)));
    }

    private void drawPanel(Matrix4f matrix, Region region) {
        Ui.border(matrix, region.x, region.y, region.width, region.height,
            panelRadius * size, region.alpha);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y,
            region.width, region.height, panelRadius * size,
            Ui.withAlpha(Theme.panelBackground(), opaque(region.alpha)));
    }

    private void drawTopbar(Matrix4f matrix, Region region) {
        int fill = Ui.withAlpha(Theme.topbarBackground(), Math.round(230.0F * region.alpha));
        float content = region.height / size - 1.0F;
        int border = Ui.withAlpha(Theme.topbarBorder(), Math.round(210.0F * region.alpha));

        if (bandVisualBottom) {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y + size, region.width,
                content * size, (panelRadius - 1.0F) * size, fill);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y + size, region.width,
                (content - 10.0F) * size, 0.0F, fill);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, size, 0.0F,
                border);
        } else {
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, content * size,
                (panelRadius - 1.0F) * size, fill);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y + 10.0F * size, region.width,
                (content - 10.0F) * size, 0.0F, fill);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y + content * size, region.width,
                size, 0.0F, border);
        }
    }

    private void drawGear(Matrix4f matrix, Region region) {
        boolean hovered = pointer(region);

        if (layoutMode || hovered) {
            int fill = layoutMode
                ? Ui.withAlpha(Theme.accent(), Math.round(52.0F * region.alpha))
                : Ui.withAlpha(Theme.navHoverBackground(), opaque(region.alpha));
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                6.0F * size, fill);
        }

        int tint = layoutMode ? Theme.accent()
            : hovered ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, iconFont, glyph(iconGear), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 11.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    private void drawLayoutOverlay(Matrix4f matrix) {
        for (Map.Entry<GuiLayout.Block, float[]> entry : layoutBoxes.entrySet()) {
            float[] box = entry.getValue();
            float x = box[0] - 4.0F * size;
            float y = box[1] - 4.0F * size;
            float width = box[2] - box[0] + 8.0F * size;
            float height = box[3] - box[1] + 8.0F * size;
            boolean over = inside(lastMouseX, lastMouseY, x, y, width, height);
            boolean bright = entry.getKey() == layoutBlock
                || layoutBlock == null && over;
            int border = Ui.withAlpha(Theme.accent(), Math.round(bright ? 205.0F : 92.0F));
            int fill = Ui.withAlpha(Theme.accent(), Math.round(bright ? 26.0F : 13.0F));
            RenderUtil.drawRoundedRect(matrix, x, y, width, height, 7.0F * size, border);
            RenderUtil.drawRoundedRect(matrix, x + size, y + size, width - 2.0F * size,
                height - 2.0F * size, 6.0F * size, fill);
        }
    }

    private void drawLayoutHint(Matrix4f matrix) {
        String line = "Тащи полосу · липнет к краю · ПКМ - центр · сброс по гайке";
        float textW = Ui.width(textFont, line, 9.0F * size);
        float chipW = textW + 24.0F * size;
        float chipH = 22.0F * size;
        float chipX = panelX + (panelW * size - chipW) / 2.0F;
        float chipY = panelY + panelH * size - chipH - 12.0F * size
            - (bandVisualBottom ? (topbarHeight + 8.0F) * size : 0.0F);

        Ui.border(matrix, chipX, chipY, chipW, chipH, 8.0F * size, openProgress);
        RenderUtil.drawRoundedRect(matrix, chipX, chipY, chipW, chipH, 8.0F * size,
            Ui.withAlpha(Theme.panelBackground(), opaque(1.0F)));
        Ui.text(matrix, textFont, line, chipX + (chipW - textW) / 2.0F,
            Ui.textTop(textFont, chipY + chipH / 2.0F, 9.0F * size), 9.0F * size,
            Ui.withAlpha(Theme.textColor(), 215));
    }

    private void drawBrand(Matrix4f matrix, Region region) {
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            9.0F * size, Ui.withAlpha(Theme.accent(), Math.round(235.0F * region.alpha)));
        Ui.glyph(matrix, logoFont, "A", region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 13.5F * size,
            Ui.withAlpha(0xFF0C0D12, opaque(region.alpha)));

        Ui.text(matrix, textFont, "Vexance", region.x + region.width + 11.0F * size,
            Ui.textTop(textFont, region.y + region.height / 2.0F, 10.5F * size), 10.5F * size,
            Ui.withAlpha(Theme.textColor(), opaque(region.alpha)));
    }

    private void drawNav(Matrix4f matrix, Region region) {
        int index = (Integer) region.data;

        boolean active = index == activeCategory && settingsAnim < 0.01F
            && configsAnim < 0.01F;
        float hover = hover(navOwners[index]);

        if (active || hover > 0.01F) {
            int background = active ? Theme.navActiveBackground() : Theme.navHoverBackground();
            int alpha = active ? opaque(region.alpha) : Math.round(255.0F * hover * region.alpha);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                6.0F * size, Ui.withAlpha(background, alpha));
        }

        int tint = active ? Theme.accent() : Ui.mix(Theme.navIdle(), Theme.navHoverText(), hover);
        Ui.glyph(matrix, iconFont, Modules.categories.get(index).icon,
            region.x + region.width / 2.0F, region.y + region.height / 2.0F, 11.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    private void drawSearch(Matrix4f matrix, Region region) {
        boolean focused = focusType == focusSearch;
        boolean pointer = pointer(region);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, Ui.withAlpha(Theme.searchBackground(), opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
            focused ? region.alpha : region.alpha * (pointer ? 1.0F : 0.6F));

        if (focused) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, 7.0F * size,
                Theme.accent(), Math.round(150.0F * region.alpha));
        }

        Ui.glyph(matrix, iconFont, glyph(iconSearch), region.x + region.width - 14.0F * size,
            region.y + region.height / 2.0F, 9.0F * size,
            Ui.withAlpha(Theme.searchIcon(), opaque(region.alpha)));

        boolean empty = searchQuery.isEmpty();
        String value = empty && !focused ? "Поиск..." : fit(textFont, searchQuery, 7.0F * size,
            region.width - 40.0F * size);
        int color = value.isEmpty() ? Theme.searchPlaceholder() : Theme.searchText();
        Ui.text(matrix, textFont, value, region.x + 12.0F * size,
            Ui.textTop(textFont, region.y + region.height / 2.0F, 7.0F * size), 7.0F * size,
            Ui.withAlpha(color, opaque(region.alpha)));

        if (focused && blink()) {
            float caretX = region.x + 12.0F * size + Ui.width(textFont, value, 7.0F * size)
                + 1.5F * size;
            RenderUtil.drawRoundedRect(matrix, caretX,
                region.y + region.height / 2.0F - 4.0F * size, size, 8.0F * size, 0.0F,
                Ui.withAlpha(Theme.searchText(), opaque(region.alpha)));
        }
    }

    private void drawRight(Matrix4f matrix, Region region) {
        int index = (Integer) region.data;
        float hover = hover(rightOwners[index]);
        boolean active = (index == 0 && settingsOpen)
            || (index == 1 && configsOpen);

        if (active || hover > 0.01F) {
            int background = active ? Theme.navActiveBackground() : Theme.navHoverBackground();
            int alpha = active ? opaque(region.alpha)
                : Math.round(255.0F * hover * region.alpha);
            RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
                6.0F * size, Ui.withAlpha(background, alpha));
        }

        int tint = active ? Theme.accent() : Ui.mix(Theme.navIdle(), Theme.navHoverText(), hover);
        Ui.glyph(matrix, iconFont, glyph(rightIcons[index]), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 11.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    private void drawIconButton(Matrix4f matrix, Region region, int icon) {
        boolean pointer = pointer(region);
        int fill = Ui.withAlpha(Theme.navHoverBackground(),
            pointer ? opaque(region.alpha) : Math.round(120.0F * region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            7.0F * size, fill);
        int tint = pointer ? Theme.textColor() : Theme.mutedColor();
        Ui.glyph(matrix, iconFont, glyph(icon), region.x + region.width / 2.0F,
            region.y + region.height / 2.0F, 10.0F * size,
            Ui.withAlpha(tint, opaque(region.alpha)));
    }

    private void drawPreview(Matrix4f matrix, Region region) {
        Ui.border(matrix, region.x, region.y, region.width, region.height, 8.0F * size,
            region.alpha);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            8.0F * size, Ui.withAlpha(Theme.cardBackground(), opaque(region.alpha)));

        float pad = 10.0F * size;
        StevePreview.pointer(lastMouseX, lastMouseY);
        StevePreview.request(region.x + pad, region.y + pad, region.width - pad * 2.0F,
            region.height - pad * 2.0F, region.alpha);
    }

    private void drawSettings(Matrix4f matrix) {
        float x = panelX + settingsX * size;
        float top = settingsTop();
        float width = settingsW * size;
        float height = settingsDisplayHeight() * size;
        float alpha = easeOut(openProgress) * settingsAnim;
        float header = settingsHeader * size;
        float contentTop = settingsContentTop();
        float viewport = settingsViewport();

        Ui.border(matrix, x, top, width, height, 9.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, x, top, width, height, 9.0F * size,
            Ui.withAlpha(Theme.cardBackground(), opaque(alpha)));

        if (settingsPageAnim < 0.995F) {
            float pageEase = easeOut(settingsPageAnim);
            boolean forward = settingsPage > settingsPageFrom;
            float slide = 16.0F * size;
            float outShift = forward ? slide * pageEase : -slide * pageEase;
            float inShift = forward ? -slide * (1.0F - pageEase) : slide * (1.0F - pageEase);
            Matrix4f outMatrix = new Matrix4f(matrix).translate(outShift, 0.0F, 0.0F);
            Matrix4f inMatrix = new Matrix4f(matrix).translate(inShift, 0.0F, 0.0F);

            if (settingsPageFrom == 0) {
                drawSettingsRoot(outMatrix, x, top, width, alpha * (1.0F - pageEase));
            } else if (settingsPageFrom == 2) {
                drawLibrarySettings(outMatrix, alpha * (1.0F - pageEase));
            } else if (settingsPageFrom == 3) {
                drawHudSettings(outMatrix, alpha * (1.0F - pageEase));
            } else {
                drawBlurSettings(outMatrix, alpha * (1.0F - pageEase));
            }

            if (settingsPage == 0) {
                drawSettingsRoot(inMatrix, x, top, width, alpha * pageEase);
            } else if (settingsPage == 2) {
                drawLibrarySettings(inMatrix, alpha * pageEase);
            } else if (settingsPage == 3) {
                drawHudSettings(inMatrix, alpha * pageEase);
            } else {
                drawBlurSettings(inMatrix, alpha * pageEase);
            }
        } else if (settingsPage == 0) {
            drawSettingsRoot(matrix, x, top, width, alpha);
        } else if (settingsPage == 2) {
            drawLibrarySettings(matrix, alpha);
        } else if (settingsPage == 3) {
            drawHudSettings(matrix, alpha);
        } else {
            drawBlurSettings(matrix, alpha);
        }

        if (settingsPage >= 1) {
            LayoutBox panel = settingsPanelBox();
            LayoutBox content = settingsContentBox();
            float innerX = panel.x() + size;
            float innerW = panel.w() - 2.0F * size;

            if (content.y() > panel.y() + size) {
                RenderUtil.drawRoundedRect(matrix, innerX, panel.y() + size, innerW,
                    content.y() - panel.y() - size, 0.0F,
                    Ui.withAlpha(Theme.cardBackground(), opaque(alpha)));
            }

            float contentBottom = content.y() + content.h();
            float panelBottom = panel.y() + panel.h() - size;

            if (contentBottom < panelBottom) {
                RenderUtil.drawRoundedRect(matrix, innerX, contentBottom, innerW,
                    panelBottom - contentBottom, 0.0F,
                    Ui.withAlpha(Theme.cardBackground(), opaque(alpha)));
            }
        }

        RenderUtil.drawRoundedRect(matrix, x + size, top + size, width - 2.0F * size, header,
            8.0F * size, Ui.withAlpha(Theme.topbarBackground(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, x + size, top + size + header - 8.0F * size,
            width - 2.0F * size, 8.0F * size, 0.0F,
            Ui.withAlpha(Theme.topbarBackground(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, x + size, top + header, width - 2.0F * size, size,
            0.0F, Ui.withAlpha(Theme.topbarBorder(), Math.round(180.0F * alpha)));

        float backSize = 22.0F * size;
        float backX = x + 12.0F * size;
        float backY = top + (header - backSize) / 2.0F;
        boolean backHover = inside(lastMouseX, lastMouseY, backX, backY, backSize, backSize);

        if (backHover) {
            RenderUtil.drawRoundedRect(matrix, backX, backY, backSize, backSize, 6.0F * size,
                Ui.withAlpha(Theme.navHoverBackground(), opaque(alpha)));
        }

        Ui.glyph(matrix, iconFont, glyph(iconChevronLeft), backX + backSize / 2.0F,
            backY + backSize / 2.0F, 12.0F * size,
            Ui.withAlpha(backHover ? Theme.textColor() : Theme.mutedColor(), opaque(alpha)));

        String title = switch (settingsPage) {
            case 1 -> "Блюр";
            case 2 -> "Треки";
            case 3 -> "Hud";
            default -> "Настройки";
        };
        String subtitle = switch (settingsPage) {
            case 1 -> "Размытие и скругление углов";
            case 2 -> "Поиск SoundCloud, избранное и воспроизведение";
            case 3 -> "Стиль худ-элементов";
            default -> "Персонализация клиента";
        };
        Ui.text(matrix, textFont, title, x + 44.0F * size,
            Ui.textTop(textFont, top + 17.0F * size, 12.0F * size), 12.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, subtitle, x + 44.0F * size,
            Ui.textTop(textFont, top + 31.0F * size, 8.5F * size), 8.5F * size,
            Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));
    }

    private void drawSettingsRoot(Matrix4f matrix, float x, float top, float width, float alpha) {
        float rowX = x + 16.0F * size;
        float rowW = width - 32.0F * size;
        float rowY = top + (settingsHeader + 14.0F) * size;
        float rowH = 58.0F * size;
        boolean hovered = inside(lastMouseX, lastMouseY, rowX, rowY, rowW, rowH);
        int fill = hovered ? Theme.navHoverBackground() : Theme.cardDisabled();

        Ui.border(matrix, rowX, rowY, rowW, rowH, 7.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, rowX, rowY,
            rowW, rowH, 7.0F * size, Ui.withAlpha(fill, opaque(alpha)));

        float iconSize = 36.0F * size;
        float iconX = rowX + 11.0F * size;
        float iconY = rowY + (rowH - iconSize) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, iconX, iconY, iconSize, iconSize, 8.0F * size,
            Ui.withAlpha(Theme.accent(), Math.round(40.0F * alpha)));
        Ui.glyph(matrix, iconFont, glyph(iconSettings), iconX + iconSize / 2.0F,
            iconY + iconSize / 2.0F, 16.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        Ui.text(matrix, textFont, "Блюр", rowX + 58.0F * size,
            Ui.textTop(textFont, rowY + 23.0F * size, 11.0F * size), 11.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, "Шейдеры, размытие и скругление углов", rowX + 58.0F * size,
            Ui.textTop(textFont, rowY + 39.0F * size, 8.0F * size), 8.0F * size,
            Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));

        float arrowSize = 12.0F * size;
        Ui.text(matrix, textFont, ">", rowX + rowW - arrowSize - 14.0F * size,
            Ui.textTop(textFont, rowY + rowH / 2.0F, arrowSize), arrowSize,
            Ui.withAlpha(hovered ? Theme.accent() : Theme.mutedColor(), opaque(alpha)));

        float themeY = rowY + rowH + 10.0F * size;
        float themeH = 44.0F * size;
        boolean themeHover = inside(lastMouseX, lastMouseY, rowX, themeY, rowW, themeH);
        int themeFill = themeHover ? Theme.navHoverBackground() : Theme.cardDisabled();

        Ui.border(matrix, rowX, themeY, rowW, themeH, 7.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, rowX, themeY,
            rowW, themeH, 7.0F * size, Ui.withAlpha(themeFill, opaque(alpha)));

        float tileY = themeY + (themeH - iconSize) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, iconX, tileY, iconSize, iconSize, 8.0F * size,
            Ui.withAlpha(Theme.accent(), Math.round(40.0F * alpha)));
        float dotRadius = 2.2F * size;
        float dotStep = 5.6F * size;
        float dotsW = dotStep * (Theme.themeCount - 1);
        float dotStartX = iconX + (iconSize - dotsW) / 2.0F;

        for (int i = 0; i < Theme.themeCount; i++) {

            float dotX = dotStartX + i * dotStep - dotRadius;
            float dotY = tileY + iconSize / 2.0F - dotRadius + (i - 2) * 1.2F * size;
            RenderUtil.drawRoundedRect(matrix, dotX, dotY, dotRadius * 2.0F, dotRadius * 2.0F,
                dotRadius, Ui.withAlpha(Theme.accentOf(i), opaque(alpha)));
        }

        Ui.text(matrix, textFont, "Тема", rowX + 58.0F * size,
            Ui.textTop(textFont, themeY + 17.0F * size, 11.0F * size), 11.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, Theme.themeNames[Theme.index()], rowX + 58.0F * size,
            Ui.textTop(textFont, themeY + 32.5F * size, 8.0F * size), 8.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        float chip = 26.0F * size;
        float chipGap = 6.0F * size;
        float chipsW = Theme.themeCount * chip + (Theme.themeCount - 1) * chipGap;
        float chipsX = rowX + rowW - chipsW - 14.0F * size;
        float chipsY = themeY + (themeH - chip) / 2.0F;

        for (int i = 0; i < Theme.themeCount; i++) {
            float chipX = chipsX + i * (chip + chipGap);
            boolean chosen = Theme.index() == i;

            if (chosen) {
                Ui.ring(matrix, chipX, chipsY, chip, chip, chip / 2.0F,
                    Theme.paletteColor(i, Theme.accent), opaque(alpha));
            } else {
                Ui.border(matrix, chipX, chipsY, chip, chip, chip / 2.0F, alpha);
            }
            RenderUtil.drawRoundedRect(matrix, chipX, chipsY, chip, chip, chip / 2.0F,
                Ui.withAlpha(Ui.mix(Theme.paletteColor(i, Theme.panel),
                    Theme.paletteColor(i, Theme.card), 0.6F), opaque(alpha)));

            float dot = 9.0F * size;
            RenderUtil.drawRoundedRect(matrix, chipX + (chip - dot) / 2.0F,
                chipsY + (chip - dot) / 2.0F, dot, dot, dot / 2.0F,
                Ui.withAlpha(Theme.paletteColor(i, Theme.accent), opaque(alpha)));
        }

        float tracksY = themeY + themeH + 10.0F * size;
        float tracksH = 58.0F * size;
        boolean tracksHover = inside(lastMouseX, lastMouseY, rowX, tracksY, rowW, tracksH);
        int tracksFill = tracksHover ? Theme.navHoverBackground() : Theme.cardDisabled();

        Ui.border(matrix, rowX, tracksY, rowW, tracksH, 7.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, rowX, tracksY,
            rowW, tracksH, 7.0F * size, Ui.withAlpha(tracksFill, opaque(alpha)));

        float tileY2 = tracksY + (tracksH - iconSize) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, iconX, tileY2, iconSize, iconSize, 8.0F * size,
            Ui.withAlpha(Theme.accent(), Math.round(40.0F * alpha)));
        Ui.glyph(matrix, iconFont, glyph(iconMusic), iconX + iconSize / 2.0F,
            tileY2 + iconSize / 2.0F, 16.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        Ui.text(matrix, textFont, "Треки", rowX + 58.0F * size,
            Ui.textTop(textFont, tracksY + 23.0F * size, 11.0F * size), 11.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, "Поиск SoundCloud, избранное и воспроизведение",
            rowX + 58.0F * size, Ui.textTop(textFont, tracksY + 39.0F * size, 8.0F * size),
            8.0F * size, Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));

        arrowSize = 12.0F * size;
        Ui.text(matrix, textFont, ">", rowX + rowW - arrowSize - 14.0F * size,
            Ui.textTop(textFont, tracksY + tracksH / 2.0F, arrowSize), arrowSize,
            Ui.withAlpha(tracksHover ? Theme.accent() : Theme.mutedColor(), opaque(alpha)));

        float hudY = tracksY + tracksH + 10.0F * size;
        float hudH = 58.0F * size;
        boolean hudHover = inside(lastMouseX, lastMouseY, rowX, hudY, rowW, hudH);
        int hudFill = hudHover ? Theme.navHoverBackground() : Theme.cardDisabled();

        Ui.border(matrix, rowX, hudY, rowW, hudH, 7.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, rowX, hudY,
            rowW, hudH, 7.0F * size, Ui.withAlpha(hudFill, opaque(alpha)));

        float tileY3 = hudY + (hudH - iconSize) / 2.0F;
        RenderUtil.drawRoundedRect(matrix, iconX, tileY3, iconSize, iconSize, 8.0F * size,
            Ui.withAlpha(Theme.accent(), Math.round(40.0F * alpha)));
        Ui.glyph(matrix, iconFont, glyph(iconHud), iconX + iconSize / 2.0F,
            tileY3 + iconSize / 2.0F, 16.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha)));

        Ui.text(matrix, textFont, "Hud", rowX + 58.0F * size,
            Ui.textTop(textFont, hudY + 23.0F * size, 11.0F * size), 11.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, HudConfig.hudStyleNames[HudConfig.hudStyle],
            rowX + 58.0F * size, Ui.textTop(textFont, hudY + 39.0F * size, 8.0F * size),
            8.0F * size, Ui.withAlpha(Theme.accent(), opaque(alpha)));

        arrowSize = 12.0F * size;
        Ui.text(matrix, textFont, ">", rowX + rowW - arrowSize - 14.0F * size,
            Ui.textTop(textFont, hudY + hudH / 2.0F, arrowSize), arrowSize,
            Ui.withAlpha(hudHover ? Theme.accent() : Theme.mutedColor(), opaque(alpha)));

        String hint = "Выберите раздел для настройки";
        float hintSize = 8.5F * size;
        Ui.text(matrix, textFont, hint, x + (width - Ui.width(textFont, hint, hintSize)) / 2.0F,
            Ui.textTop(textFont, top + (settingsHeader + 272.0F) * size, hintSize), hintSize,
            Ui.withAlpha(Theme.mutedColor(), Math.round(190.0F * alpha)));
    }

    private void drawBlurSettings(Matrix4f matrix, float alpha) {
        LayoutBox panel = settingsPanelBox();
        LayoutBox content = settingsContentBox();
        LayoutBox section = settingsSectionBox();
        long now = System.nanoTime();
        float delta = lastBlurAnimNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastBlurAnimNanos) / 1.0E9F);
        lastBlurAnimNanos = now;
        float previewH = settingsPreviewHeight * size;
        float previewInset = 5.0F * size;
        float labelSize = 7.2F * size;

        RenderUtil.pushScissor(content.x() - 2.0F * size, content.y(),
            content.w() + 4.0F * size, content.h());

        for (int i = 0; i < shaderNames.length; i++) {
            LayoutBox card = settingsCardBox(i);

            if (!intersectsView(card, content)) {
                continue;
            }

            boolean selected = HudConfig.blurShader == i;
            boolean hovered = card.contains(lastMouseX, lastMouseY);
            blurHoverAnim[i] += ((hovered ? 1.0F : 0.0F) - blurHoverAnim[i])
                * Math.min(1.0F, delta * 13.0F);
            float hoverEase = blurHoverAnim[i] * blurHoverAnim[i]
                * (3.0F - 2.0F * blurHoverAnim[i]);
            float cardY = card.y() - hoverEase * 1.5F * size;
            float pulse = 0.82F + 0.18F * (float) Math.sin(now / 1.0E9 * 2.6F);
            int fill = selected ? Ui.mix(Theme.cardDisabled(), Theme.accent(), 0.14F + hoverEase * 0.06F)
                : hoverEase > 0.01F ? Ui.mix(Theme.cardDisabled(), Theme.cardHover(), hoverEase) : Theme.cardDisabled();

            if (hoverEase > 0.01F && !selected) {
                RenderUtil.drawRoundedRect(matrix, card.x() - 2.0F * size, cardY - 2.0F * size,
                    card.w() + 4.0F * size, card.h() + 4.0F * size, 9.0F * size,
                    Ui.withAlpha(Theme.accent(), Math.round(20.0F * alpha * hoverEase)));
            }

            RenderUtil.drawRoundedRect(matrix, card.x(), cardY, card.w(), card.h(), 7.0F * size,
                Ui.withAlpha(fill, opaque(alpha)));

            if (selected) {
                Ui.ring(matrix, card.x(), cardY, card.w(), card.h(), 7.0F * size,
                    Theme.accent(), Math.round(150.0F * pulse * alpha));
            } else {
                Ui.border(matrix, card.x(), cardY, card.w(), card.h(), 7.0F * size, alpha);
            }

            LayoutBox preview = new LayoutBox(card.x() + previewInset, cardY + previewInset,
                card.w() - previewInset * 2.0F, previewH);

            if (selected) {
                Ui.ring(matrix, preview.x(), preview.y(), preview.w(), preview.h(), 6.0F * size,
                    Theme.accent(), Math.round(200.0F * alpha));
            } else {
                Ui.border(matrix, preview.x(), preview.y(), preview.w(), preview.h(),
                    6.0F * size, alpha);
            }

            boolean previewed = RenderUtil.drawBlurPreview(matrix, preview.x(), preview.y(),
                preview.w(), preview.h(), 5.0F * size, i, alpha);

            if (!previewed) {
                RenderUtil.drawRoundedRect(matrix, preview.x(), preview.y(), preview.w(),
                    preview.h(), 5.0F * size, Ui.withAlpha(Theme.boxBackground(), opaque(alpha)));
            }

            float nameCenterY = cardY + previewH + 15.0F * size;
            Ui.text(matrix, textFont, shaderNames[i], card.x() + 9.0F * size,
                Ui.textTop(textFont, nameCenterY, 9.5F * size), 9.5F * size,
                Ui.withAlpha(selected ? Theme.textColor() : hovered ? Theme.segmentHover() : Theme.bindColor(),
                    opaque(alpha)));
            Ui.text(matrix, textFont, "Демонстрация блюра", card.x() + 9.0F * size,
                Ui.textTop(textFont, nameCenterY + 11.0F * size, labelSize), labelSize,
                Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));

            float radio = 12.0F * size;
            float radioX = card.x() + card.w() - radio - 10.0F * size;
            float radioY = nameCenterY - radio / 2.0F;
            if (selected) {
                Ui.ring(matrix, radioX, radioY, radio, radio, radio / 2.0F,
                    Theme.accent(), opaque(alpha));
            } else {
                Ui.border(matrix, radioX, radioY, radio, radio, radio / 2.0F, alpha);
            }
            RenderUtil.drawRoundedRect(matrix, radioX, radioY, radio, radio, radio / 2.0F,
                Ui.withAlpha(fill, opaque(alpha)));

            if (selected) {
                float dot = 4.5F * size;
                RenderUtil.drawRoundedRect(matrix, radioX + (radio - dot) / 2.0F,
                    radioY + (radio - dot) / 2.0F, dot, dot, dot / 2.0F,
                    Ui.withAlpha(Theme.accent(), opaque(alpha)));
            }
        }

        if (intersectsView(section, content)) {
            Ui.text(matrix, textFont, "Параметры", section.x(),
                Ui.textTop(textFont, section.y() + 8.0F * size, 9.5F * size), 9.5F * size,
                Ui.withAlpha(Theme.textColor(), opaque(alpha)));
        }

        for (int i = 0; i < 4; i++) {
            LayoutBox slider = settingsSliderBox(i);

            if (!intersectsView(slider, content)) {
                continue;
            }

            String label = settingsSliderName(i);
            String value = Math.round(settingsSliderValue(i) * 100.0F) + "%";
            float sliderSize = 8.5F * size;
            Ui.text(matrix, textFont, label, slider.x(),
                Ui.textTop(textFont, slider.y() + 6.0F * size, sliderSize), sliderSize,
                Ui.withAlpha(Theme.textColor(), opaque(alpha)));
            Ui.text(matrix, textFont, value, slider.x() + slider.w()
                    - Ui.width(textFont, value, sliderSize),
                Ui.textTop(textFont, slider.y() + 6.0F * size, sliderSize), sliderSize,
                Ui.withAlpha(Theme.valueColor(), opaque(alpha)));

            float trackY = slider.y() + 18.0F * size;
            float trackH = 3.0F * size;
            float fraction = settingsSliderValue(i);
            RenderUtil.drawRoundedRect(matrix, slider.x(), trackY, slider.w(), trackH,
                trackH / 2.0F, Ui.withAlpha(Theme.trackRest(), opaque(alpha)));

            if (fraction > 0.005F) {
                RenderUtil.drawRoundedRect(matrix, slider.x(), trackY, slider.w() * fraction,
                    trackH, trackH / 2.0F, Ui.withAlpha(Theme.accent(), opaque(alpha)));
            }

            float knob = 7.0F * size;
            float knobX = slider.x() + (slider.w() - knob) * fraction;
            RenderUtil.drawRoundedRect(matrix, knobX, trackY + trackH / 2.0F - knob / 2.0F,
                knob, knob, knob / 2.0F, Ui.withAlpha(0xF8F9FF, opaque(alpha)));
        }

        RenderUtil.popScissor();

        drawSettingsScrollbar(matrix, panel, content, alpha);
    }

    private void drawHudSettings(Matrix4f matrix, float alpha) {
        LayoutBox content = settingsContentBox();
        float labelY = content.y() - settingsScroll * size + 8.0F * size;
        float labelSize = 9.5F * size;

        RenderUtil.pushScissor(content.x() - 2.0F * size, content.y(),
            content.w() + 4.0F * size, content.h());

        Ui.text(matrix, textFont, "Стиль", content.x(),
            Ui.textTop(textFont, labelY, labelSize), labelSize,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));

        for (int i = 0; i < HudConfig.hudStyleNames.length; i++) {
            LayoutBox card = hudStyleCardBox(i);
            boolean selected = HudConfig.hudStyle == i;
            boolean hovered = card.contains(lastMouseX, lastMouseY);
            int fill = selected ? Ui.withAlpha(Theme.accent(), Math.round(52.0F * alpha))
                : Ui.withAlpha(hovered ? Theme.cardHover() : Theme.cardDisabled(), opaque(alpha));

            RenderUtil.drawRoundedRect(matrix, card.x(), card.y(), card.w(), card.h(),
                7.0F * size, fill);

            if (selected) {
                Ui.ring(matrix, card.x(), card.y(), card.w(), card.h(), 7.0F * size,
                    Theme.accent(), opaque(alpha));
            } else {
                Ui.border(matrix, card.x(), card.y(), card.w(), card.h(), 7.0F * size, alpha);
            }

            String name = HudConfig.hudStyleNames[i];
            float textW = Ui.width(textFont, name, 9.5F * size);
            Ui.text(matrix, textFont, name, card.x() + (card.w() - textW) / 2.0F,
                Ui.textTop(textFont, card.y() + card.h() / 2.0F, 9.5F * size), 9.5F * size,
                Ui.withAlpha(selected ? Theme.textColor() : Theme.bindColor(), opaque(alpha)));
        }

        LayoutBox preview = hudPreviewBox();
        drawHudPreviewPanel(matrix, preview, alpha);

        RenderUtil.popScissor();

        drawSettingsScrollbar(matrix, settingsPanelBox(), content, alpha);
    }

    private void drawHudPreviewPanel(Matrix4f matrix, LayoutBox preview, float alpha) {
        RenderUtil.drawRoundedRect(matrix, preview.x(), preview.y(), preview.w(), preview.h(),
            12.0F * size, Ui.withAlpha(Theme.boxBackground(), opaque(alpha)));
        Ui.border(matrix, preview.x(), preview.y(), preview.w(), preview.h(), 12.0F * size,
            alpha * 0.5F);

        long now = System.nanoTime();
        int element = (int) (now / 1000000000L % 4);
        float phase = (float) (now % 1000000000L) / 1.0E9F;
        float slideIn = Math.min(1.0F, phase / 0.3F);
        float ease = slideIn * slideIn * (3.0F - 2.0F * slideIn);
        float slide = (1.0F - ease) * 16.0F * size;
        float fade = 0.35F + 0.65F * ease;

        float mockW = Math.min(preview.w() - 24.0F * size, 200.0F * size);
        float mockX = preview.x() + (preview.w() - mockW) / 2.0F + slide;
        float mockY = preview.y() + (preview.h() - hudMockHeight(element)) / 2.0F;
        drawHudMock(matrix, mockX, mockY, mockW, element, alpha * fade);
    }

    private float hudMockHeight(int element) {
        return switch (element) {
            case 0 -> 114.0F * hudMockScale();
            case 1, 2 -> 94.0F * hudMockScale();
            default -> 92.0F * hudMockScale();
        };
    }

private float hudMockScale() {
        boolean system = HudConfig.hudStyle == HudConfig.hudSystem;
        float factor = MinecraftClient.getInstance().getWindow().getScaleFactor();
        return size / (system ? Math.max(1.0F, factor) : 1.0F);
    }

    private void drawHudMock(Matrix4f matrix, float x, float y, float width, int element,
        float a) {
        if (a <= 0.01F) {
            return;
        }

        boolean system = HudConfig.hudStyle == HudConfig.hudSystem;
        String[] titles = {"Кейбинды", "Эффекты", "Кулдауны", "Медиа"};
        char[] glyphs = {(char) 0xE387, (char) 0xE4DC, (char) 0xE1C6, (char) 0xE471};
        float headerH = system ? 32.0F * hudMockScale() : 0.0F;
        float gap = system ? 6.0F * hudMockScale() : 0.0F;
        float panelH = hudMockHeight(element) - headerH - gap;
        float panelY = y + headerH + gap;

        RenderUtil.drawRoundedRect(matrix, x, panelY, width, panelH, 12.0F * hudMockScale(),
            Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * a)));
        Ui.border(matrix, x, panelY, width, panelH, 12.0F * hudMockScale(), a * 0.45F);

        if (system) {
            String title = titles[element];
            float textW = Ui.width(textFont, title, 14.0F * hudMockScale());
            float chipW = 8.0F * hudMockScale() + 20.0F * hudMockScale() + 6.0F * hudMockScale() + textW + 8.0F * hudMockScale();
            float chipX = x + (width - chipW) / 2.0F;

            RenderUtil.drawRoundedRect(matrix, chipX, y, chipW, headerH, 12.0F * hudMockScale(),
                Ui.withAlpha(Theme.hudSurface(), Math.round(188.0F * a)));
            Ui.border(matrix, chipX, y, chipW, headerH, 12.0F * hudMockScale(), a * 0.45F);
            RenderUtil.drawRoundedRect(matrix, chipX + 8.0F * hudMockScale(), y + 6.0F * hudMockScale(), 20.0F * hudMockScale(),
                20.0F * hudMockScale(), 6.0F * hudMockScale(), Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            Ui.glyph(matrix, iconFont, glyph(glyphs[element]), chipX + 18.0F * hudMockScale(),
                y + 16.0F * hudMockScale(), 14.0F * hudMockScale(), Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
            Ui.text(matrix, textFont, title, chipX + 34.0F * hudMockScale(),
                Ui.textTop(textFont, y + 16.0F * hudMockScale(), 14.0F * hudMockScale()), 14.0F * hudMockScale(),
                Ui.withAlpha(Theme.hudText(), Math.round(240.0F * a)));
        } else {
            Ui.glyph(matrix, iconFont, glyph(glyphs[element]), x + width / 2.0F,
                panelY + 10.0F * hudMockScale(), 14.0F * hudMockScale(), Ui.withAlpha(Theme.accent(),
                    Math.round(160.0F * a)));
        }

        float rowTop = panelY + 8.0F * hudMockScale();
        float rowPitch = 20.0F * hudMockScale();

        switch (element) {
            case 0 -> {
                String[][] rows = {{"Аура", "R"}, {"Бег", "W"}, {"Полёт", "F"}};

                for (int i = 0; i < 3; i++) {
                    float centerY = rowTop + i * rowPitch + rowPitch / 2.0F;
                    Ui.text(matrix, textFont, rows[i][0], x + 8.0F * hudMockScale(),
                        Ui.textTop(textFont, centerY, 12.0F * hudMockScale()), 12.0F * hudMockScale(),
                        Ui.withAlpha(Theme.hudText(), opaque(a)));
                    float keyW = Ui.width(textFont, rows[i][1], 12.0F * hudMockScale()) + 10.0F * hudMockScale();
                    float keyX = x + width - 8.0F * hudMockScale() - keyW;
                    RenderUtil.drawRoundedRect(matrix, keyX, centerY - 7.0F * hudMockScale(), keyW,
                        14.0F * hudMockScale(), 4.0F * hudMockScale(), Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                    Ui.text(matrix, textFont, rows[i][1], keyX + 5.0F * hudMockScale(),
                        Ui.textTop(textFont, centerY, 12.0F * hudMockScale()), 12.0F * hudMockScale(),
                        Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
                }
            }
            case 1, 2 -> drawHudMockStatRows(matrix, x, rowTop, width, rowPitch, a,
                element == 1 ? 0x4C9CD4 : 0xD48F4C, element == 1 ? "0:47" : "2.3s",
                element == 1 ? new String[]{"Скорость II", "Сила"}
                    : new String[]{"Жемчуг Края", "Хорус"});
            default -> {
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * hudMockScale(), rowTop + 2.0F * hudMockScale(),
                    22.0F * hudMockScale(), 22.0F * hudMockScale(), 6.0F * hudMockScale(),
                    Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                Ui.glyph(matrix, iconFont, glyph(0xE474), x + 19.0F * hudMockScale(), rowTop + 13.0F * hudMockScale(),
                    12.0F * hudMockScale(), Ui.withAlpha(Theme.accent(), opaque(a)));
                Ui.text(matrix, textFont, "Название трека", x + 36.0F * hudMockScale(),
                    Ui.textTop(textFont, rowTop + 9.0F * hudMockScale(), 12.0F * hudMockScale()), 12.0F * hudMockScale(),
                    Ui.withAlpha(Theme.hudText(), opaque(a)));
                Ui.text(matrix, textFont, "Исполнитель", x + 36.0F * hudMockScale(),
                    Ui.textTop(textFont, rowTop + 22.0F * hudMockScale(), 10.0F * hudMockScale()), 10.0F * hudMockScale(),
                    Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
                float barY = rowTop + 34.0F * hudMockScale();
                float barW = width - 16.0F * hudMockScale();
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * hudMockScale(), barY, barW, 3.0F * hudMockScale(),
                    1.5F * hudMockScale(), Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
                RenderUtil.drawRoundedRect(matrix, x + 8.0F * hudMockScale(), barY, barW * 0.45F,
                    3.0F * hudMockScale(), 1.5F * hudMockScale(), Ui.withAlpha(Theme.accent(), opaque(a)));
            }
        }
    }

    private void drawHudMockStatRows(Matrix4f matrix, float x, float rowTop, float width,
        float rowPitch, float a, int color, String time, String[] names) {
        for (int i = 0; i < 2; i++) {
            float centerY = rowTop + i * rowPitch + rowPitch / 2.0F;
            RenderUtil.drawRoundedRect(matrix, x + 8.0F * hudMockScale(), centerY - 12.0F * hudMockScale(),
                24.0F * hudMockScale(), 24.0F * hudMockScale(), 4.0F * hudMockScale(),
                Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            Ui.glyph(matrix, iconFont, glyph(i == 0 ? 0xE301 : 0xE1C6),
                x + 20.0F * hudMockScale(), centerY, 12.0F * hudMockScale(), Ui.withAlpha(color, opaque(a)));
            Ui.text(matrix, textFont, names[i], x + 34.0F * hudMockScale(),
                Ui.textTop(textFont, centerY, 12.0F * hudMockScale()), 12.0F * hudMockScale(),
                Ui.withAlpha(Theme.hudText(), opaque(a)));
            float barX = x + 34.0F * hudMockScale();
            float barEnd = x + width - 8.0F * hudMockScale();
            float barW = barEnd - barX;
            RenderUtil.drawRoundedRect(matrix, barX, centerY + 6.5F * hudMockScale(), barW, 1.5F * hudMockScale(),
                0.75F * hudMockScale(), Ui.withAlpha(Theme.hudKeyBg(), opaque(a)));
            float fraction = i == 0 ? 0.62F : 0.28F;
            RenderUtil.drawRoundedRect(matrix, barX, centerY + 6.5F * hudMockScale(), barW * fraction,
                1.5F * hudMockScale(), 0.75F * hudMockScale(), Ui.withAlpha(color, opaque(a)));
            Ui.text(matrix, textFont, time, barEnd
                - Ui.width(textFont, time, 12.0F * hudMockScale()),
                Ui.textTop(textFont, centerY, 12.0F * hudMockScale()), 12.0F * hudMockScale(),
                Ui.withAlpha(Theme.hudTextDim(), opaque(a)));
        }
    }

    private LayoutBox hudStyleCardBox(int index) {
        LayoutBox content = settingsContentBox();
        float gap = settingsGridGap * size;
        int count = HudConfig.hudStyleNames.length;
        float chipW = (content.w() - gap * (count - 1)) / count;
        return new LayoutBox(content.x() + index * (chipW + gap),
            content.y() - settingsScroll * size + 30.0F * size, chipW, 26.0F * size);
    }

    private LayoutBox hudPreviewBox() {
        LayoutBox content = settingsContentBox();
        return new LayoutBox(content.x(), content.y() - settingsScroll * size + 66.0F * size,
            content.w(), 150.0F * size);
    }

    private void drawSettingsScrollbar(Matrix4f matrix, LayoutBox panel, LayoutBox content,
        float alpha) {
        if (settingsMaxScroll > 0.0F) {
            float barX = panel.x() + panel.w() - 6.0F * size;
            float barY = content.y();
            float barH = content.h();
            float thumbH = Math.max(24.0F * size,
                barH * barH / Math.max(barH, (settingsContentHeight() * size)));
            float travel = Math.max(0.0F, barH - thumbH);
            float progress = settingsScroll / settingsMaxScroll;
            RenderUtil.drawRoundedRect(matrix, barX, barY, 3.0F * size, barH, 1.5F * size,
                Ui.withAlpha(Theme.scrollbarColor(), Math.round(90.0F * alpha)));
            RenderUtil.drawRoundedRect(matrix, barX, barY + travel * progress, 3.0F * size,
                thumbH, 1.5F * size, Ui.withAlpha(Theme.scrollbarColor(), opaque(alpha)));
        }
    }

    private void drawLibrarySettings(Matrix4f matrix, float alpha) {
        LayoutBox panel = settingsPanelBox();
        LayoutBox content = settingsContentBox();
        long now = System.nanoTime();
        float delta = lastLibraryAnimNanos == 0L ? 0.016F
            : Math.min(0.1F, (now - lastLibraryAnimNanos) / 1.0E9F);
        lastLibraryAnimNanos = now;

        if (TrackLibrary.status() == TrackLibrary.Status.loading
            || trackStatus.equals("поиск...")) {
            trackSpinner += delta * 4.5F;
        }

        RenderUtil.pushScissor(content.x() - 2.0F * size, content.y(),
            content.w() + 4.0F * size, content.h());

        drawTrackSearch(matrix, alpha);
        drawTrackControls(matrix, alpha);

        LayoutBox label = trackSectionLabel(0);

        if (trackResults.isEmpty() && TrackLibrary.favorites().isEmpty()) {
            String hint = "Найдите трек и нажмите на строку, чтобы включить";
            float hintSize = 8.0F * size;
            Ui.text(matrix, textFont, hint, content.x(),
                Ui.textTop(textFont, label.y() + (22.0F + 10.0F) * size, hintSize), hintSize,
                Ui.withAlpha(Theme.mutedColor(), Math.round(200.0F * alpha)));
        }

        if (!trackResults.isEmpty()) {
            drawTrackLabel(matrix, label, "Найдено", alpha);
            List<SoundCloud.Track> results = trackResults;

            for (int i = 0; i < results.size(); i++) {
                LayoutBox row = trackRowBox(0, i);

                if (!intersectsView(row, content)) {
                    continue;
                }

                drawTrackRow(matrix, row, results.get(i), alpha);
            }
        }

        List<SoundCloud.Track> favorites = TrackLibrary.favorites();

        if (!favorites.isEmpty()) {
            drawTrackLabel(matrix, trackSectionLabel(1), "Избранное", alpha);

            for (int i = 0; i < favorites.size(); i++) {
                LayoutBox row = trackRowBox(1, i);

                if (!intersectsView(row, content)) {
                    continue;
                }

                drawTrackRow(matrix, row, favorites.get(i), alpha);
            }
        }

        RenderUtil.popScissor();
        drawSettingsScrollbar(matrix, panel, content, alpha);
    }

    private void drawTrackSearch(Matrix4f matrix, float alpha) {
        LayoutBox box = trackSearchBox();
        boolean focused = focusType == focusTrack;

        if (focused) {
            RenderUtil.drawRoundedRect(matrix, box.x() - 2.0F * size, box.y() - 2.0F * size,
                box.w() + 4.0F * size, box.h() + 4.0F * size, 9.0F * size,
                Ui.withAlpha(Theme.accent(), Math.round(20.0F * alpha)));
        }

        if (focused) {
            Ui.ring(matrix, box.x(), box.y(), box.w(), box.h(), 7.0F * size,
                Theme.accent(), Math.round(90.0F * alpha));
        } else {
            Ui.border(matrix, box.x(), box.y(), box.w(), box.h(), 7.0F * size, alpha);
        }
        RenderUtil.drawRoundedRect(matrix, box.x(), box.y(), box.w(), box.h(), 7.0F * size,
            Ui.withAlpha(Theme.searchBackground(), opaque(alpha)));

        float centerY = box.y() + box.h() / 2.0F;
        Ui.glyph(matrix, iconFont, glyph(iconSearch), box.x() + 13.5F * size, centerY,
            11.0F * size, Ui.withAlpha(focused ? Theme.mutedColor() : Theme.searchIcon(),
                opaque(alpha)));

        boolean empty = trackQuery.isEmpty();
        String value = empty ? "Найти трек..." : fit(textFont, trackQuery, 9.5F * size,
            box.w() - 64.0F * size);
        int color = empty ? Theme.searchPlaceholder() : Theme.searchText();
        Ui.text(matrix, textFont, value, box.x() + 25.0F * size,
            Ui.textTop(textFont, centerY, 9.5F * size), 9.5F * size,
            Ui.withAlpha(color, opaque(alpha)));

        if (focused && blink()) {
            float caretX = empty ? box.x() + 25.0F * size
                : box.x() + 25.0F * size + Ui.width(textFont, value, 9.5F * size);
            RenderUtil.drawRoundedRect(matrix, caretX, centerY - 5.5F * size, size,
                11.0F * size, 0.0F, Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        if (!trackStatus.isEmpty()) {
            float textSize = 8.0F * size;
            float textW = Ui.width(textFont, trackStatus, textSize);
            int statusColor = trackError ? 0xFFFF8080 : Theme.mutedColor();
            Ui.text(matrix, textFont, trackStatus, box.x() + box.w() - textW - 10.0F * size,
                Ui.textTop(textFont, centerY, textSize), textSize,
                Ui.withAlpha(statusColor, opaque(alpha)));
        }
    }

    private void drawTrackControls(Matrix4f matrix, float alpha) {
        LayoutBox row = trackControlsBox();

        for (int i = 0; i < 2; i++) {
            LayoutBox chip = trackChipBox(i);
            boolean on = i == 0 ? TrackLibrary.repeat() : TrackLibrary.shuffle();
            boolean hovered = chip.contains(lastMouseX, lastMouseY);
            String label = i == 0 ? "Повтор" : "Рандом";
            int icon = i == 0 ? iconRepeat : iconShuffle;

            if (on) {
                Ui.ring(matrix, chip.x(), chip.y(), chip.w(), chip.h(), chip.h() / 2.0F,
                    Theme.accent(), Math.round(160.0F * alpha));
            } else {
                Ui.border(matrix, chip.x(), chip.y(), chip.w(), chip.h(), chip.h() / 2.0F, alpha);
            }
            RenderUtil.drawRoundedRect(matrix, chip.x(), chip.y(), chip.w(), chip.h(),
                chip.h() / 2.0F, Ui.withAlpha(on ? Ui.mix(Theme.cardDisabled(), Theme.accent(), 0.2F)
                    : hovered ? Theme.navHoverBackground() : Theme.cardDisabled(),
                    opaque(alpha)));

            float centerY = chip.y() + chip.h() / 2.0F;
            int tint = on ? Theme.accent() : hovered ? Theme.textColor() : Theme.mutedColor();
            Ui.glyph(matrix, iconFont, glyph(icon), chip.x() + 10.0F * size + 5.0F * size,
                centerY, 10.0F * size, Ui.withAlpha(tint, opaque(alpha)));
            Ui.text(matrix, textFont, label, chip.x() + chip.w() - Ui.width(textFont, label,
                8.0F * size) - 9.0F * size, Ui.textTop(textFont, centerY, 8.0F * size),
                8.0F * size, Ui.withAlpha(on ? Theme.accent() : tint, opaque(alpha)));
        }

        TrackLibrary.Status state = TrackLibrary.status();
        SoundCloud.Track current = TrackLibrary.current();

        for (int i = 2; i >= 0; i--) {
            LayoutBox button = trackTransportBox(i);
            boolean hovered = button.contains(lastMouseX, lastMouseY);
            boolean usable = i == 1 ? current != null
                : current != null && TrackLibrary.queueSize() > 0;
            int fill = usable && hovered ? Theme.navHoverBackground() : Theme.boxBackground();

            Ui.border(matrix, button.x(), button.y(), button.w(), button.h(), 5.0F * size, alpha);
            RenderUtil.drawRoundedRect(matrix, button.x(), button.y(), button.w(), button.h(),
                5.0F * size,
                Ui.withAlpha(fill, opaque(alpha)));

            float centerY = button.y() + button.h() / 2.0F;
            int tint = usable ? (hovered ? Theme.textColor() : Theme.mutedColor())
                : Ui.mix(Theme.mutedColor(), Theme.boxBackground(), 0.55F);
            int icon = switch (i) {
                case 0 -> iconSkipBack;
                case 1 -> state == TrackLibrary.Status.playing ? iconPause
                    : state == TrackLibrary.Status.loading ? iconLoader : iconPlay;
                default -> iconSkipNext;
            };

            if (i == 1 && state == TrackLibrary.Status.loading) {
                tint = Theme.accent();
            }

            Ui.glyph(matrix, iconFont, glyph(icon), button.x() + button.w() / 2.0F, centerY,
                11.0F * size, Ui.withAlpha(tint, opaque(alpha)));
        }
    }

    private void drawTrackLabel(Matrix4f matrix, LayoutBox label, String text, float alpha) {
        Ui.text(matrix, textFont, text, label.x(),
            Ui.textTop(textFont, label.y() + 4.0F * size, 8.5F * size), 8.5F * size,
            Ui.withAlpha(Theme.textColor(), Math.round(230.0F * alpha)));
    }

    private void drawTrackRow(Matrix4f matrix, LayoutBox row, SoundCloud.Track track,
        float alpha) {
        boolean hovered = row.contains(lastMouseX, lastMouseY);
        SoundCloud.Track current = TrackLibrary.current();
        boolean active = current != null && current.id() == track.id();
        boolean playing = active && TrackLibrary.status() == TrackLibrary.Status.playing;

        Ui.border(matrix, row.x(), row.y(), row.w(), row.h(), 5.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, row.x(), row.y(), row.w(), row.h(), 5.0F * size,
            Ui.withAlpha(hovered ? Theme.navHoverBackground() : Theme.cardDisabled(),
                opaque(alpha)));

        if (active) {
            RenderUtil.drawRoundedRect(matrix, row.x() + 2.0F * size, row.y() + 5.0F * size,
                2.0F * size, row.h() - 10.0F * size, size,
                Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float tile = row.h() - 6.0F * size;

        if (!TrackArt.draw(matrix, track, row.x() + 3.0F * size, row.y() + 3.0F * size,
            tile, 4.0F * size, opaque(alpha))) {
            RenderUtil.drawRoundedRect(matrix, row.x() + 3.0F * size, row.y() + 3.0F * size,
                tile, tile, 4.0F * size, Ui.withAlpha(Theme.accent(), Math.round(38.0F * alpha)));
            Ui.glyph(matrix, iconFont, glyph(playing ? iconPause : iconMusic),
                row.x() + 3.0F * size + tile / 2.0F, row.y() + row.h() / 2.0F, 9.0F * size,
                Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float titleSize = 8.5F * size;
        float authorSize = 7.0F * size;
        float titleTop = Ui.textTop(textFont, row.y() + row.h() * 0.40F, titleSize);
        float authorTop = Ui.textTop(textFont, row.y() + row.h() * 0.70F, authorSize);
        float textMax = row.w() - 66.0F * size;

        Ui.text(matrix, textFont, fit(textFont, track.title(), titleSize, textMax),
            row.x() + 26.0F * size, titleTop, titleSize,
            Ui.withAlpha(active ? Theme.accent() : Theme.textColor(), opaque(alpha)));
        Ui.text(matrix, textFont, fit(textFont, track.artist(), authorSize, textMax),
            row.x() + 26.0F * size, authorTop, authorSize,
            Ui.withAlpha(Theme.mutedColor(), Math.round(210.0F * alpha)));

        boolean loved = TrackLibrary.isFavorite(track);
        float heart = 13.0F * size;
        float heartX = row.x() + row.w() - heart - 8.0F * size;
        float heartY = row.y() + (row.h() - heart) / 2.0F;
        Ui.glyph(matrix, iconFont, glyph(iconHeart), heartX + heart / 2.0F,
            heartY + heart / 2.0F, 9.0F * size,
            Ui.withAlpha(loved ? Theme.accent()
                : hovered ? Theme.mutedColor() : Theme.cardBorder(), opaque(alpha)));
    }

    private LayoutBox trackSearchBox() {
        LayoutBox content = settingsContentBox();
        return new LayoutBox(content.x(), content.y() - settingsScroll * size, content.w(),
            26.0F * size);
    }

    private LayoutBox trackControlsBox() {
        LayoutBox box = trackSearchBox();
        return new LayoutBox(box.x(), box.y() + box.h() + 8.0F * size, box.w(), 22.0F * size);
    }

    private LayoutBox trackChipBox(int index) {
        LayoutBox row = trackControlsBox();
        float x = row.x();

        for (int i = 0; i < index; i++) {
            x += trackChipW(i) + 6.0F * size;
        }

        return new LayoutBox(x, row.y(), trackChipW(index), row.h());
    }

    private float trackChipW(int index) {
        String label = index == 0 ? "Повтор" : "Рандом";
        return 9.0F * size + 10.0F * size + 5.0F * size
            + Ui.width(textFont, label, 8.0F * size) + 9.0F * size;
    }

    private LayoutBox trackTransportBox(int index) {
        LayoutBox row = trackControlsBox();
        float button = 22.0F * size;
        float gap = 6.0F * size;
        float x = row.x() + row.w() - button - index * (button + gap);
        return new LayoutBox(x, row.y(), button, button);
    }

    private float trackLabelY(int section) {
        float y = trackControlsBox().y() + trackControlsBox().h() + 12.0F * size;

        if (section == 0) {
            return y;
        }

        int count = trackResults.size();
        y += (14.0F + count * 22.0F + Math.max(0, count - 1) * 4.0F + trackSectionSpacing())
            * size;
        return y;
    }

    private LayoutBox trackSectionLabel(int section) {
        LayoutBox content = settingsContentBox();
        return new LayoutBox(content.x(), trackLabelY(section), content.w(), 14.0F * size);
    }

    private LayoutBox trackRowBox(int section, int index) {
        return new LayoutBox(trackControlsBox().x(), trackLabelY(section) + 14.0F * size
            + index * 26.0F * size, settingsContentBox().w(), 22.0F * size);
    }

    private void runTrackSearch() {
        String query = trackQuery.strip();

        if (query.isEmpty()) {
            return;
        }

        trackStatus = "поиск...";
        trackError = false;
        SoundCloud.search(query, results -> {
            trackResults = results;
            trackStatus = results.isEmpty() ? "ничего не найдено" : "";
            trackError = results.isEmpty();
            settingsScrollTarget = 0.0F;
            settingsScroll = 0.0F;
        }, message -> {
            trackResults = List.of();
            trackStatus = message;
            trackError = true;
        });
    }

    private void drawCard(Matrix4f matrix, Region region) {
        Module module = (Module) region.owner;
        float hover = hover(module);
        int fill = module.enabled
            ? Ui.mix(Theme.cardBackground(), Theme.cardHover(), hover * 0.8F)
            : Ui.mix(Theme.cardDisabled(), Theme.cardHover(), hover * 0.6F);
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            8.0F * size, Ui.withAlpha(fill, opaque(region.alpha)));
        Ui.border(matrix, region.x, region.y, region.width, region.height, 8.0F * size,
            region.alpha);

        if (module.toggle > 0.01F) {
            RenderUtil.drawRoundedRect(matrix, region.x + 2.0F * size, region.y + 8.0F * size,
                2.0F * size, 14.0F * size, size,
                Ui.withAlpha(Theme.accent(), Math.round(210.0F * module.toggle * region.alpha)));
        }

        if (!module.settings.isEmpty() && module.expanded) {
            RenderUtil.drawRoundedRect(matrix, region.x + 10.0F * size, region.y + 28.0F * size,
                region.width - 20.0F * size, size, 0.0F,
                Ui.withAlpha(0xFFFFFF, Math.round(18.0F * region.alpha)));
        }
    }

    private void drawHead(Matrix4f matrix, Region region) {
        Module module = (Module) region.owner;
        float centerY = region.y + region.height / 2.0F;
        Ui.glyph(matrix, iconFont, module.icon, region.x + 6.0F * size, centerY, 12.5F * size,
            Ui.withAlpha(module.enabled ? Theme.accent() : Theme.iconDisabled(), opaque(region.alpha)));

        float bindWidth = bindWidth(module);
        float titleMax = Math.max(20.0F * size,
            region.width - (18.0F + 6.0F + bindWidth + 6.0F + toggleWidth) * size);
        String title = fit(textFont, module.name, 10.0F * size, titleMax);
        Ui.text(matrix, textFont, title, region.x + 18.0F * size,
            Ui.textTop(textFont, centerY, 10.0F * size), 10.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(region.alpha)));
    }

    private void drawBind(Matrix4f matrix, Region region) {
        Module module = (Module) region.owner;
        float centerY = region.y + region.height / 2.0F;
        boolean waiting = bindingModule == module;
        float hover = hover(module);
        String label = waiting ? "..." : bindLabel(module);
        boolean empty = module.bind == GLFW.GLFW_KEY_UNKNOWN;
        int color = Ui.mix(empty ? Theme.bindColor() : Theme.bindKey(), Theme.textColor(), hover);
        int fill = waiting ? Ui.mix(Theme.bindBackground(), Theme.accent(), 0.18F) : Theme.bindBackground();
        float height = 13.5F * size;

        RenderUtil.drawRoundedRect(matrix, region.x, centerY - height / 2.0F, region.width, height,
            4.0F * size, Ui.withAlpha(fill, opaque(region.alpha)));

        if (waiting) {
            Ui.ring(matrix, region.x, centerY - height / 2.0F, region.width, height,
                4.0F * size, Theme.accent(), Math.round(160.0F * region.alpha));
        } else {
            Ui.border(matrix, region.x, centerY - height / 2.0F, region.width, height,
                4.0F * size, region.alpha);
        }

        float textWidth = Ui.width(textFont, label, 7.5F * size);
        Ui.text(matrix, textFont, label, region.x + (region.width - textWidth) / 2.0F,
            Ui.textTop(textFont, centerY, 7.5F * size), 7.5F * size,
            Ui.withAlpha(waiting ? Theme.accent() : color, opaque(region.alpha)));
    }
    private void drawSwitch(Matrix4f matrix, Region region, float progress) {
        drawSwitch(matrix, region.x, region.y, region.width, region.height, progress, region.alpha);
    }

    private void drawSwitch(Matrix4f matrix, float x, float y, float width, float height,
        float progress, float alpha) {
        int track = Ui.mix(Theme.toggleRest(), Theme.accent(), progress);
        RenderUtil.drawRoundedRect(matrix, x, y, width, height, height / 2.0F,
            Ui.withAlpha(track, opaque(alpha)));

        float knob = height - 4.0F * size;
        float inset = 2.0F * size;
        float knobX = x + inset + (width - 2.0F * inset - knob) * clamp01(progress);
        int knobColor = Ui.mix(Theme.toggleKnobRest(), 0xFFFFFFFF, progress);
        RenderUtil.drawRoundedRect(matrix, knobX, y + inset, knob, knob, knob / 2.0F,
            Ui.withAlpha(knobColor, opaque(alpha)));
    }

    private void drawField(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        float centerY = region.y + region.height / 2.0F;
        Ui.text(matrix, textFont, setting.name, region.x,
            Ui.textTop(textFont, centerY, 9.5F * size), 9.5F * size,
            Ui.withAlpha(Theme.textColor(), opaque(region.alpha)));

        String value = fieldValue(setting);

        if (value != null) {
            float width = Ui.width(textFont, value, 8.5F * size);
            Ui.text(matrix, textFont, value, region.x + region.width - width,
                Ui.textTop(textFont, centerY, 8.5F * size), 8.5F * size,
                Ui.withAlpha(Theme.valueColor(), opaque(region.alpha)));
        }
    }

    private void drawSegment(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        int index = (Integer) region.data;
        String option = setting.options[index];
        boolean selected = setting.selected.contains(option);
        boolean hovered = pointer(region);
        int fill = selected ? Theme.accent() : hovered ? Theme.segmentHoverBackground() : Theme.segmentIdleBackground();

        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            4.5F * size, Ui.withAlpha(fill, opaque(region.alpha)));

        int color = selected ? 0xFF0C0D12 : hovered ? Theme.segmentHover() : Theme.segmentIdle();
        String label = fit(textFont, option, 7.5F * size, region.width - 6.0F * size);
        float width = Ui.width(textFont, label, 7.5F * size);
        Ui.text(matrix, textFont, label, region.x + (region.width - width) / 2.0F,
            Ui.textTop(textFont, region.y + region.height / 2.0F, 7.5F * size), 7.5F * size,
            Ui.withAlpha(color, opaque(region.alpha)));
    }

    private void drawSlider(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        float span = setting.max - setting.min;
        boolean range = setting.type == Setting.Type.RANGE;
        float lowFraction = span <= 0.0F ? 0.0F
            : clamp01(((range ? setting.low : setting.number) - setting.min) / span);
        float highFraction = range && span > 0.0F
            ? clamp01((setting.high - setting.min) / span) : lowFraction;
        float[] fractions = range ? new float[]{lowFraction, highFraction}
            : new float[]{lowFraction};
        float trackHeight = 3.0F * size;
        float trackY = region.y + (region.height - trackHeight) / 2.0F;
        float travel = region.width - 7.0F * size;

        RenderUtil.drawRoundedRect(matrix, region.x, trackY, region.width, trackHeight,
            trackHeight / 2.0F, Ui.withAlpha(Theme.trackRest(), opaque(region.alpha)));

        if (range) {
            if (highFraction > lowFraction) {
                RenderUtil.drawRoundedRect(matrix,
                    region.x + 3.5F * size + lowFraction * travel, trackY,
                    (highFraction - lowFraction) * travel, trackHeight, trackHeight / 2.0F,
                    Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
            }
        } else if (lowFraction > 0.005F) {
            RenderUtil.drawRoundedRect(matrix, region.x, trackY, region.width * lowFraction,
                trackHeight, trackHeight / 2.0F, Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }

        float scale = pointer(region) ? 1.2F : 1.0F;
        float centerY = trackY + trackHeight / 2.0F;

        for (float fraction : fractions) {
            float thumbX = region.x + 3.5F * size + fraction * travel;
            float halo = 10.0F * size * scale;

            RenderUtil.drawRoundedRect(matrix, thumbX - halo / 2.0F, centerY - halo / 2.0F, halo,
                halo, halo / 2.0F, Ui.withAlpha(Theme.accent(), Math.round(26.0F * region.alpha)));
            float thumb = 7.0F * size * scale;
            RenderUtil.drawRoundedRect(matrix, thumbX - thumb / 2.0F, centerY - thumb / 2.0F, thumb,
                thumb, thumb / 2.0F, Ui.withAlpha(0xF8F9FF, opaque(region.alpha)));
        }
    }

    private void drawCheck(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        float centerY = region.y + region.height / 2.0F;
        Ui.text(matrix, textFont, setting.name, region.x,
            Ui.textTop(textFont, centerY, 9.5F * size), 9.5F * size,
            Ui.withAlpha(Theme.textColor(), opaque(region.alpha)));
        drawSwitch(matrix, region.x + region.width - toggleWidth * size,
            region.y + (region.height - toggleHeight * size) / 2.0F, toggleWidth * size,
            toggleHeight * size, setting.anim, region.alpha);
    }

    private void drawBox(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        boolean focused = focusType == focusText && focusSetting == setting;

        if (focused) {
            RenderUtil.drawRoundedRect(matrix, region.x - 2.0F * size, region.y - 2.0F * size,
                region.width + 4.0F * size, region.height + 4.0F * size, 8.0F * size,
                Ui.withAlpha(Theme.accent(), Math.round(24.0F * region.alpha)));
        }

        if (focused) {
            Ui.ring(matrix, region.x, region.y, region.width, region.height, 6.0F * size,
                Theme.accent(), Math.round(90.0F * region.alpha));
        } else {
            Ui.border(matrix, region.x, region.y, region.width, region.height, 6.0F * size,
                region.alpha);
        }
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, Ui.withAlpha(Theme.boxBackground(), opaque(region.alpha)));

        boolean empty = setting.text.isEmpty();
        String value = empty ? setting.placeholder
            : fit(textFont, setting.text, 9.0F * size, region.width - 16.0F * size);
        int color = empty ? Theme.boxPlaceholder() : Theme.boxText();
        float textX = region.x + 8.0F * size;
        float centerY = region.y + region.height / 2.0F;
        Ui.text(matrix, textFont, value, textX, Ui.textTop(textFont, centerY, 9.0F * size),
            9.0F * size, Ui.withAlpha(color, opaque(region.alpha)));

        if (focused && blink()) {
            float caretX = empty ? textX : textX + Ui.width(textFont, value, 9.0F * size);
            RenderUtil.drawRoundedRect(matrix, caretX, centerY - 6.0F * size, size, 12.0F * size,
                0.0F, Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }
    }

    private void drawColorbox(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        int border = Ui.withAlpha(setting.color, Math.round(112.0F * region.alpha));
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            6.0F * size, border);
        RenderUtil.drawRoundedRect(matrix, region.x + size, region.y + size,
            region.width - 2.0F * size, region.height - 2.0F * size, 5.0F * size,
            Ui.withAlpha(Theme.boxBackground(), opaque(region.alpha)));
    }

    private void drawHex(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        boolean focused = focusType == focusHex && focusSetting == setting;
        String value = focused ? "#" + hexBuffer
            : String.format(Locale.ROOT, "#%06X", setting.color & 0xFFFFFF);
        float centerY = region.y + region.height / 2.0F;
        float textX = region.x;
        Ui.text(matrix, textFont, value, textX, Ui.textTop(textFont, centerY, 8.0F * size),
            8.0F * size, Ui.withAlpha(Theme.hexColor(), opaque(region.alpha)));

        if (focused && blink()) {
            float caretX = textX + Ui.width(textFont, value, 8.0F * size) + size;
            RenderUtil.drawRoundedRect(matrix, caretX, centerY - 5.0F * size, size, 10.0F * size,
                0.0F, Ui.withAlpha(Theme.accent(), opaque(region.alpha)));
        }
    }

    private void drawDot(Matrix4f matrix, Region region) {
        Setting setting = (Setting) region.owner;
        int color = (Integer) region.data;
        boolean chosen = (setting.color & 0xFFFFFF) == (color & 0xFFFFFF);
        float scale = pointer(region) ? 1.25F : 1.0F;
        float centerX = region.x + region.width / 2.0F;
        float centerY = region.y + region.height / 2.0F;

        if (chosen) {
            dot(matrix, centerX, centerY, 12.0F * scale, Theme.dotRingBack(), region.alpha);
            dot(matrix, centerX, centerY, 10.0F * scale, Theme.dotRing(), region.alpha);
        }

        dot(matrix, centerX, centerY, 8.0F * scale, dotBorder, region.alpha);
        dot(matrix, centerX, centerY, 6.0F * scale, color, region.alpha);
    }

    private void dot(Matrix4f matrix, float centerX, float centerY, float designSize, int color,
        float alpha) {
        float width = designSize * size;
        RenderUtil.drawRoundedRect(matrix, centerX - width / 2.0F, centerY - width / 2.0F, width,
            width, width / 2.0F, Ui.withAlpha(color, opaque(alpha)));
    }

    private void drawScrollbar(Matrix4f matrix, Region region) {
        RenderUtil.drawRoundedRect(matrix, region.x, region.y, region.width, region.height,
            region.width / 2.0F, Ui.withAlpha(Theme.scrollbarColor(), opaque(region.alpha)));
    }

    private void drawEmpty(Matrix4f matrix, Region region) {
        String value = "Ничего не найдено";
        float width = Ui.width(textFont, value, 11.0F * size);
        Ui.text(matrix, textFont, value, region.x + (region.width - width) / 2.0F,
            Ui.textTop(textFont, region.y + region.height / 2.0F, 11.0F * size), 11.0F * size,
            Ui.withAlpha(Theme.mutedColor(), opaque(region.alpha)));
    }

    private void update(int mouseX, int mouseY) {
        long now = System.nanoTime();
        float delta = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;

        openVelocity += ((closing ? 0.0F : 1.0F) - openProgress) * 90.0F * delta;
        openVelocity *= (float) Math.exp(-13.0F * delta);
        openProgress += openVelocity * delta;

        if (Math.abs((closing ? 0.0F : 1.0F) - openProgress) < 0.002F && Math.abs(openVelocity) < 0.01F) {
            openProgress = closing ? 0.0F : 1.0F;
            openVelocity = 0.0F;

            if (closing) {
                MinecraftClient.getInstance().setScreen(null);
                return;
            }
        }

        itemAnim = snapDamp(itemAnim, 0.0F, 4.0F, delta);
        settingsAnim = snapDamp(settingsAnim, settingsOpen ? 1.0F : 0.0F, 20.0F, delta);
        configsAnim = snapDamp(configsAnim, configsOpen ? 1.0F : 0.0F, 20.0F, delta);
        configResults();
        shareAnim = snapDamp(shareAnim, shareDialog ? 1.0F : 0.0F, 18.0F, delta);
        statusAnim = snapDamp(statusAnim, configsStatus.isBlank() ? 0.0F : 1.0F, 9.0F, delta);

        if (!configsStatus.isBlank()) {
            statusShown = configsStatus;
        }

        if (!configsOpen) {
            shareDialog = false;
        }

        float[] chipTargets = configChipTargets();
        boolean[] rowTargets = configRowTargets();

        for (int i = 0; i < chipHover.length; i++) {
            chipHover[i] += (chipTargets[i] - chipHover[i]) * Math.min(1.0F, delta * 13.0F);
        }

        for (int i = 0; i < rowHover.length && i < ConfigStore.entries.size(); i++) {
            rowHover[i] += ((rowTargets[i] ? 1.0F : 0.0F) - rowHover[i])
                * Math.min(1.0F, delta * 13.0F);
        }
        configsScrollTarget = clamp(configsScrollTarget, 0.0F, configsMaxScroll());
        configsScroll = snapDamp(configsScroll, configsScrollTarget, 12.0F, delta);
        settingsPageAnim = snapDamp(settingsPageAnim, 1.0F, 16.0F, delta);
        settingsMaxScroll = Math.max(0.0F,
            settingsContentHeight() - (settingsH - settingsHeader - 16.0F));
        settingsScrollTarget = clamp(settingsScrollTarget, 0.0F, settingsMaxScroll);
        settingsScroll = clamp(settingsScroll, 0.0F, settingsMaxScroll);
        settingsScroll = snapDamp(settingsScroll, settingsScrollTarget, 12.0F, delta);

        for (int i = 0; i < colScroll.length; i++) {
            colScroll[i] = snapDamp(colScroll[i], colScrollTarget[i], 12.0F, delta);
        }

        for (Module module : Modules.all) {
            module.toggle = snapDamp(module.toggle, module.enabled ? 1.0F : 0.0F, 20.0F, delta);
            module.expand = snapDamp(module.expand, module.expanded ? 1.0F : 0.0F, 14.0F, delta);

            for (Setting setting : module.settings) {
                if (!setting.isVisible()) {
                    continue;
                }

                if (setting.type == Setting.Type.CHECK) {
                    setting.anim = snapDamp(setting.anim, setting.checked ? 1.0F : 0.0F, 20.0F, delta);
                }
            }
        }

        Set<Object> hovered = new HashSet<>();

        for (Region region : regions) {
            if (region.hoverable && region.alpha > 0.01F
                && inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                hovered.add(region.owner);
            }
        }

        for (Object owner : owners) {
            float current = hovers.getOrDefault(owner, 0.0F);
            float target = hovered.contains(owner) ? 1.0F : 0.0F;
            hovers.put(owner, snapDamp(current, target, 16.0F, delta));
        }

        Module hint = null;

        for (Region region : regions) {
            if (region.type == RegionType.head && region.alpha > 0.01F
                && hovered.contains(region.owner)) {
                hint = (Module) region.owner;
                break;
            }
        }

        if (hint != null && hint != hintModule) {
            hintModule = hint;
            hintAlpha = 0.0F;
        }

        hintAlpha = snapDamp(hintAlpha, hint == null ? 0.0F : 1.0F, 14.0F, delta);
    }

    private void buildLayout() {
        regions.clear();
        owners.clear();

        size = (0.94F + 0.06F * openProgress) * Ui.scale;
        panelW = panelWidth();
        panelH = panelHeight();
        float halfW = panelW * size / 2.0F;
        float halfH = panelH * size / 2.0F;
        centerX = clamp(centerX, halfW, Math.max(halfW, width - halfW));
        centerY = clamp(centerY, halfH, Math.max(halfH, height - halfH));
        panelX = centerX - halfW;
        panelY = centerY - halfH + (1.0F - openProgress) * 14.0F;

        float alpha = easeOut(openProgress);
        add(-panelX / size, -panelY / size, RenderUtil.scaledWidth() / size,
            RenderUtil.scaledHeight() / size, RegionType.dim, null, null, alpha);
        add(0.0F, 0.0F, panelW, panelH, RegionType.panel, null, null, alpha);
        float[] topOff = GuiLayout.offsets(GuiLayout.Block.TOPBAR);
        boolean draggingBand = layoutBlock == GuiLayout.Block.TOPBAR;
        bandBottom = draggingBand ? bandBottom : topOff[1] >= 256.0F;
        bandY = draggingBand
            ? clamp(topOff[1], 0.0F, panelH - 1.0F - topbarHeight)
            : bandBottom ? panelH - 1.0F - topbarHeight : 0.0F;
        bandVisualBottom = bandY > (panelH - 1.0F - topbarHeight) / 2.0F;
        float bandTop = 1.0F + bandY;
        add(1.0F, bandTop, panelW - 2.0F, topbarHeight, RegionType.topbar, null, null, alpha);

        add(5.0F, bandTop + 5.0F, 30.0F, 30.0F, RegionType.brand, null, null, alpha);

        float iconTop = bandTop + 8.0F;
        float actionX = 46.0F + designWidth("Vexance", 10.5F) + 10.0F;
        add(actionX, iconTop, 24.0F, 24.0F, RegionType.style, null, null, alpha);
        add(actionX + 26.0F, iconTop, 24.0F, 24.0F, RegionType.right, rightOwners[0], 0, alpha);
        add(actionX + 52.0F, iconTop, 24.0F, 24.0F, RegionType.right, rightOwners[1], 1, alpha);
        float leftEnd = actionX + 52.0F + 24.0F;

        float closeX = panelW - 5.0F - 24.0F;
        float gearX = closeX - 26.0F;
        add(gearX, iconTop, 24.0F, 24.0F, RegionType.gear, null, null, alpha);
        add(closeX, iconTop, 24.0F, 24.0F, RegionType.close, null, null, alpha);

        int categoryCount = Modules.categories.size();
        float navStart = gearX - 6.0F - categoryCount * 26.0F + 2.0F;

        for (int i = 0; i < categoryCount; i++) {
            add(navStart + i * 26.0F, iconTop, 24.0F, 24.0F, RegionType.nav, navOwners[i], i,
                alpha);
        }

        float searchWidth = Math.min(searchMax, navStart - leftEnd - 16.0F);
        float searchX = clamp((panelW - searchWidth) / 2.0F, leftEnd + 8.0F,
            Math.max(leftEnd + 8.0F, navStart - searchWidth - 8.0F));
        add(searchX, iconTop, searchWidth, 24.0F, RegionType.search, null, null, alpha);

        collectLayoutBoxes();

        colsLeft = columnsPadding;
        float columnsRight = panelW - 1.0F - columnsPadding;

        if (bandBottom) {
            colsTop = 1.0F + columnsPadding;
            colsBottom = bandTop - columnsPadding - 1.0F;
        } else {
            colsTop = bandTop + topbarHeight + columnsPadding;
            colsBottom = panelH - 1.0F - columnsPadding;
        }
        settingsY = colsTop;
        settingsH = colsBottom - colsTop;
        float panelSpan = columnsRight - colsLeft;
        settingsW = Math.min(560.0F, panelSpan - 120.0F);
        settingsX = activeCategory == Modules.espCategory ? colsLeft
            : colsLeft + (panelSpan - settingsW) / 2.0F;
        colWidth = (columnsRight - colsLeft - columnGap * (columns - 1)) / columns;
        float cardWidth = colWidth;
        float viewport = colsBottom - colsTop;
        float contentAlpha = alpha * (1.0F - easeOut(Math.max(settingsAnim, configsAnim)));

        if (activeCategory == Modules.espCategory) {
            if (alpha > 0.01F) {
                float espCardW = (columnsRight - colsLeft - columnGap) * 0.46F;
                float previewX = colsLeft + espCardW + columnGap;
                float espHeight = cardHeight(Modules.esp);
                buildCard(Modules.esp, colsLeft, colsTop, espHeight, alpha, espCardW);
                buildCard(Modules.nametag, colsLeft, colsTop + espHeight + cardGap,
                    cardHeight(Modules.nametag), alpha, espCardW);
                add(previewX, colsTop, columnsRight - previewX, viewport, RegionType.preview,
                    null, null, alpha);
            }

            return;
        }

        List<Module> visible = Modules.visible(activeCategory, searchQuery);
        Arrays.fill(colContent, 0.0F);

        for (int i = 0; i < visible.size(); i++) {
            colContent[i % columns] += cardHeight(visible.get(i)) + cardGap;
        }

        for (int i = 0; i < columns; i++) {
            float content = Math.max(0.0F, colContent[i] - cardGap);
            colMaxScroll[i] = Math.max(0.0F, content - viewport);
            colScrollTarget[i] = clamp(colScrollTarget[i], 0.0F, colMaxScroll[i]);
            colScroll[i] = clamp(colScroll[i], 0.0F, colMaxScroll[i]);
        }

        if (visible.isEmpty() && contentAlpha > 0.01F) {
            float reveal = clamp01((1.0F - itemAnim) / 0.55F);
            add(colsLeft, colsTop, columnsRight - colsLeft, viewport, RegionType.empty, null, null,
                contentAlpha * reveal);
        }

        float[] offsets = new float[columns];
        Arrays.fill(offsets, 0.0F);

        for (int i = 0; i < visible.size(); i++) {
            Module module = visible.get(i);
            int column = i % columns;
            float x = colsLeft + column * (colWidth + columnGap);
            float height = cardHeight(module);
            float y = colsTop + offsets[column] - colScroll[column];
            offsets[column] += height + cardGap;
            float fade = edgeFade(y, height, colsTop, colsBottom, size);
            float reveal = clamp01((1.0F - itemAnim - column * 0.05F - i * 0.03F) / 0.55F);
            buildCard(module, x, y, height, contentAlpha * fade * reveal, cardWidth);
        }

        for (int i = 0; i < columns; i++) {
            if (colMaxScroll[i] <= 0.0F || contentAlpha <= 0.01F) {
                continue;
            }

            float content = colContent[i];
            float thumb = Math.max(24.0F, viewport * viewport / content);
            float travel = viewport - thumb;
            float progress = colMaxScroll[i] <= 0.0F ? 0.0F : colScroll[i] / colMaxScroll[i];
            float x = colsLeft + i * (colWidth + columnGap);
            add(x + colWidth - 3.0F, colsTop + travel * progress, 3.0F, thumb, RegionType.scrollbar,
                null, null, alpha);
        }
    }

    private void buildCard(Module module, float x, float y, float height, float alpha,
        float cardWidth) {
        add(x, y, cardWidth, height, RegionType.card, module, null, alpha);

        float contentX = x + 1.0F + cardPadding;
        float contentW = cardWidth - 2.0F - cardPadding * 2.0F;
        add(contentX, y + 1.0F + cardPadding, contentW, headHeight, RegionType.head, module, null,
            alpha);

        float toggleX = contentX + contentW - toggleWidth;
        add(toggleX, y + 1.0F + cardPadding + (headHeight - toggleHeight) / 2.0F, toggleWidth,
            toggleHeight, RegionType.toggle, module, null, alpha);

        float bindWidth = bindWidth(module);
        add(toggleX - 5.0F - bindWidth, y + 1.0F + cardPadding, bindWidth, headHeight,
            RegionType.bind, module, null, alpha);

        if (!module.expanded || module.settings.isEmpty()) {
            return;
        }

        float settingsTop = y + 1.0F + cardPadding + headHeight;
        float block = headGap;

        for (Setting setting : module.settings) {
            if (!setting.isVisible()) {
                continue;
            }

            block += setting.type == Setting.Type.CHECK ? checkGap : fieldGap;

            switch (setting.type) {
                case MODES -> {
                    add(contentX, settingsTop + block, contentW, labelHeight, RegionType.field,
                        setting, null, alpha);
                    block += labelHeight + labelGap;
                    float gap = 3.0F;
                    float buttonWidth = (contentW - gap * (setting.options.length - 1))
                        / setting.options.length;

                    for (int i = 0; i < setting.options.length; i++) {
                        add(contentX + i * (buttonWidth + gap), settingsTop + block, buttonWidth,
                            16.0F, RegionType.seg, setting, i, alpha);
                    }

                    block += 16.0F;
                }
                case SLIDER, RANGE -> {
                    add(contentX, settingsTop + block, contentW, labelHeight, RegionType.field,
                        setting, null, alpha);
                    block += labelHeight + labelGap;
                    add(contentX, settingsTop + block, contentW, 12.0F, RegionType.slider, setting,
                        null, alpha);
                    block += 12.0F;
                }
                case CHECK -> {
                    add(contentX, settingsTop + block, contentW, 12.0F, RegionType.check, setting,
                        null, alpha);
                    block += 12.0F;
                }
                case TEXT -> {
                    add(contentX, settingsTop + block, contentW, labelHeight, RegionType.field,
                        setting, null, alpha);
                    block += labelHeight + labelGap;
                    add(contentX, settingsTop + block, contentW, 22.0F, RegionType.box, setting,
                        null, alpha);
                    block += 22.0F;
                }
                case COLOR -> {
                    add(contentX, settingsTop + block, contentW, labelHeight, RegionType.field,
                        setting, null, alpha);
                    block += labelHeight + labelGap;
                    add(contentX, settingsTop + block, contentW, 22.0F, RegionType.colorbox,
                        setting, null, alpha);
                    float dotX = contentX + 7.0F;

                    for (int i = 0; i < colorPresets.length; i++) {
                        add(dotX + i * 12.0F - 1.0F, settingsTop + block + 6.0F, 10.0F, 10.0F,
                            RegionType.dot, setting, colorPresets[i], alpha);
                    }

                    add(contentX + contentW - 40.0F, settingsTop + block, 40.0F, 22.0F,
                        RegionType.hex, setting, null, alpha);
                    block += 22.0F;
                }
                case BIND -> {
                    add(contentX, settingsTop + block, contentW, labelHeight, RegionType.field,
                        setting, null, alpha);
                    block += labelHeight;
                }
            }
        }
    }

    private void collectLayoutBoxes() {
        layoutBoxes.clear();

        for (Region region : regions) {
            if (region.alpha <= 0.01F) {
                continue;
            }

            GuiLayout.Block block = blockOf(region.type);

            if (block == null) {
                continue;
            }

            float[] box = layoutBoxes.get(block);

            if (box == null) {
                layoutBoxes.put(block, new float[]{region.x, region.y,
                    region.x + region.width, region.y + region.height});
            } else {
                box[0] = Math.min(box[0], region.x);
                box[1] = Math.min(box[1], region.y);
                box[2] = Math.max(box[2], region.x + region.width);
                box[3] = Math.max(box[3], region.y + region.height);
            }
        }
    }

    private static GuiLayout.Block blockOf(RegionType type) {
        return type == RegionType.topbar ? GuiLayout.Block.TOPBAR : null;
    }

    private void centerBlock(GuiLayout.Block block) {
        if (block == GuiLayout.Block.TOPBAR) {
            GuiLayout.set(block, 0.0F, 0.0F);
            return;
        }

        float[] box = layoutBoxes.get(block);

        if (box == null) {
            return;
        }

        float[] off = GuiLayout.offsets(block);
        float unitWidth = (box[2] - box[0]) / size;
        float baseX = (box[0] - panelX) / size - off[0];
        float baseY = (box[1] - panelY) / size - off[1];
        GuiLayout.set(block, (panelW - unitWidth) / 2.0F - baseX, baseY);
    }

    private boolean layoutPress(double mouseX, double mouseY) {
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.type == RegionType.gear) {
                layoutMode = false;
                layoutBlock = null;
                GuiLayout.save();
                return true;
            }

            GuiLayout.Block block = blockOf(region.type);

            if (block != null) {
                layoutBlock = block;
                float[] off = GuiLayout.offsets(block);
                layoutGrabX = (float) mouseX;
                layoutGrabY = (float) mouseY;
                layoutGrabDx = off[0];

                if (block == GuiLayout.Block.TOPBAR) {
                    bandBottom = off[1] >= 256.0F;
                    layoutGrabDy = bandBottom ? panelH - 1.0F - topbarHeight : off[1];
                } else {
                    layoutGrabDy = off[1];
                }
            }

            return true;
        }

        return false;
    }

    private boolean layoutRightClick(double mouseX, double mouseY) {
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.type == RegionType.gear) {
                GuiLayout.resetAll();
                layoutBlock = null;
                return true;
            }

            GuiLayout.Block block = blockOf(region.type);

            if (block != null) {
                centerBlock(block);
            }

            return true;
        }

        return false;
    }

    private Region add(float x, float y, float width, float height, RegionType type, Object owner,
        Object data, float alpha) {
        Region region = new Region(type, owner, data);
        region.x = panelX + x * size;
        region.y = panelY + y * size;
        region.width = width * size;
        region.height = height * size;
        region.alpha = alpha;
        region.hoverable = owner != null && type.hoverable;
        regions.add(region);

        if (region.hoverable) {
            owners.add(owner);
        }

        return region;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) {
            return true;
        }

        if (click.button() == 1) {
            if (layoutMode && layoutRightClick(click.x(), click.y())) {
                return true;
            }

            return rightClick(click.x(), click.y());
        }

        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }

        if (layoutMode) {
            layoutPress(click.x(), click.y());
            return true;
        }

        if (configsAnim > 0.3F && configsClick(click.x(), click.y())) {
            return true;
        }

        if (settingsAnim > 0.3F && settingsClick(click.x(), click.y())) {
            return true;
        }

        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(click.x(), click.y(), region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (clickRegion(region, click.x(), click.y())) {
                return true;
            }
        }

        if (inside(click.x(), click.y(), panelX, panelY, panelW * size, panelH * size)) {
            unfocus();
            bindingModule = null;
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    private boolean rightClick(double mouseX, double mouseY) {
        if (configsOpen || configsAnim > 0.3F) {
            float x = panelX + settingsX * size;
            float y = panelY + settingsY * size;

            if (!inside(mouseX, mouseY, x, y, settingsW * size, settingsH * size)) {
                configsOpen = false;
            }

            return true;
        }

        if (settingsOpen || settingsAnim > 0.3F) {
            float x = panelX + settingsX * size;
            float y = panelY + settingsY * size;

            if (!inside(mouseX, mouseY, x, y, settingsW * size, settingsH * size)) {
                settingsOpen = false;
            }

            return true;
        }

        boolean hit = false;

        for (int i = regions.size() - 1; i >= 0; i--) {
            Region region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.type == RegionType.bind) {
                ((Module) region.owner).bind = GLFW.GLFW_KEY_UNKNOWN;
                hit = true;
            } else if (region.type == RegionType.head || region.type == RegionType.toggle
                || region.type == RegionType.card) {
                Module module = (Module) region.owner;

                if (!module.settings.isEmpty()) {
                    module.expanded = !module.expanded;
                    unfocus();
                    bindingModule = null;
                }

                hit = true;
            } else {
                hit = ownerModule(region.owner) != null;
            }

            break;
        }

        unfocus();
        bindingModule = null;
        return hit || inside(mouseX, mouseY, panelX, panelY, panelW * size, panelH * size);
    }

    private LayoutBox settingsPanelBox() {
        return new LayoutBox(panelX + settingsX * size, settingsTop(), settingsW * size,
            settingsDisplayHeight() * size);
    }

    private float settingsDisplayHeight() {
        return settingsPage == 0 ? Math.max(settingsH, settingsHeader + 302.0F) : settingsH;
    }

    private LayoutBox settingsRootBox() {
        LayoutBox panel = settingsPanelBox();
        return new LayoutBox(panel.x() + 16.0F * size,
            panel.y() + (settingsHeader + 14.0F) * size, panel.w() - 32.0F * size,
            58.0F * size);
    }

    private LayoutBox settingsThemeRowBox() {
        LayoutBox blurRow = settingsRootBox();
        return new LayoutBox(blurRow.x(), blurRow.y() + blurRow.h() + 10.0F * size,
            blurRow.w(), 44.0F * size);
    }

    private LayoutBox settingsTracksRowBox() {
        LayoutBox themeRow = settingsThemeRowBox();
        return new LayoutBox(themeRow.x(), themeRow.y() + themeRow.h() + 10.0F * size,
            themeRow.w(), 58.0F * size);
    }

    private LayoutBox settingsHudRowBox() {
        LayoutBox tracksRow = settingsTracksRowBox();
        return new LayoutBox(tracksRow.x(), tracksRow.y() + tracksRow.h() + 10.0F * size,
            tracksRow.w(), 58.0F * size);
    }

    private LayoutBox settingsThemeChipBox(int index) {
        LayoutBox row = settingsThemeRowBox();
        float chip = 26.0F * size;
        float chipGap = 6.0F * size;
        float chipsW = Theme.themeCount * chip + (Theme.themeCount - 1) * chipGap;
        float chipsX = row.x() + row.w() - chipsW - 14.0F * size;
        float chipsY = row.y() + (row.h() - chip) / 2.0F;
        return new LayoutBox(chipsX + index * (chip + chipGap), chipsY, chip, chip);
    }

    private LayoutBox settingsContentBox() {
        LayoutBox panel = settingsPanelBox();
        return new LayoutBox(panel.x() + 12.0F * size,
            panel.y() + (settingsHeader + 8.0F) * size, panel.w() - 24.0F * size,
            Math.max(0.0F, (settingsH - settingsHeader - 16.0F) * size));
    }

    private LayoutBox settingsCardBox(int index) {
        LayoutBox content = settingsContentBox();
        float gap = settingsGridGap * size;
        float cardH = settingsCardHeight * size;
        float cardW = (content.w() - gap * (settingsColumns - 1)) / settingsColumns;
        int column = index % settingsColumns;
        int row = index / settingsColumns;
        return new LayoutBox(content.x() + column * (cardW + gap),
            content.y() - settingsScroll * size + row * (cardH + gap), cardW, cardH);
    }

    private LayoutBox settingsSectionBox() {
        LayoutBox content = settingsContentBox();
        float cardH = settingsCardHeight * size;
        float gap = settingsGridGap * size;
        int rows = (shaderNames.length + settingsColumns - 1) / settingsColumns;
        float y = content.y() - settingsScroll * size + rows * cardH
            + (rows - 1) * gap + settingsSectionGap * size;
        return new LayoutBox(content.x(), y, content.w(), 14.0F * size);
    }

    private LayoutBox settingsSliderBox(int index) {
        LayoutBox content = settingsContentBox();
        LayoutBox section = settingsSectionBox();
        return new LayoutBox(content.x() + 2.0F * size,
            section.y() + (18.0F + index * settingsSliderHeight) * size,
            content.w() - 4.0F * size, 28.0F * size);
    }

    private static boolean fullyVisible(LayoutBox box, LayoutBox view) {
        return box.x() >= view.x() - 0.5F && box.y() >= view.y() - 0.5F
            && box.x() + box.w() <= view.x() + view.w() + 0.5F
            && box.y() + box.h() <= view.y() + view.h() + 0.5F;
    }

    private static boolean intersectsView(LayoutBox box, LayoutBox view) {
        return box.x() < view.x() + view.w() && box.x() + box.w() > view.x()
            && box.y() < view.y() + view.h() && box.y() + box.h() > view.y();
    }

    private static boolean visibleInPanel(LayoutBox box, LayoutBox panel, LayoutBox content) {
        return box.y() >= panel.y() - 0.5F
            && box.y() + box.h() >= content.y() + 0.5F
            && box.y() <= content.y() + content.h() - 0.5F;
    }

    private static boolean visibleInContent(LayoutBox box, LayoutBox content) {
        return box.x() + box.w() > content.x() + 0.5F
            && box.x() < content.x() + content.w() - 0.5F
            && box.y() + box.h() > content.y() + 0.5F
            && box.y() < content.y() + content.h() - 0.5F;
    }

    private void goSettingsPage(int page) {
        if (page == settingsPage) {
            return;
        }

        settingsPageFrom = settingsPage;
        settingsPage = page;
        settingsPageAnim = 0.0F;
    }

    private boolean settingsClick(double mouseX, double mouseY) {
        float x = panelX + settingsX * size;
        float top = settingsTop();
        float width = settingsW * size;
        float height = settingsDisplayHeight() * size;
        float backSize = 22.0F * size;
        float backX = x + 12.0F * size;
        float backY = top + (settingsHeader * size - backSize) / 2.0F;

        if (inside(mouseX, mouseY, backX, backY, backSize, backSize)) {
            if (settingsPage > 0) {
                goSettingsPage(0);
                settingsScroll = 0.0F;
                settingsScrollTarget = 0.0F;
            } else {
                settingsOpen = false;
            }

            return true;
        }

        if (settingsPage == 0) {
            for (int i = 0; i < Theme.themeCount; i++) {
                if (settingsThemeChipBox(i).contains(mouseX, mouseY)) {
                    Theme.select(i);
                    return true;
                }
            }

            if (settingsRootBox().contains(mouseX, mouseY)) {
                goSettingsPage(1);
                settingsScroll = 0.0F;
                settingsScrollTarget = 0.0F;
                return true;
            }

            if (settingsTracksRowBox().contains(mouseX, mouseY)) {
                goSettingsPage(2);
                settingsScroll = 0.0F;
                settingsScrollTarget = 0.0F;
                return true;
            }

            if (settingsHudRowBox().contains(mouseX, mouseY)) {
                goSettingsPage(3);
                settingsScroll = 0.0F;
                settingsScrollTarget = 0.0F;
                return true;
            }
        } else if (settingsPage == 1) {
            LayoutBox content = settingsContentBox();

            for (int i = 0; i < shaderNames.length; i++) {
                LayoutBox card = settingsCardBox(i);

                if (intersectsView(card, content) && card.contains(mouseX, mouseY)
                    && content.contains(mouseX, mouseY)) {
                    HudConfig.blurShader = i;
                    return true;
                }
            }

            for (int i = 0; i < 4; i++) {
                LayoutBox slider = settingsSliderBox(i);

                if (intersectsView(slider, content) && slider.contains(mouseX, mouseY)
                    && content.contains(mouseX, mouseY)) {
                    activeSettingsSlider = i;
                    applySettingsSlider(i, mouseX);
                    return true;
                }
            }
        } else if (settingsPage == 2) {
            if (trackSearchBox().contains(mouseX, mouseY)) {
                unfocus();
                focusType = focusTrack;
                return true;
            }

            for (int i = 0; i < 2; i++) {
                if (trackChipBox(i).contains(mouseX, mouseY)) {
                    if (i == 0) {
                        TrackLibrary.setRepeat(!TrackLibrary.repeat());
                    } else {
                        TrackLibrary.setShuffle(!TrackLibrary.shuffle());
                    }

                    unfocus();
                    return true;
                }
            }

            for (int i = 0; i < 3; i++) {
                if (!trackTransportBox(i).contains(mouseX, mouseY)
                    || (TrackLibrary.current() == null && i != 1)) {
                    continue;
                }

                if (i == 0) {
                    TrackLibrary.previous();
                } else if (i == 1) {
                    TrackLibrary.togglePause();
                } else {
                    TrackLibrary.next();
                }

                unfocus();
                return true;
            }

            for (int section = 0; section < 2; section++) {
                List<SoundCloud.Track> list = section == 0 ? trackResults
                    : TrackLibrary.favorites();

                for (int i = 0; i < list.size(); i++) {
                    LayoutBox row = trackRowBox(section, i);
                    LayoutBox content = settingsContentBox();

                    if (!intersectsView(row, content) || !row.contains(mouseX, mouseY)) {
                        continue;
                    }

                    unfocus();

                    float heart = 13.0F * size;
                    boolean overHeart = mouseX >= row.x() + row.w() - heart - 8.0F * size;

                    if (overHeart) {
                        TrackLibrary.toggleFavorite(list.get(i));
                        return true;
                    }

                    TrackLibrary.play(list.get(i), list);
                    return true;
                }
            }
        } else if (settingsPage == 3) {
            for (int i = 0; i < HudConfig.hudStyleNames.length; i++) {
                if (hudStyleCardBox(i).contains(mouseX, mouseY)) {
                    HudConfig.hudStyle = i;
                    return true;
                }
            }
        }

        if (!inside(mouseX, mouseY, x, top, width, height)) {
            settingsOpen = false;
            unfocus();

            return false;
        }

        return true;
    }

    private void applySettingsSlider(int slider, double mouseX) {
        LayoutBox box = settingsSliderBox(slider);
        float fraction = box.w() <= 0.0F ? 0.0F
            : clamp01((float) ((mouseX - box.x()) / box.w()));

        switch (slider) {
            case 0 -> HudConfig.blurStrength = fraction;
            case 1 -> HudConfig.blurSaturation = fraction;
            case 2 -> HudConfig.blurDarken = fraction;
            case 3 -> HudConfig.cornerSmoothing = fraction;
            default -> {
            }
        }
    }

    private static String settingsSliderName(int slider) {
        return switch (slider) {
            case 0 -> "Сила";
            case 1 -> "Насыщенность";
            case 2 -> "Затемнение";
            default -> "Скругление";
        };
    }

    private static float settingsSliderValue(int slider) {
        return switch (slider) {
            case 0 -> HudConfig.blurStrength;
            case 1 -> HudConfig.blurSaturation;
            case 2 -> HudConfig.blurDarken;
            default -> HudConfig.cornerSmoothing;
        };
    }

    private float settingsTop() {
        return panelY + settingsY * size + (1.0F - easeOut(settingsAnim)) * 12.0F * size;
    }

    private float configsTop() {
        return panelY + settingsY * size + (1.0F - easeOut(configsAnim)) * 12.0F * size;
    }

    private float configsDisplayHeight() {
        return Math.max(settingsH, settingsHeader + 200.0F);
    }

    private float settingsContentTop() {
        return settingsTop() + (settingsHeader + 8.0F) * size;
    }

    private float settingsViewport() {
        return Math.max(0.0F, (settingsH - settingsHeader - 16.0F) * size);
    }

    private float settingsContentHeight() {
        if (settingsPage == 2) {
            return trackContentHeight();
        }

        if (settingsPage == 3) {
            return 232.0F;
        }

        if (settingsPage != 1) {
            return 0.0F;
        }

        int rows = (shaderNames.length + settingsColumns - 1) / settingsColumns;
        float grid = rows * settingsCardHeight + (rows - 1) * settingsGridGap;
        return grid + settingsSectionGap + 18.0F + 4.0F * settingsSliderHeight + 8.0F;
    }

    private float trackContentHeight() {
        float trackRow = 22.0F;
        float trackGap = 4.0F;
        float used = 26.0F + 8.0F + 22.0F + 12.0F;
        int shown = trackResults.size();

        if (shown > 0) {
            used += 14.0F + shown * trackRow + Math.max(0, shown - 1) * trackGap;
        }

        List<SoundCloud.Track> favorites = TrackLibrary.favorites();

        if (!favorites.isEmpty()) {
            used += trackSectionSpacing() + 14.0F + favorites.size() * trackRow
                + Math.max(0, favorites.size() - 1) * trackGap;
        }

        return used + 10.0F;
    }

    private float trackSectionSpacing() {
        return trackResults.isEmpty() ? 2.0F : 10.0F;
    }

    private static Module ownerModule(Object owner) {
        if (owner instanceof Module module) {
            return module;
        }

        if (owner instanceof Setting setting) {
            for (Module module : Modules.all) {
                if (module.settings.contains(setting)) {
                    return module;
                }
            }
        }

        return null;
    }

    private boolean clickRegion(Region region, double mouseX, double mouseY) {
        switch (region.type) {
            case preview -> {
                return StevePreview.press((float) mouseX, (float) mouseY);
            }
            case gear -> {
                layoutMode = true;
                settingsOpen = false;
                configsOpen = false;
                unfocus();
                bindingModule = null;
                return true;
            }
            case topbar -> {
                draggingWindow = true;
                dragOffsetX = (float) mouseX - panelX;
                dragOffsetY = (float) mouseY - panelY;
                return true;
            }
            case nav -> {
                int index = (Integer) region.data;

                if (activeCategory != index) {
                    activeCategory = index;
                    searchQuery = "";
                    settingsOpen = false;
                    unfocus();
                    bindingModule = null;
                    Arrays.fill(colScrollTarget, 0.0F);
                    itemAnim = 1.0F;
                }

                return true;
            }
            case search -> {
                focusType = focusSearch;
                focusSetting = null;
                bindingModule = null;
                return true;
            }
            case right -> {
                int index = (Integer) region.data;

                if (index == 0) {
                    settingsOpen = !settingsOpen;

                    if (settingsOpen) {
                        settingsPage = 0;
                        settingsScroll = 0.0F;
                        settingsScrollTarget = 0.0F;
                    }

                    configsOpen = false;
                } else {
                    configsOpen = !configsOpen;

                    if (configsOpen) {
                        pickConfigsSelected();
                        importBuffer = "";
                        configsStatus = "";
                        unfocus();
                    }

                    settingsOpen = false;
                }

                return true;
            }
            case style -> {
                openModern();
                return true;
            }
            case close -> {
                close();
                return true;
            }
            case head, toggle -> {
                Module module = (Module) region.owner;
                module.enabled = !module.enabled;
                return true;
            }
            case bind -> {
                bindingModule = (Module) region.owner;
                unfocus();
                return true;
            }
            case seg -> {
                Setting setting = (Setting) region.owner;
                int index = (Integer) region.data;
                String option = setting.options[index];

                if (setting.single) {
                    setting.selected.clear();
                    setting.selected.add(option);
                } else if (!setting.selected.remove(option)) {
                    setting.selected.add(option);
                }

                return true;
            }
            case slider -> {
                activeSlider = (Setting) region.owner;
                activeRangeHigh = activeSlider.type == Setting.Type.RANGE
                    && isHighRangeHandle(region, mouseX);
                applySlider(region, mouseX);
                return true;
            }
            case check -> {
                Setting setting = (Setting) region.owner;
                setting.checked = !setting.checked;
                return true;
            }
            case box -> {
                focusType = focusText;
                focusSetting = (Setting) region.owner;
                bindingModule = null;
                return true;
            }
            case dot -> {
                Setting setting = (Setting) region.owner;
                setting.color = (Integer) region.data;
                return true;
            }
            case hex -> {
                Setting setting = (Setting) region.owner;
                focusType = focusHex;
                focusSetting = setting;
                hexBuffer = String.format(Locale.ROOT, "%06X", setting.color);
                bindingModule = null;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (StevePreview.dragging()) {
            StevePreview.drag((float) click.x(), (float) click.y());
            return true;
        }

        if (draggingWindow && click.button() == 0) {
            windowMove(click.x(), click.y());
            return true;
        }

        if (layoutBlock != null && click.button() == 0) {
            float dx = layoutGrabDx + (float) ((click.x() - layoutGrabX) / size);
            float dy = layoutGrabDy + (float) ((click.y() - layoutGrabY) / size);

            if (layoutBlock == GuiLayout.Block.TOPBAR) {
                boolean bottom = dy >= (panelH - 1.0F - topbarHeight) / 2.0F;
                GuiLayout.set(layoutBlock, 0.0F, bottom ? 512.0F : 0.0F);
                bandBottom = bottom;
            } else {
                GuiLayout.set(layoutBlock, Math.round(dx / gridStep) * gridStep,
                    Math.round(dy / gridStep) * gridStep);
            }

            return true;
        }

        if (activeSettingsSlider >= 0) {
            applySettingsSlider(activeSettingsSlider, click.x());
            return true;
        }

        if (activeSlider != null) {
            Region slider = sliderRegion(activeSlider);

            if (slider != null) {
                applySlider(slider, click.x());
            }

            return true;
        }

        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        draggingWindow = false;
        activeSlider = null;
        activeRangeHigh = false;
        activeSettingsSlider = -1;
        StevePreview.release();

        if (layoutBlock == GuiLayout.Block.TOPBAR) {
            float mid = (panelH - 1.0F - topbarHeight) / 2.0F;
            boolean bottom = GuiLayout.offsets(layoutBlock)[1] >= mid;
            GuiLayout.set(layoutBlock, 0.0F, bottom ? 512.0F : 0.0F);
            bandBottom = bottom;
        }

        if (layoutBlock != null) {
            layoutBlock = null;
            GuiLayout.save();
        }

        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!inside(mouseX, mouseY, panelX, panelY, panelW * size, panelH * size)) {
            return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
        }

        if (settingsOpen || settingsAnim > 0.3F) {
            if (settingsPage >= 1) {
                settingsScrollTarget = clamp(settingsScrollTarget
                    - (float) vertical * scrollStep, 0.0F, settingsMaxScroll);
            }

            return true;
        }

        if (configsOpen || configsAnim > 0.3F) {
            configsScrollTarget = clamp(configsScrollTarget
                - (float) vertical * scrollStep, 0.0F, configsMaxScroll());
            return true;
        }

        float designX = (float) ((mouseX - panelX) / size);
        float designY = (float) ((mouseY - panelY) / size);

        if (designY < colsTop || designY > colsBottom) {
            return true;
        }

        int column = (int) ((designX - colsLeft) / (colWidth + columnGap));

        if (column < 0 || column >= columns) {
            return true;
        }

        colScrollTarget[column] = clamp(colScrollTarget[column] - (float) vertical * scrollStep,
            0.0F, colMaxScroll[column]);
        return true;
    }

    private float configsX() {
        return panelX + settingsX * size;
    }

    private float configsListTop() {
        return configsTop() + (settingsHeader + 13.0F) * size;
    }

    private float configsActionsTop() {
        return configsTop() + (configsDisplayHeight() - 116.0F) * size;
    }

    private float configsContentHeight() {
        return ConfigStore.entries.size() * 52.0F * size + 4.0F * size;
    }

    private float configsMaxScroll() {
        return Math.max(0.0F,
            configsContentHeight() - (configsActionsTop() - 8.0F * size - configsListTop()));
    }

    private void drawConfigs(Matrix4f matrix) {
        float x = configsX();
        float top = configsTop();
        float width = settingsW * size;
        float height = configsDisplayHeight() * size;
        float alpha = easeOut(openProgress) * configsAnim;

        Ui.border(matrix, x, top, width, height, 9.0F * size, alpha);
        RenderUtil.drawRoundedRect(matrix, x, top, width, height, 9.0F * size,
            Ui.withAlpha(Theme.cardBackground(), opaque(alpha)));

        float header = settingsHeader * size;
        RenderUtil.drawRoundedRect(matrix, x + size, top + size, width - 2.0F * size, header,
            8.0F * size, Ui.withAlpha(Theme.topbarBackground(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, x + size, top + size + header - 8.0F * size,
            width - 2.0F * size, 8.0F * size, 0.0F,
            Ui.withAlpha(Theme.topbarBackground(), opaque(alpha)));
        RenderUtil.drawRoundedRect(matrix, x + size, top + header, width - 2.0F * size, size,
            0.0F, Ui.withAlpha(Theme.topbarBorder(), Math.round(180.0F * alpha)));

        String subtitle = "Свои и принятые по коду";

        if (statusAnim > 0.008F && !statusShown.isBlank()) {
            String statusText = fit(textFont, statusShown, 8.5F * size, width - 60.0F * size);
            float statusShift = (1.0F - statusAnim) * 3.0F * size;
            Ui.text(matrix, textFont, statusText, x + 44.0F * size,
                Ui.textTop(textFont, top + 31.0F * size + statusShift, 8.5F * size), 8.5F * size,
                Ui.withAlpha(Theme.accent(), Math.round(opaque(alpha) * statusAnim)));
        }

        if (statusAnim < 0.992F) {
            Ui.text(matrix, textFont, subtitle, x + 44.0F * size,
                Ui.textTop(textFont, top + 31.0F * size, 8.5F * size), 8.5F * size,
                Ui.withAlpha(Theme.mutedColor(),
                    Math.round(opaque(alpha) * (1.0F - statusAnim))));
        }

        float listTop = configsListTop();
        float listBottom = configsActionsTop() - 8.0F * size;
        float innerX = x + size;
        float innerW = width - 2.0F * size;
        float scroll = configsScroll;

        RenderUtil.pushScissor(innerX + 2.0F * size, listTop, innerW - 4.0F * size,
            Math.max(0.0F, listBottom - listTop));

        float rowX = x + 12.0F * size;
        float rowW = width - 24.0F * size;

        if (ConfigStore.entries.isEmpty()) {
            Ui.glyph(matrix, iconFont, glyph(iconFilePlus), rowX + 12.0F * size,
                listTop + 16.5F * size, 11.0F * size,
                Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));
            Ui.text(matrix, textFont, "Конфигов нет — «Сохранить» создаст первый",
                rowX + 26.0F * size,
                Ui.textTop(textFont, listTop + 12.0F * size, 9.0F * size), 9.0F * size,
                Ui.withAlpha(Theme.mutedColor(), opaque(alpha)));
        }

        for (int i = 0; i < ConfigStore.entries.size(); i++) {
            CloudConfigEntry entry = ConfigStore.entries.get(i);

            float reveal = clamp01(configsAnim * 2.4F - i * 0.3F);
            float revealEase = reveal * reveal * (3.0F - 2.0F * reveal);
            float rowAlpha = alpha * revealEase;
            float rowY = listTop - scroll + i * 52.0F * size + (1.0F - revealEase)
                * 7.0F * size;
            float rowH = 44.0F * size;
            boolean selected = entry == configsSelected;
            float hv = i < rowHover.length ? rowHover[i] : 0.0F;
            int fill = Ui.mix(Theme.cardDisabled(), Theme.navHoverBackground(), hv);

            RenderUtil.drawRoundedRect(matrix, rowX, rowY, rowW, rowH, 7.0F * size,
                Ui.withAlpha(fill, opaque(rowAlpha)));

            if (selected) {
                Ui.ring(matrix, rowX, rowY, rowW, rowH, 7.0F * size, Theme.accent(),
                    Math.round(150.0F * rowAlpha));
            } else {
                Ui.border(matrix, rowX, rowY, rowW, rowH, 7.0F * size, rowAlpha);
            }

            float iconSize = 28.0F * size;
            float iconX = rowX + 8.0F * size;
            float iconY = rowY + (rowH - iconSize) / 2.0F;
            RenderUtil.drawRoundedRect(matrix, iconX, iconY, iconSize, iconSize, 7.0F * size,
                Ui.withAlpha(Theme.accent(), Math.round(40.0F * rowAlpha)));
            Ui.glyph(matrix, iconFont, glyph(iconConfigs), iconX + iconSize / 2.0F,
                iconY + iconSize / 2.0F, 13.0F * size,
                Ui.withAlpha(Theme.accent(), opaque(rowAlpha)));

            int textAlpha = opaque(rowAlpha);
            Ui.text(matrix, textFont, fit(textFont, entry.name, 11.0F * size,
                rowW - 112.0F * size), rowX + 44.0F * size,
                Ui.textTop(textFont, rowY + 12.0F * size, 11.0F * size), 11.0F * size,
                Ui.withAlpha(Theme.textColor(), textAlpha));

            String sub = entry.locked ? "Принят по коду"
                : entry.code.isBlank() ? "Не шарился" : entry.code;
            Ui.text(matrix, textFont, sub, rowX + 44.0F * size,
                Ui.textTop(textFont, rowY + 27.0F * size, 8.0F * size), 8.0F * size,
                Ui.withAlpha(Theme.mutedColor(), textAlpha));

            if (entry.locked) {
                Ui.glyph(matrix, iconFont, glyph(iconLock), rowX + rowW - 44.0F * size,
                    rowY + rowH / 2.0F, 12.0F * size,
                    Ui.withAlpha(Theme.mutedColor(), textAlpha));
            }

            if (entry.sealed && !entry.locked) {
                Ui.glyph(matrix, iconFont, glyph(iconConfigShieldCheck),
                    rowX + rowW - 64.0F * size,
                    rowY + rowH / 2.0F, 12.0F * size,
                    Ui.withAlpha(Theme.accent(), textAlpha));
            }

            if (entry.autoload || ConfigStore.autoload.equals(entry.name)) {
                Ui.glyph(matrix, iconFont, glyph(iconCheck), rowX + rowW - 24.0F * size,
                    rowY + rowH / 2.0F, 13.0F * size,
                    Ui.withAlpha(Theme.accent(), textAlpha));
            }
        }

        RenderUtil.popScissor();

        float contentX = x + 12.0F * size;
        float contentW = width - 24.0F * size;
        float row1 = configsActionsTop();
        float rowB = row1 + 26.0F * size;
        float row2 = rowB + 26.0F * size;
        float row3 = row2 + 26.0F * size;
        float chipW = (contentW - 12.0F * size) / 3.0F;
        float chipW2 = (contentW - 6.0F * size) / 2.0F;
        String[] labels = {"Загрузить", "Сохранить", "Авто", "Шерить", "Удалить"};
        int[] chipIcons = {iconConfigLoad, iconConfigSave, iconConfigAuto, iconConfigShare,
            iconConfigTrash};
        boolean[] enabledList = {
            configsSelected != null && !configsBusy,
            !configsBusy,
            configsSelected != null && !configsBusy,
            configsSelected != null && !configsSelected.locked && !configsBusy,
            configsSelected != null && !configsBusy,
        };

        for (int i = 0; i < labels.length; i++) {
            boolean active = i == 2 && configsSelected != null
                && ConfigStore.autoload.equals(configsSelected.name);
            boolean topRow = i < 3;
            float cx = topRow ? contentX + i * (chipW + 6.0F * size)
                : contentX + (i - 3) * (chipW2 + 6.0F * size);
            float cw = topRow ? chipW : chipW2;

            drawConfigChip(matrix, cx, topRow ? row1 : rowB, cw, labels[i], chipIcons[i],
                enabledList[i], alpha, active, chipHover[i]);
        }

        float importW = contentW - 104.0F * size;
        boolean importFocused = focusType == focusImport;
        RenderUtil.drawRoundedRect(matrix, contentX, row2, importW, 22.0F * size, 6.0F * size,
            Ui.withAlpha(Theme.searchBackground(), opaque(alpha)));
        boolean empty = importBuffer.isEmpty();
        String shown = empty ? "vexance-…" : fit(textFont, importBuffer, 9.0F * size,
            importW - 16.0F * size);
        Ui.text(matrix, textFont, shown, contentX + 9.0F * size,
            Ui.textTop(textFont, row2 + 11.0F * size, 9.0F * size), 9.0F * size,
            Ui.withAlpha(empty ? Theme.searchPlaceholder() : Theme.searchText(),
                opaque(alpha)));

        if (importFocused && blink()) {
            float caretX = empty ? contentX + 9.0F * size
                : contentX + 9.0F * size + Ui.width(textFont, shown, 9.0F * size);
            RenderUtil.drawRoundedRect(matrix, caretX, row2 + 5.0F * size, size,
                12.0F * size, 0.0F, Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        drawConfigChip(matrix, contentX + importW + 6.0F * size, row2, 98.0F * size,
            "Активировать", iconConfigLoad, !importBuffer.isBlank(), alpha, false,
            0.0F);

        boolean nameFocused = focusType == focusName;
        boolean nameEmpty = nameBuffer.isEmpty();
        RenderUtil.drawRoundedRect(matrix, contentX, row3, contentW, 22.0F * size, 6.0F * size,
            Ui.withAlpha(nameFocused ? Theme.searchBorder() : Theme.searchBackground(),
                opaque(alpha)));
        String nameShown = nameEmpty && !nameFocused
            ? "Название… Enter — сохранить"
            : fit(textFont, nameBuffer, 9.0F * size, contentW - 34.0F * size);
        Ui.glyph(matrix, iconFont, glyph(iconPen), contentX + 13.0F * size,
            row3 + 11.0F * size, 9.0F * size,
            Ui.withAlpha(nameFocused ? Theme.accent() : Theme.searchIcon(), opaque(alpha)));
        Ui.text(matrix, textFont, nameShown, contentX + 24.0F * size,
            Ui.textTop(textFont, row3 + 11.0F * size, 9.0F * size), 9.0F * size,
            Ui.withAlpha(nameEmpty && !nameFocused
                ? Theme.searchPlaceholder() : Theme.searchText(), opaque(alpha)));

        if (nameFocused && blink() && !nameBuffer.isEmpty()) {
            float caretX = contentX + 24.0F * size
                + Ui.width(textFont, nameBuffer, 9.0F * size);
            RenderUtil.drawRoundedRect(matrix, caretX, row3 + 5.0F * size, size,
                12.0F * size, 0.0F, Ui.withAlpha(Theme.accent(), opaque(alpha)));
        }

        float backSize = 22.0F * size;
        float backX = x + 12.0F * size;
        float backY = top + (settingsHeader * size - backSize) / 2.0F;
        boolean backHover = inside(lastMouseX, lastMouseY, backX, backY, backSize, backSize);

        if (backHover) {
            RenderUtil.drawRoundedRect(matrix, backX, backY, backSize, backSize, 6.0F * size,
                Ui.withAlpha(Theme.navHoverBackground(), opaque(alpha)));
        }

        Ui.glyph(matrix, iconFont, glyph(iconChevronLeft), backX + backSize / 2.0F,
            backY + backSize / 2.0F, 12.0F * size,
            Ui.withAlpha(backHover ? Theme.textColor() : Theme.mutedColor(), opaque(alpha)));

        Ui.text(matrix, textFont, "Конфиги", x + 44.0F * size,
            Ui.textTop(textFont, top + 17.0F * size, 12.0F * size), 12.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha)));

        if (shareAnim > 0.008F) {
            drawShareDialog(matrix, alpha);
        }
    }

    private float[] shareDialogBox() {
        float width = settingsW * size;
        float height = configsDisplayHeight() * size;
        float dw = Math.min(width - 48.0F * size, 262.0F * size);
        float dh = 148.0F * size;

        return new float[]{configsX() + (width - dw) / 2.0F,
            configsTop() + (height - dh) / 2.0F, dw, dh};
    }

    private void drawShareDialog(Matrix4f matrix, float alpha) {
        float[] box = shareDialogBox();
        float dx = box[0];
        float dy = box[1];
        float dw = box[2];
        float dh = box[3];
        float ease = shareAnim * shareAnim * (3.0F - 2.0F * shareAnim);
        float slide = (1.0F - ease) * 10.0F * size;

        dy += slide;

        RenderUtil.drawRoundedRect(matrix, configsX() - size, configsTop(),
            settingsW * size + 2.0F * size, configsDisplayHeight() * size + size,
            9.0F * size, Ui.withAlpha(Theme.dim(), Math.round(150.0F * alpha * ease)));

        int textAlpha = opaque(alpha * ease);

        Ui.border(matrix, dx, dy, dw, dh, 9.0F * size, alpha * ease);
        RenderUtil.drawRoundedRect(matrix, dx, dy, dw, dh, 9.0F * size,
            Ui.withAlpha(Theme.panelBackground(), opaque(alpha * ease)));

        Ui.text(matrix, textFont, "Шерить конфиг", dx + 14.0F * size,
            Ui.textTop(textFont, dy + 16.0F * size, 12.0F * size), 12.0F * size,
            Ui.withAlpha(Theme.textColor(), textAlpha));

        String what = configsSelected == null ? ""
            : configsSelected.name + " · код уйдёт в облако";
        Ui.text(matrix, textFont, what, dx + 14.0F * size,
            Ui.textTop(textFont, dy + 32.0F * size, 8.5F * size), 8.5F * size,
            Ui.withAlpha(Theme.mutedColor(), textAlpha));

        Ui.glyph(matrix, iconFont, glyph(iconConfigShield), dx + 14.0F * size,
            dy + 58.0F * size, 13.0F * size,
            Ui.withAlpha(Theme.accent(), textAlpha));
        Ui.text(matrix, textFont, "Защитить — паста лежит шифром, без клиента",
            dx + 32.0F * size, Ui.textTop(textFont, dy + 52.0F * size, 9.0F * size),
            9.0F * size, Ui.withAlpha(Theme.textColor(), textAlpha));
        Ui.text(matrix, textFont, "настройки из неё не прочесть. Код — короткий.",
            dx + 32.0F * size, Ui.textTop(textFont, dy + 64.0F * size, 8.5F * size),
            8.5F * size, Ui.withAlpha(Theme.mutedColor(), textAlpha));

        if (configsSelected != null && !configsSelected.code.isBlank()) {
            Ui.text(matrix, textFont, "Уже шерился — код обновится", dx + 14.0F * size,
                Ui.textTop(textFont, dy + 82.0F * size, 8.0F * size), 8.0F * size,
                Ui.withAlpha(Theme.mutedColor(), Math.round(textAlpha * 0.85F)));
        }

        float btnW = (dw - 30.0F * size) / 2.0F;
        float btnY = dy + dh - 42.0F * size;
        float btnH = 30.0F * size;
        float btn1X = dx + 10.0F * size;
        float btn2X = dx + dw / 2.0F + 10.0F * size;

        RenderUtil.drawRoundedRect(matrix, btn1X, btnY, btnW, btnH, 7.0F * size,
            Ui.withAlpha(Theme.accent(), opaque(alpha * ease)));
        String b1 = "Защитить";
        float b1W = Ui.width(textFont, b1, 9.5F * size);
        float b1Group = 14.0F * size + 5.0F * size + b1W;
        Ui.glyph(matrix, iconFont, glyph(iconConfigShieldCheck), btn1X
            + (btnW - b1Group) / 2.0F + 7.0F * size, btnY + btnH / 2.0F, 11.0F * size,
            Ui.withAlpha(0xFF0C0D12, opaque(alpha * ease)));
        Ui.text(matrix, textFont, b1,
            btn1X + (btnW - b1Group) / 2.0F + 19.0F * size,
            Ui.textTop(textFont, btnY + btnH / 2.0F, 9.5F * size), 9.5F * size,
            Ui.withAlpha(0xFF0C0D12, opaque(alpha * ease)));

        int hover2 = inside(lastMouseX, lastMouseY, btn2X, btnY, btnW, btnH) ? 200 : 140;
        RenderUtil.drawRoundedRect(matrix, btn2X, btnY, btnW, btnH, 7.0F * size,
            Ui.withAlpha(Theme.navHoverBackground(), Math.round(hover2 * alpha * ease)));
        String b2 = "Просто шарить";
        float b2W = Ui.width(textFont, b2, 9.5F * size);
        float b2Group = 14.0F * size + 5.0F * size + b2W;
        Ui.glyph(matrix, iconFont, glyph(iconConfigShare), btn2X
            + (btnW - b2Group) / 2.0F + 7.0F * size, btnY + btnH / 2.0F, 11.0F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha * ease)));
        Ui.text(matrix, textFont, b2,
            btn2X + (btnW - b2Group) / 2.0F + 19.0F * size,
            Ui.textTop(textFont, btnY + btnH / 2.0F, 9.5F * size), 9.5F * size,
            Ui.withAlpha(Theme.textColor(), opaque(alpha * ease)));

        Ui.glyph(matrix, iconFont, glyph(iconClose), dx + dw - 22.0F * size,
            dy + 22.0F * size, 10.0F * size,
            Ui.withAlpha(Theme.mutedColor(), textAlpha));
    }

    private void drawConfigChip(Matrix4f matrix, float px, float py, float pw, String label,
        int icon, boolean enabled, float alpha, boolean active, float hover) {
        int chipA = enabled ? opaque(alpha) : Math.round(88.0F * alpha);
        int idleBackground = enabled ? Theme.navHoverBackground() : Theme.searchBackground();
        int background = active ? Theme.accent() : Ui.mix(Theme.searchBackground(),
            idleBackground, Math.min(1.0F, hover));
        RenderUtil.drawRoundedRect(matrix, px, py, pw, 22.0F * size, 6.0F * size,
            Ui.withAlpha(background, active ? opaque(alpha) : chipA));

        if (active) {
            RenderUtil.drawRoundedRect(matrix, px, py, pw, 22.0F * size, 6.0F * size,
                Ui.withAlpha(Theme.accent(), Math.round(60.0F * alpha)));
        }

        String shown = fit(textFont, label, 9.0F * size, pw - 36.0F * size);
        float textW = Ui.width(textFont, shown, 9.0F * size);
        float groupW = 12.0F * size + 5.0F * size + textW;
        float startX = px + (pw - groupW) / 2.0F;
        int tint = enabled ? (active ? 0xFF0C0D12 : Theme.textColor()) : Theme.mutedColor();

        Ui.glyph(matrix, iconFont, glyph(icon), startX + 6.0F * size, py + 11.0F * size,
            10.5F * size, Ui.withAlpha(tint, chipA));
        Ui.text(matrix, textFont, shown, startX + 17.0F * size,
            Ui.textTop(textFont, py + 11.0F * size, 9.0F * size), 9.0F * size,
            Ui.withAlpha(tint, chipA));
    }

    private float[] configChipTargets() {
        float x = configsX();
        float top = configsTop();
        float width = settingsW * size;
        float contentW = width - 24.0F * size;
        float chipW = (contentW - 12.0F * size) / 3.0F;
        float rowB = configsActionsTop() + 26.0F * size;
        float[] targets = new float[chipHover.length];

        if (configsOpen && lastMouseY >= configsActionsTop()
            && lastMouseY <= rowB + 22.0F * size) {
            for (int i = 0; i < targets.length; i++) {
                float cx = x + 12.0F * size + (i % 3) * (chipW + 6.0F * size);
                float cy = i < 3 ? configsActionsTop() : rowB;

                if (lastMouseX >= cx && lastMouseX <= cx + chipW
                    && lastMouseY >= cy && lastMouseY <= cy + 22.0F * size) {
                    targets[i] = 1.0F;
                }
            }
        }

        return targets;
    }

    private boolean[] configRowTargets() {
        boolean[] targets = new boolean[rowHover.length];
        float x = configsX();
        float top = configsTop();
        float width = settingsW * size;
        float rowX = x + 12.0F * size;
        float rowW = width - 24.0F * size;

        if (configsOpen && lastMouseY >= configsListTop()) {
            for (int i = 0; i < Math.min(ConfigStore.entries.size(), rowHover.length); i++) {
                float rowY = configsListTop() - configsScroll * size + i * 52.0F * size;
                targets[i] = lastMouseX >= rowX && lastMouseX <= rowX + rowW
                    && lastMouseY >= rowY && lastMouseY <= rowY + 44.0F * size;
            }
        }

        return targets;
    }

    private int configsRowHover() {
        if (ConfigStore.entries.isEmpty()) {
            return -1;
        }

        float localY = lastMouseY - configsListTop() + configsScroll * size;
        int index = (int) (localY / (52.0F * size));

        if (index < 0 || index >= ConfigStore.entries.size()) {
            return -1;
        }

        float rowTop = index * 52.0F * size;

        if (localY < rowTop || localY > rowTop + 44.0F * size) {
            return -1;
        }

        return index;
    }

    private boolean configsClick(double mouseX, double mouseY) {
        double localX = mouseX - configsX();
        float top = configsTop();
        float width = settingsW * size;

        if (mouseX < configsX() || mouseY < top
            || localX > width || mouseY > top + configsDisplayHeight() * size) {

            configsOpen = false;
            unfocus();
            return false;
        }

        if (configsBusy) {
            return true;
        }

        if (shareAnim > 0.25F) {
            float[] dialog = shareDialogBox();
            float dx = dialog[0];
            float dy = dialog[1];
            float dw = dialog[2];
            float dh = dialog[3];

            if (!inside(mouseX, mouseY, dx, dy, dw, dh)) {
                shareDialog = false;
                return true;
            }

            if (inside(mouseX, mouseY, dx + 10.0F * size, dy + dh - 42.0F * size,
                (dw - 30.0F * size) / 2.0F, 30.0F * size)) {
                runShare(true);
                return true;
            }

            if (inside(mouseX, mouseY, dx + dw / 2.0F + 10.0F * size, dy + dh - 42.0F * size,
                (dw - 30.0F * size) / 2.0F, 30.0F * size)) {
                runShare(false);
                return true;
            }

            if (inside(mouseX, mouseY, dx + dw - 36.0F * size, dy + 8.0F * size,
                28.0F * size, 28.0F * size)) {
                shareDialog = false;
                return true;
            }

            return true;
        }

        float backSize = 22.0F * size;

        if (mouseY >= configsTop() + (settingsHeader * size - backSize) / 2.0F
            && mouseY <= configsTop() + (settingsHeader * size + backSize) / 2.0F
            && inside(mouseX, mouseY, configsX() + 12.0F * size,
                configsTop() + (settingsHeader * size - backSize) / 2.0F,
                backSize, backSize)) {
            configsOpen = false;
            unfocus();
            return true;
        }

        float listTop = configsListTop();
        float listBottom = configsActionsTop() - 8.0F * size;

        if (mouseY >= listTop && mouseY < listBottom
            && !ConfigStore.entries.isEmpty()) {
            float localY = (float) (mouseY - listTop + configsScroll * size);
            int index = (int) (localY / (52.0F * size));

            if (index >= 0 && index < ConfigStore.entries.size()) {
                float rowTop = index * 52.0F * size;

                if (localY >= rowTop && localY <= rowTop + 44.0F * size) {
                    configsSelected = ConfigStore.entries.get(index);
                    configsStatus = "";
                    return true;
                }
            }
        }

        float contentX = configsX() + 12.0F * size;
        float contentW = width - 24.0F * size;
        float row1 = configsActionsTop();
        float rowB = row1 + 26.0F * size;
        float row2 = rowB + 26.0F * size;
        float row3 = row2 + 26.0F * size;
        float chipW = (contentW - 12.0F * size) / 3.0F;
        float chipW2 = (contentW - 6.0F * size) / 2.0F;

        if (mouseY >= row1 && mouseY <= rowB + 22.0F * size) {
            if (mouseY < rowB) {

                int chip = (int) ((mouseX - contentX) / (chipW + 6.0F * size));
                float chipLeft = contentX + chip * (chipW + 6.0F * size);

                if (chip >= 0 && chip < 3
                    && inside(mouseX, mouseY, chipLeft, row1, chipW, 22.0F * size)) {
                    runConfigAction(chip);
                    return true;
                }
            } else {

                int chip = 3 + (int) ((mouseX - contentX) / (chipW2 + 6.0F * size));
                float chipLeft = contentX + (chip - 3) * (chipW2 + 6.0F * size);

                if (chip >= 3 && chip < 5
                    && inside(mouseX, mouseY, chipLeft, rowB, chipW2, 22.0F * size)) {
                    runConfigAction(chip);
                    return true;
                }
            }
        }

        float importW = contentW - 104.0F * size;

        if (inside(mouseX, mouseY, contentX, row2, importW, 22.0F * size)) {
            focusType = focusImport;
            configsStatus = "";
            return true;
        }

        if (inside(mouseX, mouseY, contentX + importW + 6.0F * size, row2, 98.0F * size,
            22.0F * size)) {
            String code = importBuffer.trim();
            String full = code.startsWith("vexance-") ? code : "vexance-" + code;
            CloudConfigEntry existing = ConfigStore.byCode(full);

            if (importBuffer.isBlank()) {
                configsStatus = "Введи код друга: vexance-…";
                return true;
            }

            if (existing != null) {
                configsSelected = existing;
                configsStatus = "Такой код уже в списке";
                return true;
            }

            configsBusy = true;
            configsStatus = "Активирую...";
            Thread.ofVirtual().start(() -> {
                String payload = ConfigCloud.fetch(full);
                configResults.add(new String[]{"import", full,
                    payload == null ? "" : payload});
            });
            return true;
        }

        if (inside(mouseX, mouseY, contentX, row3, contentW, 22.0F * size)) {
            focusType = focusName;
            configsStatus = "";
            return true;
        }

        unfocus();
        return true;
    }

    private void runConfigAction(int chip) {
        switch (chip) {
            case 0 -> {
                if (configsSelected == null) {
                    configsStatus = "Выбери конфиг в списке";
                    return;
                }

                ConfigCodec.apply(configsSelected.payload);
                configsStatus = "Загружен: " + configsSelected.name;
            }
            case 1 -> {
                String wanted = nameBuffer.trim();

                if (configsSelected == null) {
                    configsSelected = ConfigStore.create(wanted.isEmpty()
                        ? "Конфиг" : wanted, ConfigCodec.dump());
                    configsStatus = "Создан: " + configsSelected.name;
                    nameBuffer = "";
                    return;
                }

                if (configsSelected.locked) {
                    configsStatus = "Чужой конфиг не редактируется";
                    return;
                }

                if (!wanted.isEmpty() && !wanted.equals(configsSelected.name)) {
                    String renamed = ConfigStore.unique(wanted);

                    if (ConfigStore.autoload.equals(configsSelected.name)) {
                        ConfigStore.autoload = renamed;
                    }

                    configsSelected.name = renamed;
                }

                configsSelected.payload = ConfigCodec.dump();
                ConfigStore.save();
                configsStatus = "Сохранён: " + configsSelected.name;
                nameBuffer = "";
            }
            case 2 -> {
                if (configsSelected == null) {
                    configsStatus = "Выбери конфиг в списке";
                    return;
                }

                if (ConfigStore.autoload.equals(configsSelected.name)) {
                    ConfigStore.autoload = "";
                    configsSelected.autoload = false;
                } else {
                    ConfigStore.autoload = configsSelected.name;

                    for (CloudConfigEntry entry : ConfigStore.entries) {
                        entry.autoload = entry == configsSelected;
                    }
                }

                ConfigStore.save();
                configsStatus = ConfigStore.autoload.isBlank()
                    ? "Автозагрузка снята" : "Автозагрузка: " + ConfigStore.autoload;
            }
            case 3 -> {
                if (configsSelected == null || configsSelected.locked) {
                    configsStatus = configsSelected == null ? "Выбери конфиг в списке"
                        : "Чужой конфиг не шарится";
                    return;
                }

                shareDialog = !configsBusy;
                configsStatus = "";
            }
            case 4 -> deleteConfigsSelected();
        }
    }

    private void runShare(boolean protect) {
        if (configsSelected == null || configsSelected.locked || configsBusy) {
            shareDialog = false;
            return;
        }

        shareDialog = false;
        configsSelected.sealed = protect;

        if (protect) {
            ConfigStore.save();
        }

        configsBusy = true;
        configsStatus = protect ? "Ложу в облако шифром..." : "Ложу в облако...";
        CloudConfigEntry sharing = configsSelected;
        Thread.ofVirtual().start(() -> {
            String upload = sharing.sealed
                ? ConfigCloud.seal(sharing.payload) : sharing.payload;
            String code = ConfigCloud.share(upload);
            configResults.add(new String[]{"share", sharing.name,
                code == null ? "" : code});
        });
    }

    private void deleteConfigsSelected() {
        if (configsSelected == null || configsBusy) {
            return;
        }

        ConfigStore.remove(configsSelected);
        configsStatus = "Удалён: " + configsSelected.name;
        configsSelected = null;
        pickConfigsSelected();
    }

    private void pickConfigsSelected() {
        configsSelected = ConfigStore.entries.isEmpty() ? null : ConfigStore.entries.get(0);
    }

    private void configResults() {
        String[] result;

        while ((result = configResults.poll()) != null) {
            configsBusy = false;

            if (result[0].equals("share")) {
                CloudConfigEntry entry = ConfigStore.byName(result[1]);

                if (entry == null) {
                    configsStatus = "Конфиг пропал";
                    continue;
                }

                if (result[2].isBlank()) {
                    configsStatus = "Облако не отвечает";
                } else {
                    entry.code = result[2];
                    ConfigStore.save();
                    configsStatus = entry.sealed ? "Защищённый код: " + entry.code
                        : "Код: " + entry.code;
                }
            } else {
                String code = result[1];

                if (result[2].isBlank()) {
                    configsStatus = "Код не найден или мёртв";
                } else {
                    configsSelected = ConfigStore.create("Импорт", result[2]);
                    configsSelected.code = code;
                    configsSelected.locked = true;
                    ConfigStore.save();
                    configsStatus = "Принят: " + configsSelected.name;
                }
            }
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (bindingModule != null) {
            int key = input.key();

            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
                bindingModule.bind = GLFW.GLFW_KEY_UNKNOWN;
            } else {
                bindingModule.bind = key;
                bindingModule.bindDown = true;
            }

            bindingModule = null;
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            closing = true;
            return true;
        }

        if (focusType != focusNone) {
            if (focusType == focusName && input.key() == GLFW.GLFW_KEY_ENTER) {
                unfocus();
                runConfigAction(1);
                return true;
            }

            if (focusType == focusTrack && input.key() == GLFW.GLFW_KEY_ENTER) {
                unfocus();
                runTrackSearch();
                return true;
            }

            if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_ENTER) {
                unfocus();
            } else if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                erase();
            } else if (input.key() == GLFW.GLFW_KEY_DELETE) {
                clearFocus();
            }

            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (layoutMode) {
                layoutMode = false;
                layoutBlock = null;
                GuiLayout.save();
                return true;
            }

            closing = true;
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (focusType == focusNone || !input.isValidChar()) {
            return super.charTyped(input);
        }

        int codepoint = input.codepoint();

        if (Character.isISOControl(codepoint)) {
            return true;
        }

        String character = new String(Character.toChars(codepoint));

        if (focusType == focusSearch) {
            if (searchQuery.length() < 40) {
                searchQuery += character;
            }

            return true;
        }

        if (focusType == focusTrack) {
            if (trackQuery.length() < 48) {
                trackQuery += character;
            }

            return true;
        }

        if (focusType == focusText) {
            if (focusSetting.text.length() < 48) {
                focusSetting.text += character;
            }

            return true;
        }

        if (focusType == focusHex && codepoint <= 0xFFFF) {
            char digit = Character.toUpperCase((char) codepoint);

            if (hexBuffer.length() < 6 && "0123456789ABCDEF".indexOf(digit) >= 0) {
                hexBuffer += digit;

                if (hexBuffer.length() == 6) {
                    focusSetting.color = Integer.parseInt(hexBuffer, 16);
                }
            }

            return true;
        }

        if (focusType == focusImport) {

            if ((Character.isLetterOrDigit(codepoint) || codepoint == '-' || codepoint == ':')
                && importBuffer.length() < 48) {
                importBuffer += character;
            }

            return true;
        }

        if (focusType == focusName) {

            if ((Character.isLetterOrDigit(codepoint) || codepoint == ' '
                || codepoint == '-' || codepoint == '_' || codepoint == '.')
                && nameBuffer.length() < 24) {
                nameBuffer += character;
            }

            return true;
        }

        return true;
    }

    private void unfocus() {
        focusType = focusNone;
        focusSetting = null;
    }

    private void erase() {
        if (focusType == focusTrack) {
            if (!trackQuery.isEmpty()) {
                trackQuery = trackQuery.substring(0, trackQuery.length() - 1);
            }

            return;
        }

        if (focusType == focusSearch) {
            if (!searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            }

            return;
        }

        if (focusType == focusText) {
            if (!focusSetting.text.isEmpty()) {
                focusSetting.text = focusSetting.text.substring(0, focusSetting.text.length() - 1);
            }

            return;
        }

        if (focusType == focusHex && !hexBuffer.isEmpty()) {
            hexBuffer = hexBuffer.substring(0, hexBuffer.length() - 1);
            return;
        }

        if (focusType == focusImport && !importBuffer.isEmpty()) {
            importBuffer = importBuffer.substring(0, importBuffer.length() - 1);
            return;
        }

        if (focusType == focusName && !nameBuffer.isEmpty()) {
            nameBuffer = nameBuffer.substring(0, nameBuffer.length() - 1);
        }
    }

    private void clearFocus() {
        if (focusType == focusSearch) {
            searchQuery = "";
        } else if (focusType == focusText) {
            focusSetting.text = "";
        } else if (focusType == focusHex) {
            hexBuffer = "";
        } else if (focusType == focusName) {
            nameBuffer = "";
        }
    }

    private void applySlider(Region region, double mouseX) {
        Setting setting = (Setting) region.owner;
        float span = setting.max - setting.min;

        if (span <= 0.0F || region.width <= 0.0F) {
            return;
        }

        float value = sliderValueAt(region, mouseX);

        if (setting.type == Setting.Type.RANGE) {
            boolean aligned = setting.low == setting.high;

            if (activeRangeHigh) {
                if (aligned && value < setting.low) {
                    setting.low = value;
                    setting.high = value;
                } else {
                    setting.high = clamp(value, setting.low, setting.max);
                }
            } else if (aligned && value > setting.high) {
                setting.low = value;
                setting.high = value;
            } else {
                setting.low = clamp(value, setting.min, setting.high);
            }

            setting.normalizeRange();
        } else {
            setting.number = value;
        }
    }

    private boolean isHighRangeHandle(Region region, double mouseX) {
        Setting setting = (Setting) region.owner;
        float value = sliderValueAt(region, mouseX);

        if (setting.low == setting.high) {
            return value >= setting.low;
        }

        return Math.abs(value - setting.high) < Math.abs(value - setting.low);
    }

    private float sliderValueAt(Region region, double mouseX) {
        Setting setting = (Setting) region.owner;
        float span = setting.max - setting.min;

        if (span <= 0.0F || region.width <= 0.0F) {
            return setting.min;
        }

        float fraction = clamp01((float) ((mouseX - region.x) / region.width));
        double raw = setting.min + fraction * span;
        double value = Math.round(raw / setting.step) * setting.step;
        return clamp((float) value, setting.min, setting.max);
    }

    private Region sliderRegion(Setting setting) {
        for (Region region : regions) {
            if (region.type == RegionType.slider && region.owner == setting) {
                return region;
            }
        }

        return null;
    }

    private void windowMove(double mouseX, double mouseY) {
        float nextCenterX = (float) mouseX - dragOffsetX + panelW * size / 2.0F;
        float nextCenterY = (float) mouseY - dragOffsetY + panelH * size / 2.0F;
        float halfW = panelW * size / 2.0F;
        float halfH = panelH * size / 2.0F;

        if (halfW * 2.0F < width) {
            centerX = clamp(nextCenterX, halfW, width - halfW);
        }

        if (halfH * 2.0F < height) {
            centerY = clamp(nextCenterY, halfH, height - halfH);
        }
    }

    private boolean loadFonts() {
        if (textFont == null) {
            textFont = Msdf.font("comfortaa");
            iconFont = Msdf.font("icons");
            logoFont = Msdf.font("logo");
        }

        return textFont != null && iconFont != null && logoFont != null;
    }

    private void place() {
        if (placed) {
            return;
        }

        if (openCategory >= 0) {
            activeCategory = openCategory;
            openCategory = -1;
        }

        if (openExpand != null) {
            openExpand.expanded = true;
            openExpand = null;
        }

        if (savedCenterX >= 0.0F && savedCenterY >= 0.0F) {
            centerX = savedCenterX;
            centerY = savedCenterY;
        } else {
            centerX = width / 2.0F;
            centerY = height / 2.0F;
        }

        placed = true;
    }

    private float panelWidth() {
        return Math.min(maxPanelWidth, Math.max(360.0F, (width - 30.0F) / Ui.scale));
    }

    private float panelHeight() {
        return Math.min(maxPanelHeight, Math.max(260.0F, (height - 20.0F) / Ui.scale));
    }

    private static float cardHeight(Module module) {
        float height = 1.0F + cardPadding + headHeight + cardPaddingBottom + 1.0F;

        if (!module.expanded) {
            return height;
        }

        return height + settingsBlock(module);
    }

    private static float settingsBlock(Module module) {
        if (module.settings.isEmpty()) {
            return 0.0F;
        }

        float block = headGap;

        for (Setting setting : module.settings) {
            if (!setting.isVisible()) {
                continue;
            }

            block += (setting.type == Setting.Type.CHECK ? checkGap : fieldGap)
                + settingHeight(setting);
        }

        return block;
    }

    private static float settingHeight(Setting setting) {
        return switch (setting.type) {
            case MODES -> labelHeight + labelGap + 16.0F;
            case SLIDER, RANGE -> labelHeight + labelGap + 12.0F;
            case TEXT, COLOR -> labelHeight + labelGap + 22.0F;
            case CHECK -> 12.0F;
            case BIND -> labelHeight;
        };
    }

    private float bindWidth(Module module) {
        return Math.max(22.0F, designWidth(bindLabel(module), 7.5F) + 8.0F);
    }

    private float designWidth(String value, float fontSize) {
        float current = Math.max(0.01F, size);
        return Ui.width(textFont, value, fontSize * current) / current;
    }

    private static String bindLabel(Module module) {
        if (module.bind == GLFW.GLFW_KEY_UNKNOWN) {
            return "NONE";
        }

        String name = InputUtil.fromKeyCode(new KeyInput(module.bind, 0, 0)).getLocalizedText().getString();
        return name.isEmpty() ? "KEY" : name;
    }

    private static String fieldValue(Setting setting) {
        return switch (setting.type) {
            case MODES -> setting.selected.size() + " / " + setting.options.length;
            case SLIDER -> formatNumber(setting) + (setting.unit == null ? "" : " " + setting.unit);
            case RANGE -> formatRange(setting);
            case BIND -> setting.bindLabel();
            default -> null;
        };
    }

    private static String formatNumber(Setting setting) {
        return formatValue(setting, setting.number);
    }

    private static String formatRange(Setting setting) {
        String unit = setting.unit == null ? "" : " " + setting.unit;
        return formatValue(setting, setting.low) + " – "
            + formatValue(setting, setting.high) + unit;
    }

    private static String formatValue(Setting setting, float value) {
        if (setting.step < 1.0F) {
            return String.format(Locale.ROOT, "%.1f", value);
        }

        return String.valueOf(Math.round(value));
    }

    private static String fit(MsdfFont font, String value, float size, float maxWidth) {
        if (maxWidth <= 0.0F || Ui.width(font, value, size) <= maxWidth) {
            return value;
        }

        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {
            String next = builder.toString() + value.charAt(i);

            if (Ui.width(font, next, size) > maxWidth) {
                break;
            }

            builder.append(value.charAt(i));
        }

        String truncated = builder.toString();
        String dotted = truncated + "...";
        return Ui.width(font, dotted, size) <= maxWidth ? dotted : truncated;
    }

    private float hover(Object owner) {
        return hovers.getOrDefault(owner, 0.0F);
    }

    private boolean pointer(Region region) {
        return inside(lastMouseX, lastMouseY, region.x, region.y, region.width, region.height);
    }

    private static String glyph(int codepoint) {
        return String.valueOf((char) codepoint);
    }

    private static int opaque(float alpha) {
        return Math.round(255.0F * alpha);
    }

    private static boolean blink() {
        return System.currentTimeMillis() / 480L % 2L == 0L;
    }

    private static float edgeFade(float top, float height, float viewTop, float viewBottom,
        float unit) {
        float fade = fadeLength * unit;
        return Math.min(clamp01((top + height - viewTop) / fade),
            clamp01((viewBottom - top) / fade));
    }

    private static boolean inside(double mouseX, double mouseY, float x, float y, float width,
        float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private static float snapDamp(float current, float target, float speed, float delta) {
        if (Math.abs(target - current) < 0.002F) {
            return target;
        }

        return target + (current - target) * (float) Math.exp(-speed * delta);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static float easeOut(float value) {
        float inverse = 1.0F - clamp01(value);
        return 1.0F - inverse * inverse * inverse;
    }

    private record LayoutBox(float x, float y, float w, float h) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        }
    }

    private enum RegionType {
        dim(false),
        panel(false),
        topbar(false),
        gear(false),
        brand(false),
        nav(true),
        search(false),
        right(true),
        style(true),
        close(true),
        preview(false),
        card(true),
        head(true),
        bind(true),
        toggle(true),
        field(false),
        seg(false),
        slider(false),
        check(false),
        box(false),
        colorbox(false),
        hex(false),
        dot(false),
        scrollbar(false),
        empty(false);

        private final boolean hoverable;

        RegionType(boolean hoverable) {
            this.hoverable = hoverable;
        }
    }

    private static final class Region {
        private final RegionType type;
        private final Object owner;
        private final Object data;
        private float x;
        private float y;
        private float width;
        private float height;
        private float alpha;
        private boolean hoverable;

        private Region(RegionType type, Object owner, Object data) {
            this.type = type;
            this.owner = owner;
            this.data = data;
        }
    }
}
