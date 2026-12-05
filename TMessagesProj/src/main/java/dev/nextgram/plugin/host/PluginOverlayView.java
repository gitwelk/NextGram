package dev.nextgram.plugin.host;

import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

import dev.nextgram.plugin.ui.DeclarativeOverlayAdapter;
import dev.nextgram.plugin.v1.android.OverlayAnchor;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.android.OverlayGesture;
import dev.nextgram.plugin.v1.android.OverlaySpec;
import dev.nextgram.plugin.v1.android.ScreenInsets;

/**
 * Host-owned gesture surface for one declarative overlay. The view is exactly the size of
 * the overlay, so touches outside its bounds never reach it.
 */
final class PluginOverlayView extends FrameLayout {

    private final PluginOverlayHost host;
    private final PluginOverlayRegistry.Entry entry;
    private final String pluginId;
    private final String overlayId;
    private final float density;
    private final int widthPx;
    private final int heightPx;
    private final int touchSlop;
    private final int longPressTimeout;
    private final FrameLayout content;

    private DeclarativeOverlayAdapter adapter;
    private ScreenInsets insets;
    private int hostWidth;
    private int hostHeight;
    private boolean positioned;
    private boolean attached;

    private boolean pressed;
    private boolean dragging;
    private boolean longPressFired;
    private float downRawX;
    private float downRawY;
    private int startLeft;
    private int startTop;
    private int lastLeft;
    private int lastTop;
    private long lastDragDispatch;

    private final Runnable longPress = () -> {
        if (!pressed || dragging || longPressFired) {
            return;
        }
        longPressFired = true;
        dispatchGesture(OverlayGesture.LONG_PRESS, downRawX, downRawY);
    };

