package dev.nextgram.plugin.internal;

public interface InternalMessages {

    String dialogTitle(long dialogId);

    int lastMessageId(long dialogId);

    boolean isMuted(long dialogId);
}
