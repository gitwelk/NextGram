package dev.nextgram.plugin.host;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.util.Objects;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.android.AndroidHost;
import dev.nextgram.plugin.v1.android.OverlayHost;
import dev.nextgram.plugin.v1.android.PluginScreen;
import dev.nextgram.plugin.v1.android.Screens;

public final class AndroidHostImpl implements AndroidHost {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final PluginRuntime runtime;
    private final String pluginId;
    private final PluginPermissions permissions;
    private final Screens screens;
    private final OverlayHost overlays;

    public AndroidHostImpl(
            PluginRuntime runtime,
            PluginContext pluginContext,
            PluginPermissions permissions
    ) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.pluginId = Objects.requireNonNull(pluginContext, "pluginContext").info().id();
        this.screens = new PluginScreensImpl(runtime, pluginContext, permissions);
        this.overlays = new PluginOverlaysImpl(pluginContext, permissions);
    }

    @Override
    public Screens screens() {
        return screens;
    }

    @Override
    public OverlayHost overlay() {
        return overlays;
    }

    @Override
    public Context themedContext() {
        LaunchActivity activity = LaunchActivity.instance;
        return activity != null ? activity : runtime.appContext();
    }

    @Override
    public void openScreen(PluginScreen screen) {
        if (screen == null) {
            throw new IllegalArgumentException("Plugin screen is required");
        }
        permissions.require(Permissions.UI_CUSTOM_SCREENS);
        if (!PluginScreenSeams.canPresentCustomScreen()) {
            throw new SecurityException("Plugin screens are not available on protected surfaces");
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> presentScreen(screen));
            return;
        }
        presentScreen(screen);
    }

    private void presentScreen(PluginScreen screen) {
        if (runtime.pluginContext(pluginId) == null
                || !PluginScreenSeams.canPresentCustomScreen()) {
            return;
        }
        PluginScreenHostFragment fragment = new PluginScreenHostFragment(pluginId, screen);
        BaseFragment presenter = LaunchActivity.getLastFragmentIncludeMainTabs();
        if (presenter != null && presenter.presentFragment(fragment)) {
            return;
        }
        LaunchActivity activity = LaunchActivity.instance;
        if (activity != null && activity.actionBarLayout != null
                && activity.actionBarLayout.presentFragment(fragment)) {
            return;
        }
        Log.w("ngp/" + pluginId, "No host activity is available for a plugin screen");
    }
}
