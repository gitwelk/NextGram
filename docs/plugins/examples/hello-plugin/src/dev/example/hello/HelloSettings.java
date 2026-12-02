package dev.example.hello;

import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class HelloSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return "Hello NextGram";
    }

    @Override
    public SettingsSpec build(dev.nextgram.plugin.v1.ui.SettingsContext context) {
        return SettingsSpec.builder()
                .section("general", "Greeting")
                .textRow("greeting", "Greeting text", "Hello")
                .switchRow("include_name", "Include sender name", true)
                .buttonRow("preview", "Preview greeting", settings ->
                        settings.ui().showToast(settings.preferences()
                                .getString("greeting", "Hello") + ", NextGram!"))
                .infoRow("Built with the NextGram plugin SDK.")
                .build();
    }
}
