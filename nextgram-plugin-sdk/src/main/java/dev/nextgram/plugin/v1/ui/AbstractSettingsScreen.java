package dev.nextgram.plugin.v1.ui;

/**
 * Base class for plugin settings screens that do not react to individual changes.
 */
public abstract class AbstractSettingsScreen implements SettingsScreen {

    @Override
    public void onChanged(String key) {
    }
}
