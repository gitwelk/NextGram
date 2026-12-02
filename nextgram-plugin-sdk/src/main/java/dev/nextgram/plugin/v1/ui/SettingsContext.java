package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;

public interface SettingsContext {

    PluginContext plugin();

    PluginPreferences preferences();

    PluginUi ui();
}
