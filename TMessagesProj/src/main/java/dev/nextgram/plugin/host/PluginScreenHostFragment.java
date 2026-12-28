package dev.nextgram.plugin.host;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.Theme;

import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.android.PluginScreen;

public final class PluginScreenHostFragment extends BaseFragment {

    private static final long SLOW_CREATION_MS = 100;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final String pluginId;
    private final PluginScreen screen;
    private final Runnable invalidator = this::requestInvalidate;
    private FrameLayout rootView;
    private View pluginView;
    private boolean viewCreated;

    public PluginScreenHostFragment(String pluginId, PluginScreen screen) {
        this.pluginId = pluginId;
        this.screen = screen;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public View createView(Context context) {
        hasOwnBackground = true;
        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        rootView = root;
        hideChrome();
        attachPluginView();
        PluginScreenSeams.trackHostScreen(this);
        dev.nextgram.plugin.ui.PluginUiInvalidator.register(pluginId, invalidator);
        if (!viewCreated) {
            MAIN.post(this::finishFragment);
        }
        return root;
    }

    private void attachPluginView() {
        FrameLayout root = rootView;
        if (root == null) {
            return;
        }
        PluginScreenContextImpl screenContext =
                new PluginScreenContextImpl(this, root, pluginId, null);
        long start = SystemClock.elapsedRealtime();
        View view = PluginGuard.callValue(pluginId, "custom screen view", () -> {
            View created = screen.onCreateView(screenContext);
            if (created == null) {
                throw new IllegalStateException("Screen view returned null");
            }
            return created;
        }, null);
        long elapsed = SystemClock.elapsedRealtime() - start;
        if (view != null) {
            if (view.getParent() != null) {
                Log.w("ngp/" + pluginId, "Plugin screen view already has a parent");
                PluginGuard.call(pluginId, "screen destroy", screen::onDestroyView);
            } else {
                pluginView = view;
                root.addView(view, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
                viewCreated = true;
            }
        }
        if (elapsed > SLOW_CREATION_MS && view != null) {
            Log.w("ngp/" + pluginId,
                    "Plugin screen view creation took " + elapsed + " ms");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        hideChrome();
        if (viewCreated) {
            PluginGuard.call(pluginId, "screen resume", screen::onResume);
        }
    }

    @Override
    public void onPause() {
        if (viewCreated) {
            PluginGuard.call(pluginId, "screen pause", screen::onPause);
        }
        super.onPause();
    }

    @Override
    public void onFragmentDestroy() {
        PluginScreenSeams.untrackHostScreen(this);
        dev.nextgram.plugin.ui.PluginUiInvalidator.unregister(pluginId, invalidator);
        if (viewCreated) {
            PluginGuard.call(pluginId, "screen destroy", screen::onDestroyView);
            viewCreated = false;
        }
        if (pluginView != null && rootView != null) {
            rootView.removeView(pluginView);
            pluginView = null;
        }
        rootView = null;
        super.onFragmentDestroy();
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (viewCreated
                && PluginGuard.callValue(pluginId, "screen back", screen::onBackPressed, false)) {
            return false;
        }
        if (invoked) {
            finishFragment();
            return false;
        }
        return true;
    }

    public void onThemeChanged() {
        if (rootView != null) {
            rootView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        }
        if (viewCreated) {
            PluginGuard.call(pluginId, "screen theme", screen::onThemeChanged);
        }
    }

    public void onLocaleChanged() {
        if (rootView == null) {
            return;
        }
        if (viewCreated) {
            PluginGuard.call(pluginId, "screen destroy", screen::onDestroyView);
            rootView.removeView(pluginView);
            pluginView = null;
            viewCreated = false;
        }
        attachPluginView();
    }

    private void requestInvalidate() {
        if (!viewCreated) {
            return;
        }
        if (screen instanceof dev.nextgram.plugin.ui.DeclarativeScreenAdapter) {
            PluginGuard.call(
                    pluginId,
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

    public String pluginId() {
        return pluginId;
    }

    private void hideChrome() {
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setAddToContainer(false);
            actionBar.setVisibility(View.GONE);
        }
        SimpleActionBar simpleActionBar = getSimpleActionBar();
        if (simpleActionBar != null) {
            simpleActionBar.setVisibility(View.GONE);
        }
    }
}
