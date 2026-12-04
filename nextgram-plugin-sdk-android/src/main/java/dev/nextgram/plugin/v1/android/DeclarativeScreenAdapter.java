package dev.nextgram.plugin.v1.android;

/**
 * No-op declarative screen callbacks for plugins that only supply a tree.
 */
public abstract class DeclarativeScreenAdapter implements DeclarativeScreen {

    @Override
    public void onAction(String action, String nodeKey, Object value) {
    }

    @Override
    public void onResume() {
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onDestroy() {
    }

    @Override
    public void onThemeChanged() {
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }
}
