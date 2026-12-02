package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public interface MessageActionHandler {

    void handle(MessageActionContext context, MessageSnapshot message);
}
