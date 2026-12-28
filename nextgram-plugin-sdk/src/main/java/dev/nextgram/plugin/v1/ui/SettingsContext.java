/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPreferences;
import dev.nextgram.plugin.v1.PluginUi;

public interface SettingsContext {

    PluginContext plugin();

    PluginPreferences preferences();

    PluginUi ui();

    default void refresh() {
    }

    default void close() {
    }

    default void openChat(long dialogId) {
    }
}
