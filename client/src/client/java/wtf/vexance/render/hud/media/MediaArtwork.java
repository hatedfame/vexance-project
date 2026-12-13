package wtf.vexance.render.hud.media;

public record MediaArtwork(String key, byte[] data) {
    public static final MediaArtwork EMPTY = new MediaArtwork("", null);

    public boolean hasData() {
        return data != null && data.length > 0;
    }
}
