/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Initial screen corner for a floating overlay. The resolved anchor follows the current
 * layout direction, so start and end edges mirror in RTL.
 */
public enum OverlayAnchor {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END,
    CENTER;

    public static OverlayAnchor of(String id) {
        if (id == null) {
            return BOTTOM_END;
        }
        String normalized = id.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_');
        for (OverlayAnchor anchor : values()) {
            if (anchor.name().equals(normalized)) {
                return anchor;
            }
        }
        return BOTTOM_END;
    }
}
