/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

/**
 * Base class for plugin settings screens that do not react to individual changes.
 */
public abstract class AbstractSettingsScreen implements SettingsScreen {

    @Override
    public void onChanged(String key) {
    }
}
