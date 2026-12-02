package dev.nextgram.builtin.community;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.LaunchActivity;

import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class CommunitySettings extends AbstractSettingsScreen {

    private static final String CHANNEL_URL = "https://t.me/enextgram";
    private static final String SOURCE_URL = "https://github.com/gitwelk/NextGram";

    @Override
    public CharSequence title() {
        return LocaleController.getString(R.string.NextGramCommunity);
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        return SettingsSpec.builder()
                .buttonRow(
                        "channel",
                        LocaleController.getString(R.string.NextGramChannel) + ": @enextgram",
                        settings -> open(CHANNEL_URL)
                )
                .buttonRow(
                        "source",
                        LocaleController.getString(R.string.NextGramSourceCode) + ": GitHub",
                        settings -> open(SOURCE_URL)
                )
                .infoRow(LocaleController.getString(R.string.NextGramAbout))
                .build();
    }

    private void open(String url) {
        LaunchActivity activity = LaunchActivity.instance;
        if (activity != null) {
            Browser.openUrl(activity, url);
        }
    }
}
