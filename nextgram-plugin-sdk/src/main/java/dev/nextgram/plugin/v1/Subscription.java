package dev.nextgram.plugin.v1;

public interface Subscription extends AutoCloseable {

    @Override
    void close();

    boolean isActive();
}
