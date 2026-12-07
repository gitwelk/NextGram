/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Immutable layout and interaction specification for a floating overlay.
 */
public final class OverlaySpec {

    public static final int MAX_SIZE_DP = 480;

    private final String id;
    private final int widthDp;
    private final int heightDp;
    private final int marginDp;
    private final OverlayAnchor anchor;
    private final boolean draggable;

    private OverlaySpec(
            String id,
            int widthDp,
            int heightDp,
            int marginDp,
            OverlayAnchor anchor,
            boolean draggable
    ) {
        this.id = id;
        this.widthDp = widthDp;
        this.heightDp = heightDp;
        this.marginDp = marginDp;
        this.anchor = anchor;
        this.draggable = draggable;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public String id() {
        return id;
    }

    public int widthDp() {
        return widthDp;
    }

    public int heightDp() {
        return heightDp;
    }

    public int marginDp() {
        return marginDp;
    }

    public OverlayAnchor anchor() {
        return anchor;
    }

    public boolean draggable() {
        return draggable;
    }

    public static final class Builder {

        private final String id;
        private int widthDp = 72;
        private int heightDp = 72;
        private int marginDp = 16;
        private OverlayAnchor anchor = OverlayAnchor.BOTTOM_END;
        private boolean draggable = true;

        private Builder(String id) {
            this.id = id;
        }

        public Builder sizeDp(int width, int height) {
            this.widthDp = width;
            this.heightDp = height;
            return this;
        }

        public Builder marginDp(int margin) {
            this.marginDp = margin;
            return this;
        }

        public Builder anchor(OverlayAnchor value) {
            this.anchor = value != null ? value : OverlayAnchor.BOTTOM_END;
            return this;
        }

        public Builder draggable(boolean value) {
            this.draggable = value;
            return this;
        }

        public OverlaySpec build() {
            if (id == null || id.trim().isEmpty()) {
                throw new IllegalArgumentException("Overlay id is required");
            }
            String trimmed = id.trim();
            if (widthDp <= 0 || widthDp > MAX_SIZE_DP) {
                throw new IllegalArgumentException("Overlay width must be 1.." + MAX_SIZE_DP + " dp");
            }
            if (heightDp <= 0 || heightDp > MAX_SIZE_DP) {
                throw new IllegalArgumentException("Overlay height must be 1.." + MAX_SIZE_DP + " dp");
            }
            if (marginDp < 0 || marginDp > 256) {
                throw new IllegalArgumentException("Overlay margin must be 0..256 dp");
            }
            return new OverlaySpec(trimmed, widthDp, heightDp, marginDp, anchor, draggable);
        }
    }
}
