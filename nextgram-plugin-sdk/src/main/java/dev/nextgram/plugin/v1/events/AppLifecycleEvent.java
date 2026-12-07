/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.AppEvent;

public final class AppLifecycleEvent implements Event {

    private final AppEvent.Type type;
    private final long timestamp;

    public AppLifecycleEvent(AppEvent.Type type, long timestamp) {
        this.type = type;
        this.timestamp = timestamp;
    }

    public AppEvent.Type type() {
        return type;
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
