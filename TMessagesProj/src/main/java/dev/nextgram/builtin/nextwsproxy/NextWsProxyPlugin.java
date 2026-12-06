package dev.nextgram.builtin.nextwsproxy;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class NextWsProxyPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("next-ws-proxy")
                        .title(LocalizedText.of(LocaleController.getString(R.string.NextWsProxyTitle)))
                        .subtitle(LocalizedText.of(LocaleController.getString(R.string.NextWsProxySettingsSubtitle)))
                        .icon(IconRef.host("msg_settings_old"))
                        .screen(NextWsProxySettings::new)
                        .build()
        );
    }
}
