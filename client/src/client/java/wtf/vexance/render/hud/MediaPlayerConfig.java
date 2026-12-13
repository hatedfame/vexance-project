package wtf.vexance.render.hud;

public final class MediaPlayerConfig {
    public static boolean enabled = true;

    public static float x = -1.0F;
    public static float y = -1.0F;

    public static float scale = 1.0F;
    public static int accentColor = 0xFF9D7BFF;

    public static boolean showAlbumArt = true;
    public static boolean showProgress = true;
    public static boolean blur = true;
    public static boolean showLyrics = true;
    public static boolean lyricsSingle;
    public static boolean showTitle = true;
    public static boolean showArtist = true;
    public static String mediaOutput = "";

    public static boolean hideWhenIdle = true;

    private MediaPlayerConfig() {
    }
}
