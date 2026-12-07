/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;

public final class ChatAdminChangedEvent implements Event {

    private final int account;
    private final long dialogId;
    private final long userId;
    private final ChatAdminRights rights;
    private final long timestamp;

    public ChatAdminChangedEvent(
            int account,
            long dialogId,
            long userId,
            ChatAdminRights rights,
            long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.userId = userId;
        this.rights = rights != null ? rights : ChatAdminRights.none();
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

    public ChatAdminRights rights() {
        return rights;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
