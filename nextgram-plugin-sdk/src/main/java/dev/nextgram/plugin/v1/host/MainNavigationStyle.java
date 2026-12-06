package dev.nextgram.plugin.v1.host;

import java.util.Objects;

public final class MainNavigationStyle {
    public enum Placement {
        FLOATING,
        DOCKED
    }

    public static final int WIDTH_AUTO = 0;
    public static final int WIDTH_FULL = -1;
    public static final int DEFAULT_HEIGHT_DP = 56;
    public static final MainNavigationStyle DEFAULT =
            new MainNavigationStyle(WIDTH_AUTO, DEFAULT_HEIGHT_DP, Placement.FLOATING, false);

    private final int widthDp;
    private final int heightDp;
    private final Placement placement;
    private final boolean dragSelectedTab;

    public MainNavigationStyle(int widthDp, int heightDp, Placement placement, boolean dragSelectedTab) {
        if (widthDp != WIDTH_AUTO && widthDp != WIDTH_FULL && (widthDp < 200 || widthDp > 4096)) {
            throw new IllegalArgumentException("Main navigation width must be -1, 0, or 200 to 4096 dp");
        }
        if (heightDp < 48 || heightDp > 120) {
            throw new IllegalArgumentException("Main navigation height must be 48 to 120 dp");
        }
        this.widthDp = widthDp;
        this.heightDp = heightDp;
        this.placement = Objects.requireNonNull(placement);
        this.dragSelectedTab = dragSelectedTab;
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
}
