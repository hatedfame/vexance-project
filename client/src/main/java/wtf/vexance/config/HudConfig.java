package wtf.vexance.config;

public final class HudConfig {
    public static boolean hudEnabled = true;
    public static boolean hotBarEnabled = true;
    public static boolean watermarkEnabled = true;
    public static int watermarkStyle = 0;
    public static boolean watermarkShowUsername = true;
    public static boolean watermarkShowUuid = true;
    public static boolean watermarkShowFps = true;
    public static boolean watermarkShowPing = true;
    public static boolean watermarkStatsSeparate = true;
    public static boolean keybindsEnabled = true;
    public static boolean effectsEnabled = true;
    public static boolean stafflistEnabled = true;
    public static boolean tntTimerEnabled = true;
    public static boolean targetHudEnabled = true;
    public static boolean targetHudShowEffects = true;
    public static boolean targetHudShowWinChance = true;
    public static boolean scoreboardEnabled = false;
    public static boolean cooldownsEnabled = true;
    public static boolean notificationsEnabled = true;
    public static float keybindsCenterX = -1.0F;
    public static float keybindsY = -1.0F;
    public static float effectsCenterX = -1.0F;
    public static float effectsY = -1.0F;
    public static float watermarkX = -1.0F;
    public static float watermarkY = -1.0F;
    public static boolean blurEnabled = true;
    public static int blurShader = 0;

    public static int uiTheme = 0;

    public static final int hudBase = 0;
    public static final int hudSystem = 1;
    public static final int hudStandard = 2;
    public static final int hudCelestial = 3;
    public static int hudStyle = hudBase;
    public static final String[] hudStyleNames = {"Базовый", "System", "Стандартный", "Celestial"};

    public static final int menuWild = 0;
    public static final int menuBackup = 1;
    public static int menuStyle = menuWild;
    public static final String[] menuStyleNames = {"Основной", "Запасной"};
    public static boolean interfaceSounds = true;
    public static boolean soundModuleEnableEnabled = true;
    public static String soundModuleEnable = "module_enable";
    public static boolean soundModuleDisableEnabled = true;
    public static String soundModuleDisable = "module_disable";
    public static boolean soundGuiOpenEnabled = true;
    public static String soundGuiOpen = "gui_open";
    public static boolean soundGuiCloseEnabled = true;
    public static String soundGuiClose = "gui_close";
    public static boolean soundGuiClickEnabled = true;
    public static String soundGuiClick = "click_left";
    public static boolean soundGuiHoverEnabled = false;
    public static String soundGuiHover = "hovered";
    public static boolean soundGuiBindEnabled = true;
    public static String soundGuiBind = "bind";
    public static boolean soundGuiSliderEnabled = true;
    public static String soundGuiSlider = "slider_step";
    public static boolean soundGuiSwitchEnabled = true;
    public static String soundGuiSwitch = "switchcategory";
    public static boolean soundNotificationEnabled = true;
    public static String soundNotification = "warning";
    public static int menuWallpaper = 0;
    public static int wildWallpaper = 0;

    public static int guiStyle = 1;

    public static String uiFont = "gt";

    public static float blurStrength = 1.15F;

    public static float blurSaturation = 0.72F;

    public static float blurDarken = 0.50F;

    public static float cornerSmoothing = 0.55F;

    public static final int blurBase = 0;
    public static final int blurCloud = 1;
    public static final int blurGaussian = 2;
    public static final int blurAtheryx = 3;
    public static final int blurFlow = 4;
    public static final int blurSwift = 5;
    public static final int blurFlower = 6;

    private HudConfig() {
    }
}
