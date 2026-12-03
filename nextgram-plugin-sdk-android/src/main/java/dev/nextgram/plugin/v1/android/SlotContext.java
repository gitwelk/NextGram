package dev.nextgram.plugin.v1.android;

import android.content.Context;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.AppearanceHost;

/**
 * Host state available while a slot contribution view is created.
 */
public interface SlotContext {

    Context context();

    PluginContext plugin();

    AppearanceHost appearance();

    int account();

    SlotKey slotKey();
}
