package wtf.vexance.ui.clickgui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import wtf.vexance.config.ClientInfo;
import wtf.vexance.config.HudConfig;
import wtf.vexance.configs.CloudConfigEntry;
import wtf.vexance.modules.Module;
import wtf.vexance.modules.Setting;
import wtf.vexance.render.Motion;
import wtf.vexance.render.RenderUtil;
import wtf.vexance.render.StevePreview;
import wtf.vexance.render.Theme;
import wtf.vexance.render.Ui;
import wtf.vexance.render.cosmetica.Cosmetica;
import wtf.vexance.render.hud.media.SoundCloud;
import wtf.vexance.render.msdf.Msdf;
import wtf.vexance.render.msdf.MsdfFont;
import wtf.vexance.sound.VexanceSounds;
import wtf.vexance.ui.Modules;
import wtf.vexance.ui.vanilla.MenuBackdrop;
import wtf.vexance.ui.clickgui.ClickGuiRegion.RegionType;
import wtf.vexance.ui.clickgui.old.ClickGuiScreenOld;
import wtf.vexance.ui.clickgui.layout.ModulesLayout;
import wtf.vexance.ui.clickgui.layout.SettingsLayout;
import wtf.vexance.ui.clickgui.layout.ConfigsLayout;
import wtf.vexance.ui.clickgui.layout.TracksLayout;
import wtf.vexance.ui.clickgui.layout.CosmeticsLayout;
import wtf.vexance.ui.clickgui.layout.DialogLayout;
import wtf.vexance.ui.clickgui.render.PanelRenderer;
import wtf.vexance.ui.clickgui.render.ModuleRenderer;
import wtf.vexance.ui.clickgui.render.ConfigsRenderer;
import wtf.vexance.ui.clickgui.render.TracksRenderer;
import wtf.vexance.ui.clickgui.render.CosmeticsRenderer;
import wtf.vexance.ui.clickgui.render.DialogRenderer;
import wtf.vexance.ui.clickgui.render.SettingsRenderer;
import wtf.vexance.ui.clickgui.settings.SettingsRootGui;
import wtf.vexance.ui.clickgui.settings.BlurGui;
import wtf.vexance.ui.clickgui.settings.ThemeGui;
import wtf.vexance.ui.clickgui.settings.HudGui;
import wtf.vexance.ui.clickgui.settings.FontsGui;
import wtf.vexance.ui.clickgui.settings.BaritoneGui;
import wtf.vexance.ui.clickgui.settings.IrcGui;
import wtf.vexance.ui.clickgui.elements.SliderElement;
import wtf.vexance.ui.clickgui.elements.ColorPickerElement;
import wtf.vexance.ui.clickgui.elements.ChipElement;
import wtf.vexance.ui.clickgui.elements.ScrollbarElement;
import wtf.vexance.ui.clickgui.elements.TextFieldElement;
import wtf.vexance.ui.clickgui.elements.BlockPickerElement;
import static wtf.vexance.ui.clickgui.ClickGuiStyle.*;

public class ClickGuiModernScreen extends Screen {
    public static int savedCategory;
    public static int savedPage;
    public static int savedSettingsTab;
    public static float savedCenterX = -1.0F;
    public static float savedCenterY = -1.0F;
    public static float[] savedScrolls = new float[5];

    public int activeCategory;
    public int page;
    public int settingsTab;
    public String searchQuery = "";

    public MsdfFont textFont;
    public MsdfFont titleFont;
    public MsdfFont iconFont;
    public MsdfFont logoFont;

    public float panelX;
    public float panelY;
    public float panelW;
    public float panelH;
    public float lastMouseX;
    public float lastMouseY;

