/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class ChatMemberEvent implements Event {

    public enum Change {
        JOINED,
        LEFT,
        BANNED
    }

    private final int account;
    private final long dialogId;
    private final long userId;
    private final Change change;
    private final long timestamp;

    public ChatMemberEvent(int account, long dialogId, long userId, Change change, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.userId = userId;
        this.change = change != null ? change : Change.LEFT;
        this.timestamp = timestamp;
    }

    @Override
    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public long userId() {
        return userId;
    }

    public Change change() {
        return change;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
