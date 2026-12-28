/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

public interface SettingsScreen {

    CharSequence title();

    SettingsSpec build(SettingsContext context);

    void onChanged(String key);

    default void onAction(String action, String nodeKey, Object value) {
        if (action != null && !action.isEmpty()) {
            onChanged(action);
        }
    }
}
