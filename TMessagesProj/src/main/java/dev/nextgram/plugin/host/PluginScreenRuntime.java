package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.SharedPreferences;

import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.android.ScreenKey;

public final class PluginScreenRuntime {

    private static final String PREFS = "nextgram_plugin_runtime";
    private static final String KEY_OVERRIDES_ENABLED = "screen_overrides_enabled";

    private static volatile PluginScreenRuntime instance;
    private static volatile boolean anyProvider;

    private final SharedPreferences prefs;
    private final PluginScreenRegistry screens = new PluginScreenRegistry();
    private final PluginSlotRegistry slots = new PluginSlotRegistry();
    private volatile boolean overridesEnabled;

    private PluginScreenRuntime(PluginRuntime runtime) {
        this.prefs = runtime.appContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.overridesEnabled = prefs.getBoolean(KEY_OVERRIDES_ENABLED, true);
        screens.setListener(this::onRegistryChanged);
        slots.setListener(this::onRegistryChanged);
        refreshAvailability();
    }

    public static PluginScreenRuntime peek() {
        if (PluginRuntime.peek() == null) {
            return null;
        }
        PluginScreenRuntime local = instance;
        if (local != null) {
            return local;
        }
        synchronized (PluginScreenRuntime.class) {
            if (instance == null) {
                instance = new PluginScreenRuntime(PluginRuntime.get());
            }
            return instance;
        }
    }

    public static boolean hasAnyProvider() {
        return anyProvider;
    }

    public static void onPluginUnloaded(String pluginId) {
        PluginScreenRuntime runtime = instance;
        if (runtime != null) {
            runtime.screens.removeAll(pluginId);
            runtime.slots.removeAll(pluginId);
        }
        PluginScreenSeams.onPluginUnloaded(pluginId);
    }

    public static void onPermissionsChanged() {
        if (instance == null) {
            return;
        }
        PluginScreenSeams.onProvidersChanged();
    }

    public PluginScreenRegistry screens() {
        return screens;
    }

    public PluginSlotRegistry slots() {
        return slots;
    }

    public boolean overridesEnabled() {
        return overridesEnabled;
    }

    public void setOverridesEnabled(boolean enabled) {
        if (overridesEnabled == enabled) {
            return;
        }
        overridesEnabled = enabled;
        prefs.edit().putBoolean(KEY_OVERRIDES_ENABLED, enabled).apply();
        refreshAvailability();
        PluginScreenSeams.onProvidersChanged();
    }

    public String ownerOf(ScreenKey key) {
        if (key == null) {
            return null;
        }
        PluginScreenRegistry.Provider provider = screens.provider(key);
        return provider != null ? provider.pluginId() : null;
    }

    private void onRegistryChanged() {
        refreshAvailability();
        PluginScreenSeams.onProvidersChanged();
    }

    private void refreshAvailability() {
        anyProvider = overridesEnabled && (screens.hasAny() || slots.hasAny());
    }
}
