package dev.nextgram.plugin.host;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.Theme;

import java.util.IdentityHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.android.PluginScreen;
import dev.nextgram.plugin.v1.android.ScreenKey;

public final class PluginScreenOverlay extends FrameLayout {

    private static final long SLOW_CREATION_MS = 100;

    private final BaseFragment fragment;
    private final PluginScreenRegistry.Provider provider;
    private final boolean fullScreen;
    private final int layoutHeightPx;
    private PluginScreen screen;
    private View pluginView;
    private boolean destroyed;
    private ActionBar hiddenActionBar;
    private int actionBarVisibility = View.VISIBLE;
    private SimpleActionBar hiddenSimpleActionBar;
    private int simpleActionBarVisibility = View.VISIBLE;
    private final Map<View, Integer> hiddenAccessibility = new IdentityHashMap<>();
    private final Map<View, Integer> hiddenVisibility = new IdentityHashMap<>();
    private final Runnable invalidator = this::requestInvalidate;

    private PluginScreenOverlay(
            Context context,
            BaseFragment fragment,
            PluginScreenRegistry.Provider provider,
            boolean fullScreen,
            int layoutHeightPx
    ) {
        super(context);
        this.fragment = fragment;
        this.provider = provider;
        this.fullScreen = fullScreen;
        this.layoutHeightPx = layoutHeightPx;
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        setClickable(true);
    }

    public static PluginScreenOverlay create(
            BaseFragment fragment,
            ScreenKey key,
            PluginScreenRegistry.Provider provider,
            View insetsRoot
    ) {
        return create(fragment, key, provider, insetsRoot, true, 0);
    }

    public static PluginScreenOverlay createMainNavigation(
            BaseFragment activity,
            PluginScreenRegistry.Provider provider,
            View insetsRoot,
            int heightPx
    ) {
        return create(activity, ScreenKey.MAIN_NAVIGATION, provider, insetsRoot, false, heightPx);
    }