    public float openProgress;
    public float openVelocity;
    public final Motion.Spring openSpring = new Motion.Spring();
    public float itemAnim = 1.0F;
    public float pageDir = 1.0F;
    public float crumbAnim;
    public float[] railX;
    public float[] topBtnX;
    public final Map<Setting, Float> sliderAnims = new HashMap<>();
    public final Map<Setting, float[]> rangeAnims = new HashMap<>();
    public final Map<Integer, Float> blurSliderAnims = new HashMap<>();
    public final Map<String, Float> chipAnims = new HashMap<>();
    public float frameDelta;
    public boolean closing;
    public long lastFrameNanos;

    public final float[] scrolls = new float[5];
    public final float[] scrollTargets = new float[5];
    public final float[] maxScrolls = new float[5];

    public float contentClipX;
    public float contentClipY;
    public float contentClipW;
    public float contentClipH;

    public Module bindingModule;
    public Setting bindingSetting;
    public int focusType;
    public Setting focusSetting;
    public String hexBuffer = "";

    public ClickGuiRegion heldSlider;
    public boolean heldRangeHigh;
    public ClickGuiRegion heldBlur;
    public Setting pickerSetting;
    public float pickerHue;
    public float pickerSat;
    public float pickerVal = 1.0F;
    public ClickGuiRegion heldPickerSv;
    public ClickGuiRegion heldPickerHue;
    public float pickerAnim;
    public float blockPickerAnim;

    public final Map<Object, Float> hovers = new HashMap<>();
    public final List<ClickGuiRegion> regions = new ArrayList<>();
    public final Object[] railOwners = new Object[Modules.categories.size()];
    public final Object gearOwner = new Object();
    public final Object configsOwner = new Object();
    public final Object musicOwner = new Object();
    public final Object cosmeticOwner = new Object();
    public volatile java.util.List<Cosmetica.Cosmetic> cosmeticResults = java.util.List.of();
    public String cosmeticQuery = "";
    public String cosmeticType = "";
    public String cosmeticStatus = "";
    public boolean cosmeticError;
    public float cosmeticSpinner;
    public final Set<String> cosmeticBusy = new HashSet<>();
    public final Object searchOwner = new Object();

    public volatile java.util.List<SoundCloud.Track> trackResults = java.util.List.of();
    public String trackQuery = "";
    public String trackStatus = "";
    public boolean trackError;
    public float trackSpinner;
    public boolean cosmeticLoaded;

    public CloudConfigEntry configsSelected;
    public String nameBuffer = "";
    public String themeNameBuffer = "";
    public String importBuffer = "";
    public String configsStatus = "";
    public boolean configsBusy;
    public boolean shareDialog;
    public float shareAnim;
    public final ConcurrentLinkedQueue<String[]> configResults = new ConcurrentLinkedQueue<>();

    public final ClickGuiStyle style;
    public final ClickGuiInput clickInput;
    public final ModulesLayout modulesLayout;
    public final SettingsLayout settingsLayout;
    public final ConfigsLayout configsLayout;
    public final TracksLayout tracksLayout;
    public final CosmeticsLayout cosmeticsLayout;
    public final DialogLayout dialogLayout;
    public final PanelRenderer panelRenderer;
    public final ModuleRenderer moduleRenderer;
    public final ConfigsRenderer configsRenderer;
    public final TracksRenderer tracksRenderer;
    public final CosmeticsRenderer cosmeticsRenderer;
    public final DialogRenderer dialogRenderer;
    public final SettingsRenderer settingsRenderer;
    public final SettingsRootGui settingsRootGui;
    public final BlurGui blurGui;
    public final ThemeGui themeGui;
    public final HudGui hudGui;
    public final FontsGui fontsGui;
    public final BaritoneGui baritoneGui;
    public final IrcGui ircGui;
    public final ColorPickerElement colorPicker;
    public final ChipElement chipElement;
    public final ScrollbarElement scrollbarElement;
    public final TextFieldElement textField;
    public final BlockPickerElement blockPicker;

