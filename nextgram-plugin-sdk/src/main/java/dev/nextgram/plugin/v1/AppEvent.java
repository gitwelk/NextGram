package dev.nextgram.plugin.v1;

public final class AppEvent {

    public enum Type {
        START,
        RESUME,
        PAUSE,
        STOP
    }

    private final Type type;
    private final long timestamp;

    public AppEvent(Type type, long timestamp) {
        this.type = type;
        this.timestamp = timestamp;
    }

    public Type type() {
        return type;
    }

    public long timestamp() {
        return timestamp;
    }
}