    private static PluginScreenOverlay create(
            BaseFragment fragment,
            ScreenKey key,
            PluginScreenRegistry.Provider provider,
            View insetsRoot,
            boolean fullScreen,
            int layoutHeightPx
    ) {
        if (fragment == null || provider == null) {
            return null;
        }
        String pluginId = provider.pluginId();
        Context context = insetsRoot != null ? insetsRoot.getContext() : fragment.getContext();
        if (context == null) {
            return null;
        }
        PluginScreenOverlay overlay = new PluginScreenOverlay(
                context, fragment, provider, fullScreen, layoutHeightPx);
        PluginScreen screen = PluginGuard.callValue(pluginId, "screen factory", () -> {
            PluginScreen created = provider.factory().create();
            if (created == null) {
                throw new IllegalStateException("Screen factory returned null");
            }
            return created;
        }, null);
        if (screen == null) {
            return null;
        }
        PluginScreenContextImpl screenContext =
                new PluginScreenContextImpl(fragment, insetsRoot, pluginId, key);
        long start = SystemClock.elapsedRealtime();
        View view = PluginGuard.callValue(pluginId, "screen view", () -> {
            View created = screen.onCreateView(screenContext);
            if (created == null) {
                throw new IllegalStateException("Screen view returned null");
            }
            return created;
        }, null);
        long elapsed = SystemClock.elapsedRealtime() - start;
        if (view == null) {
            PluginGuard.call(pluginId, "screen destroy", screen::onDestroyView);
            return null;
        }
        if (view.getParent() != null) {
            Log.w("ngp/" + pluginId, "Plugin screen view already has a parent");
            PluginGuard.call(pluginId, "screen destroy", screen::onDestroyView);
            return null;
        }
        if (elapsed > SLOW_CREATION_MS) {
            Log.w("ngp/" + pluginId,
                    "Plugin screen view creation took " + elapsed + " ms");
        }
        overlay.screen = screen;
        overlay.pluginView = view;
        overlay.addView(view, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        dev.nextgram.plugin.ui.PluginUiInvalidator.register(pluginId, overlay.invalidator);
        return overlay;
    }

    public void attachTo(ViewGroup parent) {
        FrameLayout.LayoutParams params = layoutHeightPx > 0
                ? new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, layoutHeightPx)
                : new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        if (layoutHeightPx > 0) {
            params.gravity = Gravity.BOTTOM;
        }
        for (int index = 0; index < parent.getChildCount(); index++) {
            View child = parent.getChildAt(index);
            if (child != this) {
                hiddenAccessibility.put(child, child.getImportantForAccessibility());
                hiddenVisibility.put(child, child.getVisibility());
                child.setImportantForAccessibility(
                        View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                child.setVisibility(View.INVISIBLE);
            }
        }
        parent.addView(this, params);
        if (fullScreen) {
            hideChrome();
        }
    }

    public PluginScreenRegistry.Provider provider() {
        return provider;
    }

    public String pluginId() {
        return provider.pluginId();
    }

    public void resume() {
        if (destroyed) {
            return;
        }
        if (getParent() instanceof ViewGroup) {
            ((ViewGroup) getParent()).bringChildToFront(this);
        }
        if (fullScreen) {
            hideChrome();
        }
        if (screen != null) {
            PluginGuard.call(pluginId(), "screen resume", screen::onResume);
        }
    }

    public void pause() {
        if (!destroyed && screen != null) {
            PluginGuard.call(pluginId(), "screen pause", screen::onPause);
        }
    }

    private void requestInvalidate() {
        if (destroyed) {
            return;
        }
        if (screen instanceof dev.nextgram.plugin.ui.DeclarativeScreenAdapter) {
            PluginGuard.call(
                    provider.pluginId(),
                    "screen invalidate",
                    ((dev.nextgram.plugin.ui.DeclarativeScreenAdapter) screen)::invalidate);
            return;
        }
        View view = pluginView;
        if (view != null) {
            view.requestLayout();
            view.invalidate();
        }
    }

    public boolean onBackPressed() {
        return !destroyed && screen != null && PluginGuard.callValue(
                pluginId(), "screen back", screen::onBackPressed, false);
    }

    public void onThemeChanged() {
        if (destroyed) {
            return;
        }
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        if (fullScreen) {
            hideChrome();
        }
        if (screen != null) {
            PluginGuard.call(pluginId(), "screen theme", screen::onThemeChanged);
        }
    }

    public void destroy() {
        if (destroyed) {
            return;
        }
        destroyed = true;
        dev.nextgram.plugin.ui.PluginUiInvalidator.unregister(provider.pluginId(), invalidator);
        if (screen != null) {
            PluginGuard.call(pluginId(), "screen destroy", screen::onDestroyView);
        }
        if (pluginView != null) {
            removeView(pluginView);
            pluginView = null;
        }
        if (getParent() instanceof ViewGroup) {
            ((ViewGroup) getParent()).removeView(this);
        }
        for (Map.Entry<View, Integer> entry : hiddenAccessibility.entrySet()) {
            entry.getKey().setImportantForAccessibility(entry.getValue());
        }
        hiddenAccessibility.clear();
        for (Map.Entry<View, Integer> entry : hiddenVisibility.entrySet()) {
            entry.getKey().setVisibility(entry.getValue());
        }
        hiddenVisibility.clear();
        restoreChrome();
        screen = null;
    }

    private void hideChrome() {
        ActionBar actionBar = fragment.getActionBar();
        if (actionBar != hiddenActionBar) {
            restoreActionBar();
            hiddenActionBar = actionBar;
            if (actionBar != null) {
                actionBarVisibility = actionBar.getVisibility();
            }
        }
        if (hiddenActionBar != null) {
            hiddenActionBar.setVisibility(View.GONE);
        }
        SimpleActionBar simpleActionBar = fragment.getSimpleActionBar();
        if (simpleActionBar != hiddenSimpleActionBar) {
            restoreSimpleActionBar();
            hiddenSimpleActionBar = simpleActionBar;
            if (simpleActionBar != null) {
                simpleActionBarVisibility = simpleActionBar.getVisibility();
            }
        }
        if (hiddenSimpleActionBar != null) {
            hiddenSimpleActionBar.setVisibility(View.GONE);
        }
    }

    private void restoreChrome() {
        restoreActionBar();
        restoreSimpleActionBar();
    }

    private void restoreActionBar() {
        if (hiddenActionBar != null) {
            hiddenActionBar.setVisibility(actionBarVisibility);
            hiddenActionBar = null;
            actionBarVisibility = View.VISIBLE;
        }
    }

    private void restoreSimpleActionBar() {
        if (hiddenSimpleActionBar != null) {
            hiddenSimpleActionBar.setVisibility(simpleActionBarVisibility);
            hiddenSimpleActionBar = null;
            simpleActionBarVisibility = View.VISIBLE;
        }
    }
}
