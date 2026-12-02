package dev.nextgram.plugin.v1;

public interface Cancellable {

    void cancel();

    boolean isCancelled();
}
