package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public interface ChatToolbarActionVisibility {

    boolean isVisible(DialogSnapshot dialog);
}
