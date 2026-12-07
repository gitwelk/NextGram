/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.internal;

public interface ThemeFacade {

    int color(String key, int fallback);

    boolean isDark();

    void onThemeChanged();
}
