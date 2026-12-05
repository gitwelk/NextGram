package dev.nextgram.plugin.ui;

import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

import dev.nextgram.plugin.v1.ui.declarative.TouchEvent;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

final class PluginNodeTouch implements View.OnTouchListener {

    interface Dispatcher {
        void dispatch(String action, String nodeKey, Object value);
    }

    private static final long MOVE_INTERVAL_MS = 50;
    private static final float MIN_SWIPE_DP = 24;

    private final UiNode node;
    private final Dispatcher dispatcher;
    private final GestureDetector detector;
    private final float density;
    private final boolean genericTap;
    private boolean tracking;
    private boolean longPressed;
    private float downAlpha;
    private long lastMove;

    private PluginNodeTouch(
            View view, UiNode node, Dispatcher dispatcher, boolean genericTap) {
        this.node = node;
        this.dispatcher = dispatcher;
        this.density = view.getResources().getDisplayMetrics().density;
        this.genericTap = genericTap;
        this.detector = new GestureDetector(view.getContext(),
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onSingleTapUp(MotionEvent event) {
                        if (genericTap && !hasText(node.onDoubleTap())) {
                            dispatch(node.action(), TouchEvent.phase(
                                    TouchEvent.Action.UP, dp(event.getX()), dp(event.getY()),
                                    event.getPressure()));
                        }
                        return true;
                    }

                    @Override
                    public boolean onSingleTapConfirmed(MotionEvent event) {
                        if (genericTap && hasText(node.onDoubleTap())) {
                            dispatch(node.action(), TouchEvent.phase(
                                    TouchEvent.Action.UP, dp(event.getX()), dp(event.getY()),
                                    event.getPressure()));
                        }
                        return true;
                    }

                    @Override
                    public void onLongPress(MotionEvent event) {
                        longPressed = true;
                        if (hasText(node.onLongPress())) {
                            dispatch(node.onLongPress(), TouchEvent.longPress(
                                    dp(event.getX()), dp(event.getY()), event.getPressure()));
                        }
                        PluginHaptics.play(view, node.longPressHaptic());
                    }

                    @Override
                    public boolean onDoubleTap(MotionEvent event) {
                        if (hasText(node.onDoubleTap())) {
                            dispatch(node.onDoubleTap(), TouchEvent.doubleTap(
                                    dp(event.getX()), dp(event.getY()), event.getPressure()));
                        }
                        return true;
                    }

                    @Override
                    public boolean onFling(
                            MotionEvent start, MotionEvent end, float velocityX, float velocityY) {
                        if (!hasText(node.onSwipe())) {
                            return false;
                        }
                        float travel = (float) Math.hypot(
                                end.getX() - start.getX(), end.getY() - start.getY());
                        if (travel < MIN_SWIPE_DP * density) {
                            return false;
                        }
                        TouchEvent.SwipeDirection direction = swipeDirection(
                                view, velocityX, velocityY);
                        double velocity = Math.hypot(velocityX, velocityY) / density;
                        dispatch(node.onSwipe(), TouchEvent.swipe(
                                direction, velocity,
                                dp(end.getX()), dp(end.getY()), end.getPressure()));
                        return true;
                    }
                });
    }

    static void apply(View view, UiNode node, Dispatcher dispatcher) {
        if (view == null || node == null) {
            return;
        }
        if ("canvas".equals(node.type())) {
            return;
        }
        boolean form = isFormType(node.type());
        boolean button = "button".equals(node.type()) || "iconButton".equals(node.type());
        boolean genericTap = !form && !button && hasText(node.action());
        boolean gestures = hasText(node.onSwipe())
                || hasText(node.onDoubleTap())
                || hasText(node.onTouch());
        boolean needsTouch = gestures
                || genericTap
                || hasText(node.onLongPress())
                || node.haptic() != null
                || node.longPressHaptic() != null
                || node.press() != null;
        if (!needsTouch) {
            return;
        }
        if (!view.isClickable()) {
            view.setClickable(true);
            if (!button) {
                view.setSoundEffectsEnabled(false);
            }
        }
        if (node.haptic() != null || node.longPressHaptic() != null) {
            view.setHapticFeedbackEnabled(false);
        }
        view.setOnTouchListener(new PluginNodeTouch(view, node, dispatcher, genericTap));
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            tracking = inside(view, event);
            longPressed = false;
            lastMove = 0;
            if (!tracking) {
                return false;
            }
            if (node.press() != null) {
                downAlpha = view.getAlpha();
                PluginNodeMotion.pressDown(view, node.press());
            }
        }
        if (!tracking) {
            return false;
        }
        detector.onTouchEvent(event);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                dispatchTouch(TouchEvent.Action.DOWN, event);
                break;
            case MotionEvent.ACTION_MOVE:
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastMove >= MOVE_INTERVAL_MS) {
                    lastMove = now;
                    dispatchTouch(TouchEvent.Action.MOVE, event);
                }
                break;
            case MotionEvent.ACTION_UP:
                dispatchTouch(TouchEvent.Action.UP, event);
                if (!longPressed) {
                    PluginHaptics.play(view, node.haptic());
                }
                restorePress(view);
                break;
            case MotionEvent.ACTION_CANCEL:
                dispatchTouch(TouchEvent.Action.CANCEL, event);
                restorePress(view);
                break;
            default:
                break;
        }
        return false;
    }

    private void restorePress(View view) {
        if (node.press() != null) {
            PluginNodeMotion.pressUp(view, node.press(), downAlpha);
        }
    }

    private void dispatchTouch(TouchEvent.Action action, MotionEvent event) {
        if (!hasText(node.onTouch())) {
            return;
        }
        dispatch(node.onTouch(), TouchEvent.phase(
                action, dp(event.getX()), dp(event.getY()), event.getPressure()));
    }

    private void dispatch(String action, TouchEvent value) {
        if (hasText(action) && dispatcher != null) {
            dispatcher.dispatch(action, node.key(), value);
        }
    }

    private static TouchEvent.SwipeDirection swipeDirection(
            View view, float velocityX, float velocityY) {
        boolean rtl = view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        if (Math.abs(velocityX) > Math.abs(velocityY)) {
            boolean towardsEnd = rtl ? velocityX < 0 : velocityX > 0;
            return towardsEnd
                    ? TouchEvent.SwipeDirection.END
                    : TouchEvent.SwipeDirection.START;
        }
        return velocityY < 0
                ? TouchEvent.SwipeDirection.UP
                : TouchEvent.SwipeDirection.DOWN;
    }

    private static boolean inside(View view, MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        return x >= 0 && y >= 0 && x <= view.getWidth() && y <= view.getHeight();
    }

    private static boolean isFormType(String type) {
        switch (type.toLowerCase(Locale.ROOT)) {
            case "textfield":
            case "switch":
            case "slider":
            case "select":
            case "checkbox":
                return true;
            default:
                return false;
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isEmpty();
    }

    private float dp(float value) {
        return value / density;
    }
}
