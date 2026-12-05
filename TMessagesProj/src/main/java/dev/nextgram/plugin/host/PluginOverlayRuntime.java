package dev.nextgram.plugin.host;

import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.lang.ref.WeakReference;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;

/**
 * Process-wide attachment point for floating overlays. The host owns one transparent
 * container above the fragment tree; every overlay is a child sized to its own bounds.
 */
public final class PluginOverlayRuntime {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile PluginOverlayRuntime instance;

    private final PluginOverlayRegistry registry = new PluginOverlayRegistry();
    private final PluginOverlayPositions positions;
    private WeakReference<LaunchActivity> activity = new WeakReference<>(null);
    private WeakReference<PluginOverlayHost> host = new WeakReference<>(null);

    private PluginOverlayRuntime(PluginRuntime runtime) {
        this.positions = new PluginOverlayPositions(runtime.appContext());
        registry.setListener(this::postRefresh);
    }

    public static PluginOverlayRuntime peek() {
        if (PluginRuntime.peek() == null) {
            return null;
        }
        PluginOverlayRuntime local = instance;
        if (local != null) {
            return local;
        }
        synchronized (PluginOverlayRuntime.class) {
            if (instance == null) {
                instance = new PluginOverlayRuntime(PluginRuntime.get());
            }
            return instance;
        }
    }

    public static void onActivityResumed(LaunchActivity target) {
        PluginOverlayRuntime runtime = peek();
        if (runtime != null) {
            runtime.attach(target);
        }
    }

    public static void onActivityPaused() {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(runtime::pauseHost);
        }
    }

    public static void onActivityDestroyed(LaunchActivity target) {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(() -> runtime.detach(target));
        }
    }

    public static void onSurfaceChanged() {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(runtime::refresh);
        }
    }

    public static void onFragmentResumed(BaseFragment fragment) {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(() -> runtime.refresh(fragment));
        }
    }

    public static void onPluginLoaded() {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            MAIN.post(runtime::refresh);
        }
    }

    public static void onPluginUnloaded(String pluginId) {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(() -> {
                runtime.registry.removeAll(pluginId);
                runtime.refresh();
            });
        }
    }

    public static void onPermissionsChanged() {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(runtime::revalidatePermissions);
        }
    }

    public static void onThemeChanged() {
        PluginOverlayRuntime runtime = instance;
        if (runtime != null) {
            runtime.runOnMain(() -> {
                PluginOverlayHost current = runtime.host.get();
                if (current != null) {
                    current.onThemeChanged();
                }
            });
        }
    }

    public PluginOverlayRegistry overlays() {
        return registry;
    }

    PluginOverlayPositions positions() {
        return positions;
    }

    public void dismiss(String pluginId, String overlayId) {
        runOnMain(() -> registry.remove(pluginId, overlayId));
    }

    public void requestUpdate(String pluginId, String overlayId) {
        runOnMain(() -> {
            PluginOverlayHost current = host.get();
            if (current != null) {
                current.reload(pluginId, overlayId);
            }
        });
    }

    private void attach(LaunchActivity target) {
        if (target == null || target.frameLayout == null) {
            return;
        }
        LaunchActivity current = activity.get();
        PluginOverlayHost currentHost = host.get();
        if (current == target && currentHost != null && currentHost.getParent() == target.frameLayout) {
            currentHost.resume();
            currentHost.refresh();
            return;
        }
        detach(current);
        activity = new WeakReference<>(target);
        PluginOverlayHost created = new PluginOverlayHost(target, this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        target.frameLayout.addView(created, params);
        host = new WeakReference<>(created);
        created.refresh();
    }

    private void pauseHost() {
        PluginOverlayHost current = host.get();
        if (current != null) {
            current.pause();
        }
    }

    private void detach(LaunchActivity target) {
        PluginOverlayHost current = host.get();
        if (current != null) {
            ViewGroup parent = (ViewGroup) current.getParent();
            if (parent != null) {
                parent.removeView(current);
            }
            current.destroy();
        }
        host = new WeakReference<>(null);
        if (target != null && activity.get() == target) {
            activity = new WeakReference<>(null);
        }
    }

    private void revalidatePermissions() {
        registry.removeIfMissingPermission(pluginId -> {
            PluginRuntime runtime = PluginRuntime.peek();
            PluginContext plugin = runtime != null ? runtime.pluginContext(pluginId) : null;
            return plugin != null && plugin.permissions().isGranted(Permissions.UI_OVERLAY);
        });
        refresh();
    }

    private void postRefresh() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            refresh();
        } else {
            MAIN.post(this::refresh);
        }
    }

    private void refresh() {
        refresh(null);
    }

    private void refresh(BaseFragment surface) {
        PluginOverlayHost current = host.get();
        if (current != null) {
            current.refresh(surface);
        }
    }

    private void runOnMain(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            MAIN.post(action);
        }
    }
}
