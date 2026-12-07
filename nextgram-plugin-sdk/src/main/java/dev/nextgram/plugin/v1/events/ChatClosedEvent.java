/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class ChatClosedEvent implements Event {

    private final int account;
    private final long dialogId;
    private final long timestamp;

    public ChatClosedEvent(int account, long dialogId, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.timestamp = timestamp;
    }

    public long dialogId() {
        return dialogId;
    }

    @Override
    public int account() {
        return account;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
