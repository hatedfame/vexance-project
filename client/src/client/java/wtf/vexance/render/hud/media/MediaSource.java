package wtf.vexance.render.hud.media;

public interface MediaSource extends AutoCloseable {

    String name();

    MediaSnapshot poll(long nowNanos) throws Exception;

    @Override
    default void close() throws Exception {
    }
}
