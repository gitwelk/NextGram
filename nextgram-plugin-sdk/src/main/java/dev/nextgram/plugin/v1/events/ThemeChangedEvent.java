/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class ThemeChangedEvent implements Event {

    private final String themeId;
    private final boolean dark;
    private final long timestamp;

    public ThemeChangedEvent(String themeId, boolean dark, long timestamp) {
        this.themeId = themeId;
        this.dark = dark;
        this.timestamp = timestamp;
    }

    public String themeId() {
        return themeId;
    }

    public boolean dark() {
        return dark;
    }

    @Override
    public int account() {
        return -1;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
