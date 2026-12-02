package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.PluginStorage;
import dev.nextgram.plugin.v1.PluginUi;

public interface ChatToolbarActionContext {

    PluginContext plugin();

    PluginUi ui();

    PluginStorage storage();

    PluginPermissions permissions();
}
