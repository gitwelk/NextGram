/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Objects;

import dev.nextgram.plugin.v1.snapshots.MessageKind;

/**
 * A deleted message retained by the host.
 */
public final class GhostMessage {

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final long date;
    private final long senderId;
    private final String senderName;
    private final boolean outgoing;
    private final MessageKind kind;
    private final String text;
    private final String caption;
    private final String mediaPath;
    private final String mediaName;
    private final String mediaMime;
    private final long mediaSize;
    private final long deletedAt;

    public GhostMessage(
            int account,
            long dialogId,
            int messageId,
            long date,
            long senderId,
            String senderName,
            boolean outgoing,
            MessageKind kind,
            String text,
            String caption,
            String mediaPath,
            String mediaName,
            String mediaMime,
            long mediaSize,
            long deletedAt
    ) {
        this.account = account;
        this.dialogId = dialogId;
        this.messageId = messageId;
        this.date = date;
        this.senderId = senderId;
        this.senderName = senderName != null ? senderName : "";
        this.outgoing = outgoing;
        this.kind = kind != null ? kind : MessageKind.OTHER;
        this.text = text;
        this.caption = caption;
        this.mediaPath = mediaPath;
        this.mediaName = mediaName;
        this.mediaMime = mediaMime;
        this.mediaSize = mediaSize;
        this.deletedAt = deletedAt;
    }

    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public int messageId() {
        return messageId;
    }

    public long date() {
        return date;
    }

    public long senderId() {
        return senderId;
    }

    public String senderName() {
        return senderName;
    }

    public boolean outgoing() {
        return outgoing;
    }

    public MessageKind kind() {
        return kind;
    }

    public String text() {
        return text;
    }

    public String caption() {
        return caption;
    }

    public String mediaPath() {
        return mediaPath;
    }

    public String mediaName() {
        return mediaName;
    }

    public String mediaMime() {
        return mediaMime;
    }

    public long mediaSize() {
        return mediaSize;
    }

    public long deletedAt() {
        return deletedAt;
    }

    public boolean hasMedia() {
        return mediaPath != null && mediaSize > 0;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GhostMessage)) {
            return false;
        }
        GhostMessage message = (GhostMessage) other;
        return account == message.account
                && dialogId == message.dialogId
                && messageId == message.messageId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(account, dialogId, messageId);
    }
}
