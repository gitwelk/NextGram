package dev.nextgram.plugin.host;

import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.telegram.ui.ActionBar.BaseFragment;

import java.util.List;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;

public final class PluginSlotHost extends LinearLayout {

    private final BaseFragment fragment;
    private final ViewGroup parent;
    private final SlotKey slotKey;
    private boolean attached;

    private PluginSlotHost(BaseFragment fragment, ViewGroup parent, SlotKey slotKey) {
        super(parent.getContext());
        this.fragment = fragment;
        this.parent = parent;
        this.slotKey = slotKey;
        setOrientation(VERTICAL);
        setClickable(false);
    }

    public static PluginSlotHost attach(BaseFragment fragment, ViewGroup parent, ScreenKey key) {
        SlotKey slotKey = slotKeyFor(key);
        if (fragment == null || parent == null || slotKey == null) {
            return null;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()
                || runtime.slots().contributions(slotKey).isEmpty()) {
            return null;
        }
        PluginSlotHost host = new PluginSlotHost(fragment, parent, slotKey);
        host.refresh();
        return host.isAttached() ? host : null;
    }

    public void refresh() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()) {
            detach();
            return;
        }
        removeAllViews();
        String permission = permissionFor(slotKey);
        PluginRuntime pluginRuntime = PluginRuntime.peek();
        List<PluginSlotRegistry.Entry> entries = runtime.slots().contributions(slotKey);
        for (PluginSlotRegistry.Entry entry : entries) {
            PluginContext plugin = pluginRuntime != null
                    ? pluginRuntime.pluginContext(entry.pluginId())
                    : null;
            if (plugin == null || !plugin.permissions().isGranted(permission)) {
                continue;
            }
            SlotContribution contribution = entry.contribution();
            SlotSpec spec = PluginGuard.callValue(
                    entry.pluginId(), "slot spec", contribution::spec, null);
            View view = PluginGuard.callValue(
                    entry.pluginId(), "slot view",
                    () -> contribution.createView(new PluginScreenContextImpl.SlotContextImpl(
                            fragment, entry.pluginId(), slotKey)),
                    null);
            if (view == null) {
                Log.w("ngp/" + entry.pluginId(), "Slot contribution returned no view");
                continue;
            }
            if (view.getParent() != null) {
                Log.w("ngp/" + entry.pluginId(), "Slot contribution view already has a parent");
                continue;
            }
            int heightDp = spec != null ? spec.heightDp() : 0;
            int height = heightDp > 0
                    ? Math.round(heightDp * getResources().getDisplayMetrics().density)
                    : LayoutParams.WRAP_CONTENT;
            addView(view, new LayoutParams(LayoutParams.MATCH_PARENT, height));
        }
        if (getChildCount() == 0) {
            detach();
        } else if (!attached) {
            parent.addView(this, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP));
            attached = true;
        }
    }

    public boolean isAttached() {
        return attached;
    }

    public void detach() {
        if (attached) {
            parent.removeView(this);
            attached = false;
        }
        removeAllViews();
    }

    private static SlotKey slotKeyFor(ScreenKey key) {
        if (ScreenKey.CHAT_LIST.equals(key)) {
            return SlotKey.CHAT_LIST_HEADER;
        }
        if (ScreenKey.SETTINGS.equals(key)) {
            return SlotKey.SETTINGS_HEADER;
        }
        return null;
    }

    private static String permissionFor(SlotKey key) {
        return SlotKey.CHAT_LIST_HEADER.equals(key)
                ? Permissions.UI_CHATLIST
                : Permissions.UI_SETTINGS;
    }
}
