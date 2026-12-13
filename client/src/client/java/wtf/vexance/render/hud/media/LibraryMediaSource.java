package wtf.vexance.render.hud.media;

public final class LibraryMediaSource implements MediaSource {
    private final MediaSource platform;

    public LibraryMediaSource(MediaSource platform) {
        this.platform = platform;
    }

    @Override
    public String name() {
        return platform.name();
    }

    @Override
    public MediaSnapshot poll(long nowNanos) throws Exception {
        SoundCloud.Track track = TrackLibrary.current();

        if (track == null) {
            return platform.poll(nowNanos);
        }

        TrackLibrary.Status status = TrackLibrary.status();

        if (status == TrackLibrary.Status.failed) {
            return platform.poll(nowNanos);
        }

        String key = MediaSnapshot.key("library", "soundcloud", track.title(),
            track.artist(), "");
        return new MediaSnapshot(key, track.title(), track.artist(), "",
            track.durationMs(), TrackLibrary.positionMs(),
            status == TrackLibrary.Status.playing, track.artUrl(), nowNanos);
    }
}
