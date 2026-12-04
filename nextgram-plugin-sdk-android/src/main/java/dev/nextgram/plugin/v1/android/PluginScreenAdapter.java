package dev.nextgram.plugin.v1.android;

/**
 * No-op screen callbacks for plugins that only replace the view.
 */
public abstract class PluginScreenAdapter implements PluginScreen {

    @Override
    public void onResume() {
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onDestroyView() {
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }

    @Override
    public void onThemeChanged() {
    }
}
