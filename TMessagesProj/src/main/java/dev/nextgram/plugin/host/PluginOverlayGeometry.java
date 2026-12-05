package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.android.OverlayAnchor;

/**
 * Pure overlay placement math: anchors, screen clamping and corner selection. Kept free
 * of Android types so it is covered by host JVM tests.
 */
public final class PluginOverlayGeometry {

    private PluginOverlayGeometry() {
    }

    public static int clamp(int value, int min, int max) {
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static int clampOrigin(
            int origin,
            int size,
            int boundsSize,
            int startInset,
            int endInset
    ) {
        int min = Math.max(0, startInset);
        int max = Math.max(min, boundsSize - Math.max(0, endInset) - size);
        return clamp(origin, min, max);
    }

    public static int anchorX(
            OverlayAnchor anchor,
            boolean rtl,
            int size,
            int boundsWidth,
            int startInset,
            int endInset,
            int margin
    ) {
        int leading = Math.max(0, startInset) + Math.max(0, margin);
        int trailing = Math.max(0, endInset) + Math.max(0, margin);
        boolean start = anchor == OverlayAnchor.TOP_START || anchor == OverlayAnchor.BOTTOM_START;
        boolean end = anchor == OverlayAnchor.TOP_END || anchor == OverlayAnchor.BOTTOM_END;
        if (anchor == OverlayAnchor.CENTER) {
            return clamp((boundsWidth - size) / 2, 0, Math.max(0, boundsWidth - size));
        }
        if (start) {
            return rtl ? Math.max(0, boundsWidth - size - trailing) : leading;
        }
        if (end) {
            return rtl ? leading : Math.max(0, boundsWidth - size - trailing);
        }
        return leading;
    }

    public static int anchorY(
            OverlayAnchor anchor,
            int size,
            int boundsHeight,
            int topInset,
            int bottomInset,
            int margin
    ) {
        int top = Math.max(0, topInset) + Math.max(0, margin);
        int bottom = Math.max(0, bottomInset) + Math.max(0, margin);
        boolean topAnchor = anchor == OverlayAnchor.TOP_START || anchor == OverlayAnchor.TOP_END;
        boolean bottomAnchor = anchor == OverlayAnchor.BOTTOM_START
                || anchor == OverlayAnchor.BOTTOM_END;
        if (anchor == OverlayAnchor.CENTER) {
            return clamp((boundsHeight - size) / 2, 0, Math.max(0, boundsHeight - size));
        }
        if (topAnchor) {
            return top;
        }
        if (bottomAnchor) {
            return Math.max(0, boundsHeight - size - bottom);
        }
        return top;
    }
}