    public ClickGuiModernScreen() {
        super(Text.literal(ClientInfo.clientName));
        style = new ClickGuiStyle(this);
        clickInput = new ClickGuiInput(this);
        modulesLayout = new ModulesLayout(this);
        settingsLayout = new SettingsLayout(this);
        configsLayout = new ConfigsLayout(this);
        tracksLayout = new TracksLayout(this);
        cosmeticsLayout = new CosmeticsLayout(this);
        dialogLayout = new DialogLayout(this);
        panelRenderer = new PanelRenderer(this);
        moduleRenderer = new ModuleRenderer(this);
        configsRenderer = new ConfigsRenderer(this);
        tracksRenderer = new TracksRenderer(this);
        cosmeticsRenderer = new CosmeticsRenderer(this);
        dialogRenderer = new DialogRenderer(this);
        settingsRenderer = new SettingsRenderer(this);
        settingsRootGui = new SettingsRootGui(this);
        blurGui = new BlurGui(this);
        themeGui = new ThemeGui(this);
        hudGui = new HudGui(this);
        fontsGui = new FontsGui(this);
        baritoneGui = new BaritoneGui(this);
        ircGui = new IrcGui(this);
        colorPicker = new ColorPickerElement(this);
        chipElement = new ChipElement(this);
        scrollbarElement = new ScrollbarElement(this);
        textField = new TextFieldElement(this);
        blockPicker = new BlockPickerElement(this);
        activeCategory = savedCategory;
        page = savedPage;
        settingsTab = savedSettingsTab;

        for (int i = 0; i < railOwners.length; i++) {
            railOwners[i] = new Object();
        }

    }

