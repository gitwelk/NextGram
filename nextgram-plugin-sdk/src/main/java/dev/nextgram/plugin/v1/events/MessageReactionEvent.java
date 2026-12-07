/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class MessageReactionEvent implements Event {

    private static final int REACTION_MAX = 64;

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final String reaction;
    private final long senderId;
    private final long timestamp;

    public MessageReactionEvent(
            int account,
            long dialogId,
            int messageId,
            String reaction,
            long senderId,
            long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.messageId = messageId;
        this.reaction = EventStrings.bounded(reaction, REACTION_MAX);
        this.senderId = senderId;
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

    public String reaction() {
        return reaction;
    }

    public long senderId() {
        return senderId;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
