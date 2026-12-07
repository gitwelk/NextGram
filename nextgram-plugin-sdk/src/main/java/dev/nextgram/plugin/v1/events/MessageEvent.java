/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class MessageEvent implements Event {

    public enum Type {
        RECEIVED,
        SENT,
        EDITED,
        DELETED
    }

    private final Type type;
    private final MessageSnapshot message;
    private final long timestamp;

    public MessageEvent(Type type, MessageSnapshot message, long timestamp) {
        this.type = type;
        this.message = message;
        this.timestamp = timestamp;
    }

    public Type type() {
        return type;
    }

    public MessageSnapshot message() {
        return message;
    }

    @Override
    public int account() {
        return message.account();
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
