/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class MessageSendFailedEvent implements Event {

    private final int account;
    private final long dialogId;
    private final int errorCode;
    private final long timestamp;

    public MessageSendFailedEvent(int account, long dialogId, int errorCode, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.errorCode = errorCode;
        this.timestamp = timestamp;
    }

    public long dialogId() {
        return dialogId;
    }

    public int errorCode() {
        return errorCode;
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
