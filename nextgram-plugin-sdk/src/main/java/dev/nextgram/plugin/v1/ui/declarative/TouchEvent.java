/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class TouchEvent {

    public enum Action {
        DOWN,
        MOVE,
        UP,
        CANCEL,
        SWIPE,
        DOUBLE_TAP,
        LONG_PRESS
    }

    public enum SwipeDirection {
        START,
        END,
        UP,
        DOWN
    }

    private final Action action;
    private final double x;
    private final double y;
    private final float pressure;
    private final SwipeDirection direction;
    private final double velocity;

    private TouchEvent(
            Action action,
            double x,
            double y,
            float pressure,
            SwipeDirection direction,
            double velocity
    ) {
        this.action = action;
        this.x = x;
        this.y = y;
        this.pressure = pressure;
        this.direction = direction;
        this.velocity = velocity;
    }

    public static TouchEvent phase(Action action, double x, double y, float pressure) {
        return new TouchEvent(action, x, y, pressure, null, 0);
    }

    public static TouchEvent swipe(
            SwipeDirection direction, double velocity, double x, double y, float pressure) {
        return new TouchEvent(Action.SWIPE, x, y, pressure, direction, velocity);
    }

    public static TouchEvent doubleTap(double x, double y, float pressure) {
        return new TouchEvent(Action.DOUBLE_TAP, x, y, pressure, null, 0);
    }

    public static TouchEvent longPress(double x, double y, float pressure) {
        return new TouchEvent(Action.LONG_PRESS, x, y, pressure, null, 0);
    }

    public Action action() {
        return action;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public float pressure() {
        return pressure;
    }

    public SwipeDirection direction() {
        return direction;
    }

    public double velocity() {
        return velocity;
    }

    public String actionName() {
        switch (action) {
            case DOUBLE_TAP:
                return "doubleTap";
            case LONG_PRESS:
                return "longPress";
            default:
                return action.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public String toJson() {
        StringBuilder json = new StringBuilder(96);
        json.append("{\"action\":\"").append(actionName()).append('"');
        json.append(",\"x\":").append(number(x));
        json.append(",\"y\":").append(number(y));
        json.append(",\"pressure\":").append(pressureJson());
        if (direction != null) {
            json.append(",\"direction\":\"")
                    .append(direction.name().toLowerCase(java.util.Locale.ROOT))
                    .append('"');
            json.append(",\"velocity\":").append(number(velocity));
        }
        json.append('}');
        return json.toString();
    }

    private static String number(double value) {
        if (!Double.isFinite(value)) {
            return "0";
        }
        return Double.toString(value);
    }

    private String pressureJson() {
        if (!Float.isFinite(pressure)) {
            return "0";
        }
        return Float.toString(pressure);
    }
}
