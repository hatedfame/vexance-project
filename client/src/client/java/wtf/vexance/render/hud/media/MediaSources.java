package wtf.vexance.render.hud.media;

import java.util.Locale;

public final class MediaSources {
    private MediaSources() {
    }

    public static MediaSource create() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

        if (os.contains("win")) {
            return new LibraryMediaSource(new WindowsSmtcSource());
        }

        if (os.contains("linux")) {
            return new LibraryMediaSource(new LinuxMprisSource());
        }

        return new MediaSource() {
            @Override
            public String name() {
                return "платформа не поддерживается";
            }

            @Override
            public MediaSnapshot poll(long nowNanos) {
                return MediaSnapshot.idle(nowNanos);
            }
        };
    }
}
