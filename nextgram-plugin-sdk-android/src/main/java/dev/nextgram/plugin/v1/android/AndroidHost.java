package dev.nextgram.plugin.v1.android;

import android.content.Context;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Android host capabilities resolved through {@code PluginContext.require(AndroidHost.class)}.
 */
public interface AndroidHost extends PlatformHost {

    Screens screens();

    OverlayHost overlay();

    Context themedContext();

    void openScreen(PluginScreen screen);
}
