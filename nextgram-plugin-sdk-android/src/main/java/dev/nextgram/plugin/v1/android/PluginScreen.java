package dev.nextgram.plugin.v1.android;

import android.view.View;

/**
 * A plugin-provided view that replaces a host screen.
 */
public interface PluginScreen {

    View onCreateView(ScreenContext context);

    default void onResume() {
    }

    default void onPause() {
    }

    default void onDestroyView() {
    }

    /**
     * @return true when the plugin handled the back event
     */
    default boolean onBackPressed() {
        return false;
    }

    default void onThemeChanged() {
    }
}
