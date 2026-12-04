package dev.nextgram.plugin.internal;

public interface InternalSendHelper {

    boolean hasPendingSends(long dialogId);

    void cancelPendingSends(long dialogId);
}
