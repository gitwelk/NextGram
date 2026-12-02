package dev.nextgram.builtin.community;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class CommunityPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("community")
                        .title(LocalizedText.of(LocaleController.getString(R.string.NextGramCommunity)))
                        .icon(IconRef.host("msg_share"))
                        .screen(CommunitySettings::new)
                        .build()
        );
    }
}
