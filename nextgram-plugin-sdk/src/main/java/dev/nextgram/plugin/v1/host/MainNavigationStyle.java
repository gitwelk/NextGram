/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Objects;

public final class MainNavigationStyle {
    public enum Placement {
        FLOATING,
        DOCKED
    }

    public enum VisualStyle {
        LIQUID_GLASS,
        MATERIAL_3
    }

    public static final int WIDTH_AUTO = 0;
    public static final int WIDTH_FULL = -1;
    public static final int DEFAULT_HEIGHT_DP = 56;
    public static final int DEFAULT_FLOATING_MARGIN_DP = 8;
    public static final int MAX_FLOATING_MARGIN_DP = 24;
    public static final MainNavigationStyle DEFAULT =
            new MainNavigationStyle(WIDTH_AUTO, DEFAULT_HEIGHT_DP, Placement.FLOATING, false);

    private final int widthDp;
    private final int heightDp;
    private final Placement placement;
    private final boolean dragSelectedTab;
    private final VisualStyle visualStyle;
    private final int floatingMarginDp;

    public MainNavigationStyle(int widthDp, int heightDp, Placement placement, boolean dragSelectedTab) {
        this(widthDp, heightDp, placement, dragSelectedTab, VisualStyle.LIQUID_GLASS, DEFAULT_FLOATING_MARGIN_DP);
    }

    public MainNavigationStyle(int widthDp, int heightDp, Placement placement, boolean dragSelectedTab,
                               VisualStyle visualStyle, int floatingMarginDp) {
        if (widthDp != WIDTH_AUTO && widthDp != WIDTH_FULL && (widthDp < 200 || widthDp > 4096)) {
            throw new IllegalArgumentException("Main navigation width must be -1, 0, or 200 to 4096 dp");
        }
        if (heightDp < 48 || heightDp > 120) {
            throw new IllegalArgumentException("Main navigation height must be 48 to 120 dp");
        }
        if (floatingMarginDp < 0 || floatingMarginDp > MAX_FLOATING_MARGIN_DP) {
            throw new IllegalArgumentException("Main navigation floating margin must be 0 to 24 dp");
        }
        this.widthDp = widthDp;
        this.heightDp = heightDp;
        this.placement = Objects.requireNonNull(placement);
        this.dragSelectedTab = dragSelectedTab;
        this.visualStyle = Objects.requireNonNull(visualStyle);
        this.floatingMarginDp = floatingMarginDp;
    }

    public int widthDp() {
        return widthDp;
    }

    public int heightDp() {
        return heightDp;
    }

    public Placement placement() {
        return placement;
    }

    public boolean dragSelectedTab() {
        return dragSelectedTab;
    }

    public VisualStyle visualStyle() {
        return visualStyle;
    }

    public int floatingMarginDp() {
        return floatingMarginDp;
    }
}
