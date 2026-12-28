package dev.nextgram.builtin.updates;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.updates.NextGramUpdatesActivity;

public final class UpdatesPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("app-updates")
                        .title(LocalizedText.of(LocaleController.getString(R.string.NextGramUpdatesTitle)))
                        .icon(IconRef.host("next_updates"))
                        .action(settings -> {
                            LaunchActivity activity = LaunchActivity.instance;
                            if (activity != null) {
                                activity.presentFragment(new NextGramUpdatesActivity());
                            }
                        })
                        .build()
        );
    }
}
