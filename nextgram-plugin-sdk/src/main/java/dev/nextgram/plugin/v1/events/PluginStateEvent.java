/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class PluginStateEvent implements Event {

    private final String pluginId;
    private final boolean enabled;
    private final long timestamp;

    public PluginStateEvent(String pluginId, boolean enabled, long timestamp) {
        this.pluginId = pluginId;
        this.enabled = enabled;
        this.timestamp = timestamp;
    }

    public String pluginId() {
        return pluginId;
    }

    public boolean enabled() {
        return enabled;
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
