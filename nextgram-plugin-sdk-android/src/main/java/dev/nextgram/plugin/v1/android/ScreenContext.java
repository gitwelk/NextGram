/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import android.content.Context;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.host.AppearanceHost;

/**
 * Host state and actions available while a plugin screen is attached.
 */
public interface ScreenContext {

    Context context();

    PluginContext plugin();

    AppearanceHost appearance();

    int account();

    ScreenKey screenKey();

    ScreenInsets insets();

    float density();

    float fontScale();

    boolean isDark();

    void requestLayout();

    void requestClose();

    Navigation navigation();
}
