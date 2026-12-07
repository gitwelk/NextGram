/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import android.view.View;

/**
 * A plugin-provided view that replaces a host screen.
 */
public interface PluginScreen {

    View onCreateView(ScreenContext context);

    void onResume();

    void onPause();

    void onDestroyView();

    /**
     * @return true when the plugin handled the back event
     */
    boolean onBackPressed();

    void onThemeChanged();
}