    PluginOverlayView(PluginOverlayHost host, PluginOverlayRegistry.Entry entry) {
        super(host.getContext());
        this.host = host;
        this.entry = entry;
        this.pluginId = entry.pluginId();
        this.overlayId = entry.spec().id();
        this.density = getResources().getDisplayMetrics().density;
        this.widthPx = Math.round(entry.spec().widthDp() * density);
        this.heightPx = Math.round(entry.spec().heightDp() * density);
        this.touchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        this.longPressTimeout = ViewConfiguration.getLongPressTimeout();
        this.insets = host.insets();
        this.hostWidth = host.getWidth();
        this.hostHeight = host.getHeight();
        setClipChildren(false);
        setClickable(false);
        setFocusable(true);
        setElevation(AndroidUtilities.dp(6));
        content = new FrameLayout(getContext());
        content.setClipChildren(false);
        addView(content, new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void setLayoutSizes(int hostWidth, int hostHeight, ScreenInsets insets) {
        this.hostWidth = hostWidth;
        this.hostHeight = hostHeight;
        this.insets = insets;
        if (!positioned) {
            positioned = true;
            resolvePosition();
            createContent();
        } else {
            applyPosition(lastLeft, lastTop, false, true);
        }
    }

    void createContent() {
        destroyContent();
        adapter = new DeclarativeOverlayAdapter(entry.overlay());
        OverlayContext context = new PluginOverlayContextImpl(
                getContext(),
                pluginId,
                entry.spec(),
                insets,
                density,
                getResources().getConfiguration().fontScale,
                Theme.isCurrentThemeDark(),
                widthPx,
                heightPx,
                this::invalidateContent,
                () -> host.dismiss(pluginId, overlayId));
        View view = PluginGuard.callValue(
                pluginId, "overlay view", () -> adapter.createView(context), null);
        content.removeAllViews();
        if (view != null) {
            content.addView(view, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }
    }

    void reload() {
        createContent();
    }

    private void invalidateContent() {
        if (adapter != null) {
            adapter.invalidate();
        }
    }

    void destroyContent() {
        if (adapter != null) {
            adapter.destroy();
            adapter = null;
        }
        content.removeAllViews();
    }

    void onThemeChanged() {
        PluginGuard.call(pluginId, "overlay theme", entry.overlay()::onThemeChanged);
        reload();
    }

    void onResume() {
        PluginGuard.call(pluginId, "overlay resume", entry.overlay()::onResume);
    }

    void onPause() {
        PluginGuard.call(pluginId, "overlay pause", entry.overlay()::onPause);
    }

    private void resolvePosition() {
        float[] stored = host.positions().read(pluginId, overlayId);
        OverlaySpec spec = entry.spec();
        int margin = Math.round(spec.marginDp() * density);
        if (stored != null) {
            applyPosition(
                    Math.round(stored[0] * density),
                    Math.round(stored[1] * density),
                    false,
                    true);
            return;
        }
        OverlayAnchor anchor = spec.anchor();
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        applyPosition(
                PluginOverlayGeometry.anchorX(
                        anchor,
                        rtl,
                        widthPx,
                        hostWidth,
                        insets.left(),
                        insets.right(),
                        margin),
                PluginOverlayGeometry.anchorY(
                        anchor,
                        heightPx,
                        hostHeight,
                        insets.top(),
                        insets.bottom(),
                        margin),
                false,
                false);
    }

    private void applyPosition(int left, int top, boolean persist, boolean writeClamped) {
        int clampedLeft = PluginOverlayGeometry.clampOrigin(
                left, widthPx, hostWidth, insets.left(), insets.right());
        int clampedTop = PluginOverlayGeometry.clampOrigin(
                top, heightPx, hostHeight, insets.top(), insets.bottom());
        lastLeft = clampedLeft;
        lastTop = clampedTop;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(widthPx, heightPx);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.leftMargin = clampedLeft;
        params.topMargin = clampedTop;
        setLayoutParams(params);
        if (persist || (writeClamped && (clampedLeft != left || clampedTop != top))) {
            persistPosition();
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                dragging = false;
                longPressFired = false;
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                startLeft = lastLeft;
                startTop = lastTop;
                removeCallbacks(longPress);
                postDelayed(longPress, longPressTimeout);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && distance(event) > touchSlop) {
                    dragging = true;
                    removeCallbacks(longPress);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
                pressed = false;
                removeCallbacks(longPress);
                if (!dragging && !longPressFired) {
                    dispatchGesture(OverlayGesture.TAP, event.getX(), event.getY());
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                pressed = false;
                removeCallbacks(longPress);
                if (dragging) {
                    persistPosition();
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (dragging) {
                    dragTo(event);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    dragTo(event);
                    dragging = false;
                    persistPosition();
                    dispatchGesture(OverlayGesture.DRAG_END, lastLeft, lastTop);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    persistPosition();
                }
                return false;
            default:
                return true;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!attached) {
            attached = true;
            PluginGuard.call(pluginId, "overlay attach", entry.overlay()::onAttached);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (attached) {
            attached = false;
            PluginGuard.call(pluginId, "overlay detach", entry.overlay()::onDetached);
        }
        super.onDetachedFromWindow();
    }

    private void dragTo(MotionEvent event) {
        if (!entry.spec().draggable()) {
            return;
        }
        int left = startLeft + Math.round(event.getRawX() - downRawX);
        int top = startTop + Math.round(event.getRawY() - downRawY);
        applyPosition(left, top, false, false);
        long now = SystemClock.elapsedRealtime();
        if (now - lastDragDispatch >= 32) {
            lastDragDispatch = now;
            dispatchGesture(OverlayGesture.DRAG, lastLeft, lastTop);
        }
    }

    private void persistPosition() {
        host.positions().write(pluginId, overlayId, lastLeft / density, lastTop / density);
    }

    private float distance(MotionEvent event) {
        float dx = event.getRawX() - downRawX;
        float dy = event.getRawY() - downRawY;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private void dispatchGesture(OverlayGesture gesture, float x, float y) {
        PluginGuard.call(pluginId, "overlay gesture",
                () -> entry.overlay().onGesture(gesture, x, y));
    }
}
