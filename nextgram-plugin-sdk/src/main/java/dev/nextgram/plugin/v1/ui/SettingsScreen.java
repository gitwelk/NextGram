package dev.nextgram.plugin.v1.ui;

public interface SettingsScreen {

    CharSequence title();

    SettingsSpec build(SettingsContext context);

    void onChanged(String key);
}
