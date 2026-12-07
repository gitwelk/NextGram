/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

public final class AppEvent {

    public enum Type {
        START,
        RESUME,
        PAUSE,
        STOP
    }

    private final Type type;
    private final long timestamp;

    public AppEvent(Type type, long timestamp) {
        this.type = type;
        this.timestamp = timestamp;
    }

    public Type type() {
        return type;
    }

    public long timestamp() {
        return timestamp;
    }
}
