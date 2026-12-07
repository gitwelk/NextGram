/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Immutable layout specification for a slot contribution.
 */
public final class SlotSpec {

    private static final int WRAP_CONTENT = 0;

    private final int heightDp;
    private final int order;

    private SlotSpec(int heightDp, int order) {
        this.heightDp = heightDp;
        this.order = order;
    }

    /**
     * Creates a spec that lets the host size the slot to its content.
     */
    public static SlotSpec wrapContent() {
        return new SlotSpec(WRAP_CONTENT, 0);
    }

    /**
     * Creates a spec with a fixed height in dp.
     *
     * @throws IllegalArgumentException if {@code dp} is not positive
     */
    public static SlotSpec fixedHeightDp(int dp) {
        if (dp <= 0) {
            throw new IllegalArgumentException("Slot height must be positive");
        }
        return new SlotSpec(dp, 0);
    }

    /**
     * Returns a copy of this spec with the given ordering value.
     */
    public SlotSpec order(int order) {
        return new SlotSpec(heightDp, order);
    }

    /** Fixed height in dp, or 0 for wrap content. */
    public int heightDp() {
        return heightDp;
    }

    /** Ordering value, default 0. */
    public int order() {
        return order;
    }
}
