package dev.nextgram.plugin.v1.ui.menu;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public interface MessageMenuContext {

    PluginContext plugin();

    MessageSnapshot message();

    long dialogId();
}
