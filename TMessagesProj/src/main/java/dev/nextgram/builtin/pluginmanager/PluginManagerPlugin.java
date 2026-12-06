package dev.nextgram.builtin.pluginmanager;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import dev.nextgram.plugin.ui.NextGramPluginsActivity;
import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class PluginManagerPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("plugin-manager")
                        .title(LocalizedText.of(LocaleController.getString(R.string.NextGramPluginsTitle)))
                        .icon(IconRef.host("next_plugin_manager"))
                        .action(settings -> {
                            LaunchActivity activity = LaunchActivity.instance;
                            if (activity != null) {
                                activity.presentFragment(new NextGramPluginsActivity());
                            }
                        })
                        .build()
        );
    }
}