    @Override
    public void close() {
        beginClose();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    public void beginClose() {
        savedCategory = activeCategory;
        savedPage = page;
        savedSettingsTab = settingsTab;
        savedScrolls = new float[5];
        System.arraycopy(scrollTargets, 0, savedScrolls, 0, 4);
        bindingSetting = null;
        Theme.draftActive = false;
        closing = true;
        VexanceSounds.guiClose();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        if (!loadFonts()) {
            return;
        }

        place();
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        update();
        buildLayout();
        themeGui.syncDraft(MinecraftClient.getInstance());

        if (regions.isEmpty()) {
            return;
        }

        Matrix4f matrix = RenderUtil.projection();

        if (MinecraftClient.getInstance().world == null) {
            MenuBackdrop.drawCurrent(matrix, 1.0F);
            RenderUtil.flush();
        }

        RenderUtil.submit(() -> draw(matrix));
    }

    public void queueVanillaItems(GuiRenderState state) {
        DrawContext context = new DrawContext(MinecraftClient.getInstance(), state,
            Math.round(lastMouseX), Math.round(lastMouseY));
        Matrix3x2fStack matrices = context.getMatrices();

        for (ClickGuiRegion region : regions) {
            if (region.type != RegionType.blockrow
                || !(region.owner instanceof BlockPickerElement.BlockEntry entry)
                || entry.icon() == null) {
                continue;
            }

            matrices.pushMatrix();
            matrices.translate(region.x + 2.0F * size, region.y + 1.0F * size);
            matrices.scale(size, size);
            context.drawItemWithoutEntity(entry.icon(), 0, 0);
            matrices.popMatrix();
        }
    }

    public boolean loadFonts() {
        if (textFont == null) {
            textFont = Msdf.font("inter");
            titleFont = Msdf.font("inter-semibold");
            iconFont = Msdf.font("icons");
            logoFont = Msdf.font("logo");
        }

        return textFont != null && titleFont != null && iconFont != null && logoFont != null;
    }

    public void update() {
        long now = System.nanoTime();
        frameDelta = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = now;

        if (closing) {
            openProgress = openSpring.step(0.0F, 150.0F, 21.0F, frameDelta);
            openVelocity = openSpring.velocity;

            if (openProgress < 0.03F) {
                openProgress = 0.0F;
                MinecraftClient.getInstance().setScreen(null);
                return;
            }
        } else {
            openProgress = openSpring.step(1.0F, 170.0F, 19.0F, frameDelta);
            openVelocity = openSpring.velocity;
        }

        itemAnim = snapDamp(itemAnim, 0.0F, 3.4F, frameDelta);
        crumbAnim = snapDamp(crumbAnim, 0.0F, 9.0F, frameDelta);
        shareAnim = snapDamp(shareAnim, shareDialog ? 1.0F : 0.0F, 20.0F, frameDelta);
        pickerAnim = snapDamp(pickerAnim, pickerSetting == null ? 0.0F : 1.0F, 20.0F, frameDelta);
        blockPickerAnim = snapDamp(blockPickerAnim, blockPicker.open() ? 1.0F : 0.0F, 20.0F,
            frameDelta);
        blockPicker.update(frameDelta);

        for (int i = 0; i < scrolls.length; i++) {
            scrollTargets[i] = clamp(scrollTargets[i], 0.0F, maxScrolls[i]);
            scrolls[i] = Motion.damp(scrolls[i], scrollTargets[i], 14.0F, frameDelta);

            if (Math.abs(maxScrolls[i] - scrollTargets[i]) < 0.01F) {
                scrolls[i] = scrollTargets[i] = clamp(scrollTargets[i], 0.0F, maxScrolls[i]);
            }
        }

        for (Module module : Modules.all) {
            module.toggle = module.toggleSpring.step(module.enabled ? 1.0F : 0.0F,
                230.0F, 20.0F, frameDelta);
            module.expand = module.expandSpring.step(module.expanded ? 1.0F : 0.0F,
                195.0F, 21.0F, frameDelta);

            for (Setting setting : module.settings) {
                setting.anim = snapDamp(setting.anim, setting.checked ? 1.0F : 0.0F, 20.0F, frameDelta);
            }
        }

        if (heldSlider != null) {
            Setting heldSetting = (Setting) heldSlider.owner;

            if (heldSetting.type == Setting.Type.RANGE) {
                SliderElement.applySettingRange(heldSlider, lastMouseX, heldRangeHigh);
            } else {
                SliderElement.applySettingSlider(heldSlider, lastMouseX);
            }
        } else if (StevePreview.dragging()) {
            StevePreview.drag(lastMouseX, lastMouseY);
        }

        if (heldBlur != null) {
            SliderElement.applyBlurSlider(heldBlur, lastMouseX);
        }

        if (heldPickerSv != null) {
            colorPicker.applyPickerSv(heldPickerSv, lastMouseX, lastMouseY);
        } else if (heldPickerHue != null) {
            colorPicker.applyPickerHue(heldPickerHue, lastMouseX);
        }

        configsLayout.pollConfigs();
    }

    public void place() {
        size = (0.94F + 0.06F * openProgress) * Ui.scale;
        panelW = Math.min(designWidth, (RenderUtil.scaledWidth() - 40.0F) / size);
        panelH = Math.min(designHeight, (RenderUtil.scaledHeight() - 40.0F) / size);

        float halfW = panelW * size / 2.0F;
        float halfH = panelH * size / 2.0F;
        panelX = centerX() - halfW;
        panelY = centerY() - halfH + (1.0F - openProgress) * 14.0F;
    }

    public float centerX() {
        return savedCenterX < 0.0F ? RenderUtil.scaledWidth() / 2.0F
            : clamp(savedCenterX, panelW * size / 2.0F, Math.max(panelW * size / 2.0F,
            RenderUtil.scaledWidth() - panelW * size / 2.0F));
    }

    public float centerY() {
        return savedCenterY < 0.0F ? RenderUtil.scaledHeight() / 2.0F
            : clamp(savedCenterY, panelH * size / 2.0F, Math.max(panelH * size / 2.0F,
            RenderUtil.scaledHeight() - panelH * size / 2.0F));
    }

    public void buildLayout() {
        regions.clear();
        float alpha = easeOut(openProgress);

        style.add(-panelX / size, -panelY / size, RenderUtil.scaledWidth() / size,
            RenderUtil.scaledHeight() / size, RegionType.dim, null, null, alpha, false);
        style.add(0.0F, 0.0F, panelW, panelH, RegionType.panel, null, null, alpha, false);

        String railName = page == pageModules ? Modules.categories.get(activeCategory).name : "";
        float labelW = railName.isEmpty() ? 0.0F : style.dw(railName, 9.0F);
        float[] railTargets = new float[railOwners.length];
        float railCursor = 36.0F;

        for (int i = 0; i < railOwners.length; i++) {
            railTargets[i] = railCursor;
            railCursor += 24.0F;

            if (i == activeCategory && page == pageModules) {
                railCursor += labelW + 12.0F;
            }
        }

        if (railX == null || railX.length != railOwners.length) {
            railX = railTargets;
        }

        for (int i = 0; i < railOwners.length; i++) {
            railX[i] = Motion.damp(railX[i], railTargets[i], 14.0F, frameDelta);
            boolean pointer = page == pageModules && inside(lastMouseX, lastMouseY,
                panelX + px(railX[i]), panelY + py(17.0F), px(22.0F), px(22.0F));
            style.trackHover(railOwners[i], pointer);
            style.add(railX[i], 17.0F, 22.0F, 22.0F, RegionType.railnav, railOwners[i], i, alpha,
                false);
        }

        if (page == pageModules) {
            style.add(railX[activeCategory] + 26.0F, 17.0F, labelW + 10.0F, 22.0F,
                RegionType.raillabel, null, railName, alpha, false);
        }

        String[] topNames = {"Настройки", "Конфиги", "Музыка", "Косметика"};
        int[] topPages = {pageSettings, pageConfigs, pageTracks, pageCosmetics};
        Object[] topOwners = {gearOwner, configsOwner, musicOwner, cosmeticOwner};
        int[] topData = {0, 2, 3, 4};
        float[] topTargets = new float[4];
        float topCursor = searchX() - 34.0F;

        for (int i = 0; i < 4; i++) {
            topTargets[i] = topCursor;

            if (page == topPages[i]) {
                topCursor -= style.dw(topNames[i], 9.0F) + 10.0F;
            }

            topCursor -= 32.0F;
        }

        if (topBtnX == null) {
            topBtnX = topTargets;
        }

        for (int i = 0; i < 4; i++) {
            topBtnX[i] = Motion.damp(topBtnX[i], topTargets[i], 14.0F, frameDelta);
            style.add(topBtnX[i], 12.0F, 32.0F, 32.0F, RegionType.topbtn, topOwners[i],
                topData[i], alpha, false);
            style.trackHover(topOwners[i], style.pointerAt(topBtnX[i], 12.0F, 32.0F, 32.0F));

            if (page == topPages[i]) {
                float nameW = style.dw(topNames[i], 9.0F);
                style.add(topBtnX[i] - 8.0F - nameW, 17.0F, nameW + 6.0F, 22.0F,
                    RegionType.raillabel, null, topNames[i], alpha, false);
            }
        }

        style.add(searchX(), 14.0F, 130.0F, 28.0F, RegionType.search, searchOwner, null, alpha,
            false);

        float contentTopInset = 2.0F;
        contentClipX = panelX + colLeft * size;
        contentClipY = panelY + (topbarHeight + contentTopInset) * size;
        contentClipW = (contentRight - colLeft) * size;
        contentClipH = (panelH - topbarHeight - contentTopInset) * size;

        if (page == pageModules) {
            modulesLayout.buildModules(alpha);
        } else if (page == pageSettings) {
            settingsLayout.buildSettings(alpha);
        } else if (page == pageTracks) {
            tracksLayout.buildTracks(alpha);
        } else if (page == pageCosmetics) {
            cosmeticsLayout.buildCosmetics(alpha);
        } else {
            configsLayout.buildConfigs(alpha);
        }

        if (shareAnim > 0.01F) {
            dialogLayout.buildShareDialog(alpha);
        }

        if (pickerAnim > 0.01F) {
            dialogLayout.buildPicker(alpha);
        }

        if (blockPickerAnim > 0.01F) {
            dialogLayout.buildBlockPicker(alpha);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) {
            return true;
        }

        if (bindingSetting != null) {
            bindingSetting.code = -1 - click.button();
            bindingSetting = null;
            return true;
        }

        if (click.button() == 1) {
            return rightClick(click.x(), click.y());
        }

        if (click.button() == 2) {
            return middleClick(click.x(), click.y());
        }

        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }

        for (int i = regions.size() - 1; i >= 0; i--) {
            ClickGuiRegion region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(click.x(), click.y(), region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.clipped && !inside(click.x(), click.y(), contentClipX, contentClipY,
                contentClipW, contentClipH)) {
                continue;
            }

            if (clickInput.clickRegion(region, click.x(), click.y())) {
                return true;
            }
        }

        if (inside(click.x(), click.y(), panelX, panelY, panelW * size, panelH * size)) {
            textField.unfocus();
            bindingModule = null;
            return true;
        }

        textField.unfocus();
        return super.mouseClicked(click, doubled);
    }

