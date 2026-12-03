package dev.nextgram.plugin.v1.android;

import android.view.View;

/**
 * A view contributed to a host insertion point.
 */
public interface SlotContribution {

    /** Stable contribution identifier. */
    String id();

    View createView(SlotContext context);

    SlotSpec spec();
}
