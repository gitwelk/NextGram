package dev.nextgram.plugin.host;

import android.view.View;
import android.widget.FrameLayout;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.ScreenInsets;

final class PluginOverlayHost extends FrameLayout {

    private final LaunchActivity activity;
    private final PluginOverlayRuntime runtime;
    private final Map<String, PluginOverlayView> views = new LinkedHashMap<>();

    private boolean paused;
    private boolean surfaceAllowed = true;

    PluginOverlayHost(LaunchActivity activity, PluginOverlayRuntime runtime) {
        super(activity);
        this.activity = activity;
        this.runtime = runtime;
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setVisibility(GONE);
    }

    PluginOverlayPositions positions() {
        return runtime.positions();
    }

    ScreenInsets insets() {
        WindowInsetsCompat windowInsets = null;
        try {
            windowInsets = ViewCompat.getRootWindowInsets(activity.getWindow().getDecorView());
        } catch (RuntimeException error) {
            windowInsets = null;
        }
        int statusTop = systemDimension("status_bar_height");
        int navigationBottom = systemDimension("navigation_bar_height");
        int imeBottom = 0;
        int left = 0;
        int right = 0;
        int top = statusTop;
        int bottom = navigationBottom;
        if (windowInsets != null) {
            Insets statusBars = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets navigationBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets cutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout());
            if (statusBars.top > 0 || !windowInsets.isVisible(WindowInsetsCompat.Type.statusBars())) {
                statusTop = statusBars.top;
            }
            if (navigationBars.bottom > 0
                    || !windowInsets.isVisible(WindowInsetsCompat.Type.navigationBars())) {
                navigationBottom = navigationBars.bottom;
            }
            imeBottom = ime.bottom;
            left = Math.max(systemBars.left, cutout.left);
            right = Math.max(systemBars.right, cutout.right);
            top = Math.max(statusTop, Math.max(systemBars.top, cutout.top));
            bottom = Math.max(navigationBottom, Math.max(systemBars.bottom, cutout.bottom));
        }
        return ScreenInsets.of(statusTop, navigationBottom, imeBottom, left, right, top, bottom);
    }

    void refresh() {
        refresh(null);
    }

    void refresh(BaseFragment surface) {
        if (!surfaceAllowed(surface)) {
            surfaceAllowed = false;
            paused = true;
            setVisibility(GONE);
            pauseViews();
            return;
        }
        surfaceAllowed = true;
        List<PluginOverlayRegistry.Entry> entries = runtime.overlays().entries();
        if (entries.isEmpty()) {
            clearViews();
            setVisibility(GONE);
            return;
        }
        PluginRuntime pluginRuntime = PluginRuntime.peek();
        Map<String, PluginOverlayRegistry.Entry> allowed = new LinkedHashMap<>();
        for (PluginOverlayRegistry.Entry entry : entries) {
            PluginContext plugin = pluginRuntime != null
                    ? pluginRuntime.pluginContext(entry.pluginId())
                    : null;
            if (plugin == null || !plugin.permissions().isGranted(Permissions.UI_OVERLAY)) {
                continue;
            }
            allowed.put(entry.pluginId() + '/' + entry.spec().id(), entry);
        }
        if (allowed.isEmpty()) {
            clearViews();
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        if (paused) {
            paused = false;
            resumeViews();
        }
        Iterator<Map.Entry<String, PluginOverlayView>> iterator = views.entrySet().iterator();
        while (iterator.hasNext()) {
            if (!allowed.containsKey(iterator.next().getKey())) {
                removeView(iterator.next().getValue());
                iterator.remove();
            }
        }
        boolean added = false;
        for (Map.Entry<String, PluginOverlayRegistry.Entry> target : allowed.entrySet()) {
            if (views.containsKey(target.getKey())) {
                continue;
            }
            PluginOverlayView view = new PluginOverlayView(this, target.getValue());
            views.put(target.getKey(), view);
            addView(view);
            if (!paused) {
                view.onResume();
            }
            added = true;
        }
        if (added) {
            bringToFront();
            post(this::applySizes);
        } else {
            applySizes();
        }
    }

    void pause() {
        if (paused) {
            return;
        }
        paused = true;
        setVisibility(GONE);
        pauseViews();
    }

    void resume() {
        paused = false;
    }

    void onThemeChanged() {
        for (PluginOverlayView view : views.values()) {
            view.onThemeChanged();
        }
    }

    void destroy() {
        clearViews();
        setVisibility(GONE);
    }

    void dismiss(String pluginId, String overlayId) {
        runtime.dismiss(pluginId, overlayId);
    }

    void reload(String pluginId, String overlayId) {
        PluginOverlayView view = views.get(pluginId + '/' + overlayId);
        if (view != null) {
            view.reload();
        }
    }

    private void pauseViews() {
        for (PluginOverlayView view : views.values()) {
            view.onPause();
        }
    }

    private void resumeViews() {
        for (PluginOverlayView view : views.values()) {
            view.onResume();
        }
    }

    private void applySizes() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        ScreenInsets current = insets();
        for (PluginOverlayView view : views.values()) {
            view.setLayoutSizes(width, height, current);
        }
    }

    private void clearViews() {
        for (View view : new ArrayList<>(views.values())) {
            removeView(view);
        }
        views.clear();
    }

    private boolean surfaceAllowed(BaseFragment surface) {
        if (activity.isFinishing() || !LaunchActivity.isResumed) {
            return false;
        }
        BaseFragment fragment = surface != null
                ? surface
                : LaunchActivity.getLastFragmentIncludeMainTabs();
        if (fragment == null) {
            return !SharedConfig.appLocked && UserConfig.getActivatedAccountsCount() > 0;
        }
        boolean secret = fragment instanceof ChatActivity
                && (((ChatActivity) fragment).isSecretChat()
                || DialogObject.isEncryptedDialog(((ChatActivity) fragment).getDialogId()));
        boolean preview = fragment.isInPreviewMode() || fragment.getInPassivePreviewMode();
        int account = fragment.getCurrentAccount();
        boolean accountActivated = UserConfig.isValidAccount(account)
                && UserConfig.getInstance(account).isClientActivated();
        return PluginScreenPolicy.allows(
                fragment.getClass().getName(),
                SharedConfig.appLocked,
                UserConfig.getActivatedAccountsCount(),
                accountActivated,
                secret,
                preview);
    }

    private int systemDimension(String name) {
        int id = getResources().getIdentifier(name, "dimen", "android");
        return id == 0 ? 0 : getResources().getDimensionPixelSize(id);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width != oldWidth || height != oldHeight) {
            post(this::applySizes);
        }
    }
}
