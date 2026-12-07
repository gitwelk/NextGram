/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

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
