/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

/**
 * A host-rendered floating layer. The host owns attachment, z-order, gestures, drag
 * position persistence, protected surfaces and lifecycle; the plugin supplies a tree.
 */
public interface DeclarativeOverlay {

    UiNode createTree(OverlayContext context);

    void onAction(String action, String nodeKey, Object value);

    void onGesture(OverlayGesture gesture, float x, float y);

    void onResume();

    void onPause();

    void onThemeChanged();

    void onAttached();

    void onDetached();
}
