package org.telegram.messenger;

public final class AvatarShape {

    public static final int CIRCLE = 0;
    public static final int SQUIRCLE = 1;
    public static final int ROUNDED = 2;
    public static final int SQUARE = 3;

    private static volatile int shape = CIRCLE;
    private static volatile String owner;

    public static int shape() {
        return shape;
    }

    public static void setShape(String pluginId, int value) {
        owner = pluginId;
        shape = clamp(value);
    }

    public static void reset(String pluginId) {
        if (pluginId != null && pluginId.equals(owner)) {
            owner = null;
            shape = CIRCLE;
        }
    }

    public static void resetAll() {
        owner = null;
        shape = CIRCLE;
    }

    public static int radiusFor(int size) {
        switch (shape) {
            case SQUIRCLE:
                return Math.round(size * 0.32f);
            case ROUNDED:
                return Math.round(size * 0.18f);
            case SQUARE:
                return 0;
            default:
                return size / 2;
        }
    }

    public static int[] applyToRadii(int[] radii, int width, int height, boolean avatar) {
        if (!avatar || shape == CIRCLE || radii == null) {
            return radii;
        }
        int radius = radiusFor(Math.min(width, height));
        return new int[]{radius, radius, radius, radius};
    }

    private static int clamp(int value) {
        return Math.max(CIRCLE, Math.min(SQUARE, value));
    }

    private AvatarShape() {
    }
}
