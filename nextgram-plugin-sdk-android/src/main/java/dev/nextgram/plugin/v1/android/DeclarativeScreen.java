/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import dev.nextgram.plugin.v1.ui.declarative.UiNode;

/**
 * A host-rendered screen tree. The host owns lifecycle, insets, navigation,
 * back handling and recreation; the plugin supplies a declarative tree.
 */
public interface DeclarativeScreen {

    UiNode createTree(ScreenContext context);

    void onAction(String action, String nodeKey, Object value);

    void onResume();

    void onPause();

    void onDestroy();

    void onThemeChanged();

    boolean onBackPressed();
}
