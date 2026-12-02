package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public interface ChatToolbarActionHandler {

    void handle(ChatToolbarActionContext context, DialogSnapshot dialog);
}
