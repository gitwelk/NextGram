package dev.nextgram.plugin.host;

import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import org.telegram.ui.ActionBar.BaseFragment;

import java.util.List;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;

public final class PluginSlotHost extends LinearLayout {

    public static final class Placement {
        private final int gravity;
        private final int width;
        private final int topMargin;
        private final int bottomMargin;
        private final int startMargin;
        private final int endMargin;

        private Placement(
                int gravity,
                int width,
                int topMargin,
                int bottomMargin,
                int startMargin,
                int endMargin
        ) {
            this.gravity = gravity;
            this.width = width;
            this.topMargin = topMargin;
            this.bottomMargin = bottomMargin;
            this.startMargin = startMargin;
            this.endMargin = endMargin;
        }

        public static Placement top(int topMarginPx) {
            return new Placement(
                    Gravity.TOP,
                    LayoutParams.MATCH_PARENT,
                    topMarginPx,
                    0,
                    0,
                    0);
        }

        public static Placement bottom(int bottomMarginPx) {
            return new Placement(
                    Gravity.BOTTOM,
                    LayoutParams.MATCH_PARENT,
                    0,
                    bottomMarginPx,
                    0,
                    0);
        }

        public static Placement navigationStart(int bottomMarginPx) {
            return new Placement(
                    Gravity.START | Gravity.BOTTOM,
                    LayoutParams.WRAP_CONTENT,
                    0,
                    bottomMarginPx,
                    0,
                    0);
        }

        public static Placement navigationEnd(int bottomMarginPx) {
            return new Placement(
                    Gravity.END | Gravity.BOTTOM,
                    LayoutParams.WRAP_CONTENT,
                    0,
                    bottomMarginPx,
                    0,
                    0);
        }
    }

    private final BaseFragment fragment;
    private final ViewGroup parent;
    private final SlotKey slotKey;
    private final Placement placement;
    private boolean attached;

    private PluginSlotHost(
            BaseFragment fragment,
            ViewGroup parent,
            SlotKey slotKey,
            Placement placement
    ) {
        super(parent.getContext());
        this.fragment = fragment;
        this.parent = parent;
        this.slotKey = slotKey;
        this.placement = placement;
        setOrientation(VERTICAL);
        setClickable(false);
    }

    public static PluginSlotHost attach(
            BaseFragment fragment,
            ViewGroup parent,
            SlotKey slotKey,
            Placement placement
    ) {
        if (fragment == null || parent == null || slotKey == null || placement == null
                || !PluginScreenCatalogue.isAttached(slotKey)) {
            return null;
        }
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()
                || runtime.slots().contributions(slotKey).isEmpty()) {
            return null;
        }
        PluginSlotHost host = new PluginSlotHost(fragment, parent, slotKey, placement);
        host.refresh();
        return host.isAttached() ? host : null;
    }

    public void refresh() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null || !runtime.overridesEnabled()) {
            detach();
            return;
        }
        List<PluginSlotRegistry.Entry> entries = runtime.slots().contributions(slotKey);
        if (entries.isEmpty()) {
            detach();
            return;
        }
        disposeContributions();
        removeAllViews();
        PluginRuntime pluginRuntime = PluginRuntime.peek();
        for (PluginSlotRegistry.Entry entry : entries) {
            PluginContext plugin = pluginRuntime != null
                    ? pluginRuntime.pluginContext(entry.pluginId())
                    : null;
            if (plugin == null || !granted(plugin)) {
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
            int childWidth = placement.width == LayoutParams.MATCH_PARENT
                    ? LayoutParams.MATCH_PARENT
                    : LayoutParams.WRAP_CONTENT;
            addView(view, new LayoutParams(childWidth, height));
        }
        if (getChildCount() == 0) {
            detach();
        } else if (!attached) {
            parent.addView(this, layoutParams());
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
        disposeContributions();
        removeAllViews();
    }

    private void disposeContributions() {
        PluginScreenRuntime runtime = PluginScreenRuntime.peek();
        if (runtime == null) {
            return;
        }
        for (PluginSlotRegistry.Entry entry : runtime.slots().contributions(slotKey)) {
            SlotContribution contribution = entry.contribution();
            if (contribution instanceof dev.nextgram.plugin.ui.DeclarativeSlotAdapter) {
                ((dev.nextgram.plugin.ui.DeclarativeSlotAdapter) contribution).dispose();
            }
        }
    }

    private boolean granted(PluginContext plugin) {
        for (String permission : PluginScreenCatalogue.slotPermissions(slotKey)) {
            if (!plugin.permissions().isGranted(permission)) {
                return false;
            }
        }
        return true;
    }

    private FrameLayout.LayoutParams layoutParams() {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                placement.width,
                LayoutParams.WRAP_CONTENT,
                placement.gravity);
        params.topMargin = placement.topMargin;
        params.bottomMargin = placement.bottomMargin;
        params.setMarginStart(placement.startMargin);
        params.setMarginEnd(placement.endMargin);
        return params;
    }
}
