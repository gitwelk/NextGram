/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class MessagePinnedEvent implements Event {

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final boolean pinned;
    private final long timestamp;

    public MessagePinnedEvent(int account, long dialogId, int messageId, boolean pinned, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.messageId = messageId;
        this.pinned = pinned;
        this.timestamp = timestamp;
    }

    @Override
    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public int messageId() {
        return messageId;
    }

    public boolean pinned() {
        return pinned;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
