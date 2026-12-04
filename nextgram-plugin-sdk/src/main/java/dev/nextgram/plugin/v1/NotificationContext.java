package dev.nextgram.plugin.v1;

public interface NotificationContext {

    int account();

    long dialogId();

    String title();

    String text();

    String channelId();

    void setTitle(String title);

    void setText(String text);

    void setChannelId(String channelId);

    void cancel();

    boolean isCancelled();
}
