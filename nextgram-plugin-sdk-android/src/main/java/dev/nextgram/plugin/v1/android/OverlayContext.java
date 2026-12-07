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
 * Host state available while a floating overlay is attached.
 */
public interface OverlayContext {

    Context context();

    PluginContext plugin();

    AppearanceHost appearance();

    int account();

    OverlaySpec spec();

    ScreenInsets insets();

    float density();

    float fontScale();

    boolean isDark();

    int widthPx();

    int heightPx();

    void requestLayout();

    void requestClose();
}