    public boolean middleClick(double mouseX, double mouseY) {
        for (int i = regions.size() - 1; i >= 0; i--) {
            ClickGuiRegion region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.clipped && !inside(mouseX, mouseY, contentClipX, contentClipY,
                contentClipW, contentClipH)) {
                continue;
            }

            if (region.type == RegionType.card || region.type == RegionType.bindchip) {
                Module module = (Module) region.owner;
                bindingModule = bindingModule == module ? null : module;
                textField.unfocus();
                return true;
            }
        }

        return true;
    }

    public boolean rightClick(double mouseX, double mouseY) {
        for (int i = regions.size() - 1; i >= 0; i--) {
            ClickGuiRegion region = regions.get(i);

            if (region.alpha <= 0.01F
                || !inside(mouseX, mouseY, region.x, region.y, region.width, region.height)) {
                continue;
            }

            if (region.clipped && !inside(mouseX, mouseY, contentClipX, contentClipY,
                contentClipW, contentClipH)) {
                continue;
            }

            if (region.type == RegionType.bindchip) {
                Module module = (Module) region.owner;
                module.bind = GLFW.GLFW_KEY_UNKNOWN;
                bindingModule = null;
                return true;
            }

            if (region.type == RegionType.card) {
                Module module = (Module) region.owner;

                if (module.settings.isEmpty()) {
                    continue;
                }

                boolean wasExpanded = module.expanded;
                module.expanded = !wasExpanded;
                textField.unfocus();
                bindingModule = null;
                return true;
            }
        }

        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        heldSlider = null;
        heldRangeHigh = false;
        heldBlur = null;
        heldPickerSv = null;
        heldPickerHue = null;
        StevePreview.release();
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (closing || shareAnim > 0.25F || pickerAnim > 0.25F) {
            return true;
        }

        if (blockPicker.open()) {
            blockPicker.scrollList((float) vertical);
            return true;
        }

        int slot = scrollbarElement.scrollSlot(mouseX, mouseY);

        if (slot >= 0) {
            scrollTargets[slot] -= (float) vertical * 26.0F;
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (bindingSetting != null) {
            int key = input.key();
            bindingSetting.code = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE
                ? 0 : key;
            bindingSetting = null;
            return true;
        }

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

        if (pickerSetting != null && input.key() == GLFW.GLFW_KEY_ESCAPE) {
            colorPicker.closePicker();
            return true;
        }

        if (blockPicker.open() && input.key() == GLFW.GLFW_KEY_ESCAPE) {
            blockPicker.closePicker();
            return true;
        }

        if (focusType == focusBlockSearch && input.key() == GLFW.GLFW_KEY_ENTER) {
            textField.unfocus();
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            beginClose();
            return true;
        }

        if (focusType != focusNone) {
            if (focusType == focusName && input.key() == GLFW.GLFW_KEY_ENTER) {
                textField.unfocus();
                configsLayout.runConfigAction(1);
                return true;
            }

            if (focusType == focusThemeName && input.key() == GLFW.GLFW_KEY_ENTER) {
                themeGui.saveDraft();
                return true;
            }

            if (focusType == focusTrack && input.key() == GLFW.GLFW_KEY_ENTER) {
                tracksLayout.runTrackSearch();
                return true;
            }

            if (focusType == focusCosmetic && input.key() == GLFW.GLFW_KEY_ENTER) {
                cosmeticsLayout.runCosmeticSearch();
                return true;
            }

            if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_ENTER) {
                textField.unfocus();
            } else if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                textField.erase();
            } else if (input.key() == GLFW.GLFW_KEY_DELETE) {
                textField.clearFocus();
            }

            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            beginClose();
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (focusType == focusNone || !input.isValidChar()) {
            return super.charTyped(input);
        }

        return textField.type(input);
    }

    public void switchToOld() {
        savedCategory = activeCategory;
        savedPage = page;
        savedSettingsTab = settingsTab;
        savedScrolls = new float[5];
        System.arraycopy(scrollTargets, 0, savedScrolls, 0, 4);
        Theme.draftActive = false;
        HudConfig.guiStyle = 0;
        MinecraftClient.getInstance().setScreen(new ClickGuiScreenOld());
    }

    public void draw(Matrix4f matrix) {
        boolean clipping = false;

        for (ClickGuiRegion region : regions) {
            if (region.alpha <= 0.01F) {
                continue;
            }

            if (region.clipped && !overlaps(region.x, region.y, region.width, region.height,
                contentClipX, contentClipY, contentClipW, contentClipH)) {
                continue;
            }

            if (region.clipped && !clipping) {
                RenderUtil.pushScissor(contentClipX, contentClipY, contentClipW, contentClipH);
                clipping = true;
            } else if (!region.clipped && clipping) {
                RenderUtil.popScissor();
                clipping = false;
            }

            switch (region.type) {
                case dim -> panelRenderer.drawDim(matrix, region);
                case panel -> panelRenderer.drawPanel(matrix, region);
                case section -> settingsRenderer.drawSection(matrix, region);
                case sectitle -> settingsRenderer.drawSectionTitle(matrix, region);
                case railnav -> panelRenderer.drawCategoryIcon(matrix, region);
                case raillabel -> panelRenderer.drawRailLabel(matrix, region);
                case topbtn -> panelRenderer.drawTopButton(matrix, region);
                case search -> panelRenderer.drawSearch(matrix, region);
                case preview -> moduleRenderer.drawPreview(matrix, region);
                case card -> moduleRenderer.drawCard(matrix, region);
                case gear -> moduleRenderer.drawGear(matrix, region);
                case bindchip -> moduleRenderer.drawBindChip(matrix, region);
                case setrow -> moduleRenderer.drawSetRow(matrix, region);
                case checkrow -> moduleRenderer.drawCheckRow(matrix, region);
                case relayrow -> moduleRenderer.drawRelayRow(matrix, region);
                case modechip -> chipElement.drawModeChip(matrix, region);
                case esptarget -> chipElement.drawEspTargetChip(matrix, region);
                case empty -> moduleRenderer.drawEmpty(matrix, region);
                case themchip -> chipElement.drawThemeChip(matrix, region);
                case themerandom -> themeGui.drawRandomButton(matrix, region);
                case themename -> themeGui.drawNameBox(matrix, region);
                case themesave -> themeGui.drawSaveButton(matrix, region);
                case themdelete -> themeGui.drawDeleteButton(matrix, region);
                case styleseg -> chipElement.drawStyleSeg(matrix, region);
                case setshelf -> settingsRenderer.drawSettingsShelf(matrix, region);
                case fontcard -> settingsRenderer.drawFontCard(matrix, region);
                case setback -> settingsRenderer.drawSettingsBack(matrix, region);
                case hudcard -> chipElement.drawHudCard(matrix, region);
                case hudpreview -> settingsRenderer.drawHudPreview(matrix, region);
                case blurcard -> settingsRenderer.drawBlurCard(matrix, region);
                case bslider -> settingsRenderer.drawBlurSlider(matrix, region);
                case cfgchip -> chipElement.drawConfigChip(matrix, region);
                case importbox -> configsRenderer.drawImportBox(matrix, region);
                case activate -> configsRenderer.drawActivate(matrix, region);
                case namebox -> configsRenderer.drawNameBox(matrix, region);
                case cfgrow -> configsRenderer.drawConfigRow(matrix, region);
                case status -> configsRenderer.drawStatus(matrix, region);
                case sharebg -> dialogRenderer.drawShareBackground(matrix, region);
                case sharebox -> dialogRenderer.drawShareBox(matrix, region);
                case shareact -> dialogRenderer.drawShareAction(matrix, region);
                case pickerbg -> dialogRenderer.drawPickerBackground(matrix, region);
                case pickerbox -> dialogRenderer.drawPickerBox(matrix, region);
                case pickerclose -> dialogRenderer.drawPickerClose(matrix, region);
                case pickersv -> dialogRenderer.drawPickerSv(matrix, region);
                case pickerhue -> dialogRenderer.drawPickerHue(matrix, region);
                case pickerpreset -> dialogRenderer.drawPickerPreset(matrix, region);
                case pickerhex -> dialogRenderer.drawPickerHex(matrix, region);
                case pickercopy -> dialogRenderer.drawPickerCopy(matrix, region);
                case blockbg -> dialogRenderer.drawBlockBackground(matrix, region);
                case blockbox -> dialogRenderer.drawBlockBox(matrix, region);
                case blockclose -> dialogRenderer.drawBlockClose(matrix, region);
                case blocksearch -> dialogRenderer.drawBlockSearch(matrix, region);
                case blockclear -> dialogRenderer.drawBlockClear(matrix, region);
                case blockrow -> dialogRenderer.drawBlockRow(matrix, region);
                case blockdone -> dialogRenderer.drawBlockDone(matrix, region);
                case cosmsearch -> cosmeticsRenderer.drawCosmSearch(matrix, region);
                case cosmchip -> chipElement.drawCosmChip(matrix, region);
                case cosmrow -> cosmeticsRenderer.drawCosmRow(matrix, region);
                case trksearch -> tracksRenderer.drawTrackSearch(matrix, region);
                case trkchip -> chipElement.drawTrackChip(matrix, region);
                case trkctrl -> tracksRenderer.drawTrackControl(matrix, region);
                case trkrow -> tracksRenderer.drawTrackRow(matrix, region);
                case trklabel -> tracksRenderer.drawTrackLabel(matrix, region);
                case trkhint -> tracksRenderer.drawTrackHint(matrix, region);
                case scrollbar -> scrollbarElement.drawScrollbarRegion(matrix, region);
                default -> {
                }
            }
        }

        if (clipping) {
            RenderUtil.popScissor();
        }
    }

    private static boolean overlaps(float x, float y, float width, float height, float otherX,
        float otherY, float otherWidth, float otherHeight) {
        return x + width > otherX && x < otherX + otherWidth && y + height > otherY
            && y < otherY + otherHeight;
    }

    public float searchX() {
        return panelW - 8.0F - 130.0F;
    }
}
