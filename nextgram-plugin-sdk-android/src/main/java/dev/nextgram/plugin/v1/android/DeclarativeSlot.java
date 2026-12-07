/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

/**
 * A host-rendered slot contribution.
 */
public interface DeclarativeSlot {

    String id();

    UiNode createTree(SlotContext context);

    SlotSpec spec();

    void onAction(String action, String nodeKey, Object value);
}
