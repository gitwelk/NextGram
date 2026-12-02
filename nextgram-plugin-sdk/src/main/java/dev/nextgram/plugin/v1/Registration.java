package dev.nextgram.plugin.v1;

public interface Registration extends AutoCloseable {

    @Override
    void close();

    boolean isActive();

    String contributionId();
}
