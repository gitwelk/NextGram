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
 * Host state available while a slot contribution view is created.
 */
public interface SlotContext {

    Context context();

    PluginContext plugin();

    AppearanceHost appearance();

    int account();

    SlotKey slotKey();
}
