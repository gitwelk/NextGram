package org.telegram.messenger;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

public final class AvatarShape {

    public static final int CIRCLE = 0;
    public static final int SQUIRCLE = 1;
    public static final int ROUNDED = 2;
    public static final int SQUARE = 3;
    public static final int EXTRA_SMALL = 4;
    public static final int SMALL = 5;
    public static final int MEDIUM = 6;
    public static final int LARGE = 7;
    public static final int EXTRA_LARGE = 8;
    public static final int ARCH = 9;
    public static final int LEAF = 10;
    public static final int DIAMOND = 11;
    public static final int PENTAGON = 12;
    public static final int HEXAGON = 13;
    public static final int FLOWER = 14;
    public static final int COOKIE = 15;
    public static final int CLOVER = 16;
    public static final int BURST = 17;

    public static final int MAX_SHAPE = BURST;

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

    public static boolean isPathShape() {
        return isPathShape(shape);
    }

    public static int radiusFor(int size) {
        if (isPathShape(shape)) {
            return 0;
        }
        float[] radii = radiiFor(size);
        float result = 0;
        for (float radius : radii) {
            result = Math.max(result, radius);
        }
        return Math.round(result);
    }

    public static int[] applyToRadii(int[] radii, int width, int height, boolean avatar) {
        if (!avatar || shape == CIRCLE || radii == null) {
            return radii;
        }
        if (isPathShape(shape)) {
            return new int[4];
        }
        int size = Math.min(width, height);
        float[] values = radiiFor(size);
        return new int[]{
                Math.round(values[0]),
                Math.round(values[1]),
                Math.round(values[2]),
                Math.round(values[3])
        };
    }

    public static Path pathFor(float left, float top, float right, float bottom) {
        Path path = new Path();
        float width = right - left;
        float height = bottom - top;
        if (width <= 0 || height <= 0) {
            return path;
        }
        float cx = left + width / 2f;
        float cy = top + height / 2f;
        float rx = width / 2f;
        float ry = height / 2f;
        switch (shape) {
            case CIRCLE:
                path.addCircle(cx, cy, Math.min(rx, ry), Path.Direction.CW);
                break;
            case DIAMOND:
                addPolygon(path, cx, cy, rx, ry, 4, -90f);
                break;
            case PENTAGON:
                addPolygon(path, cx, cy, rx, ry, 5, -90f);
                break;
            case HEXAGON:
                addPolygon(path, cx, cy, rx, ry, 6, -90f);
                break;
            case FLOWER:
                addRadial(path, cx, cy, rx, ry, 6, 0.78f, 0.22f);
                break;
            case COOKIE:
                addRadial(path, cx, cy, rx, ry, 12, 0.94f, 0.06f);
                break;
            case CLOVER:
                addClover(path, cx, cy, rx, ry);
                break;
            case BURST:
                addBurst(path, cx, cy, rx, ry, 12, 0.78f);
                break;
            default:
                RectF rect = new RectF(left, top, right, bottom);
                float[] corners = radiiFor(Math.min(width, height));
                float[] radii = new float[8];
                for (int i = 0; i < 4; i++) {
                    radii[i * 2] = corners[i];
                    radii[i * 2 + 1] = corners[i];
                }
                path.addRoundRect(rect, radii, Path.Direction.CW);
                break;
        }
        path.close();
        return path;
    }

    public static void drawBackground(Canvas canvas, float size, Paint paint) {
        canvas.drawPath(pathFor(0, 0, size, size), paint);
    }

    public static void clip(Canvas canvas, float left, float top, float right, float bottom) {
        canvas.clipPath(pathFor(left, top, right, bottom));
    }

    private static boolean isPathShape(int value) {
        switch (value) {
            case ARCH:
            case LEAF:
            case DIAMOND:
            case PENTAGON:
            case HEXAGON:
            case FLOWER:
            case COOKIE:
            case CLOVER:
            case BURST:
                return true;
            default:
                return false;
        }
    }

    private static float[] radiiFor(float size) {
        switch (shape) {
            case SQUIRCLE:
                return corners(size * 0.32f);
            case ROUNDED:
                return corners(size * 0.18f);
            case SQUARE:
                return corners(0f);
            case EXTRA_SMALL:
                return corners(size * 0.06f);
            case SMALL:
                return corners(size * 0.12f);
            case MEDIUM:
                return corners(size * 0.2f);
            case LARGE:
                return corners(size * 0.28f);
            case EXTRA_LARGE:
                return corners(size * 0.4f);
            case ARCH:
                return new float[]{size * 0.5f, size * 0.5f, size * 0.06f, size * 0.06f};
            case LEAF:
                return new float[]{size * 0.5f, size * 0.08f, size * 0.5f, size * 0.08f};
            case CIRCLE:
                return corners(size * 0.5f);
            default:
                return corners(0f);
        }
    }

    private static float[] corners(float radius) {
        return new float[]{radius, radius, radius, radius};
    }

    private static void addPolygon(Path path, float cx, float cy, float rx, float ry, int points, float startAngle) {
        for (int i = 0; i < points; i++) {
            double angle = Math.toRadians(startAngle + 360.0 * i / points);
            float x = cx + rx * (float) Math.cos(angle);
            float y = cy + ry * (float) Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
    }

    private static void addRadial(Path path, float cx, float cy, float rx, float ry, int petals, float base, float amplitude) {
        int steps = petals * 12;
        for (int i = 0; i <= steps; i++) {
            double angle = 2 * Math.PI * i / steps;
            float scale = base + amplitude * (float) Math.cos(petals * angle);
            float x = cx + rx * scale * (float) Math.cos(angle);
            float y = cy + ry * scale * (float) Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
    }

    private static void addClover(Path path, float cx, float cy, float rx, float ry) {
        int steps = 96;
        for (int i = 0; i <= steps; i++) {
            double angle = 2 * Math.PI * i / steps;
            float scale = 0.72f + 0.28f * (float) Math.abs(Math.cos(2 * angle));
            float x = cx + rx * scale * (float) Math.cos(angle);
            float y = cy + ry * scale * (float) Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
    }

    private static void addBurst(Path path, float cx, float cy, float rx, float ry, int spikes, float inner) {
        int points = spikes * 2;
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            float scale = i % 2 == 0 ? 1f : inner;
            float x = cx + rx * scale * (float) Math.cos(angle);
            float y = cy + ry * scale * (float) Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
    }

    private static int clamp(int value) {
        return Math.max(CIRCLE, Math.min(MAX_SHAPE, value));
    }

    private AvatarShape() {
    }
}
