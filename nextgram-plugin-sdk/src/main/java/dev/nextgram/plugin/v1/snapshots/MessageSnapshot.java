/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

import java.util.Collections;
import java.util.List;

public final class MessageSnapshot {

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
    private final List<MessageEntity> entities;
    private final boolean secret;
    private final long replyToMessageId;

    public MessageSnapshot(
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
            List<MessageEntity> entities,
            boolean secret
    ) {
        this(
                account,
                dialogId,
                messageId,
                date,
                senderId,
                senderName,
                outgoing,
                kind,
                text,
                caption,
                entities,
                secret,
                0);
    }

    public MessageSnapshot(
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
            List<MessageEntity> entities,
            boolean secret,
            long replyToMessageId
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
        this.entities = entities != null ? Collections.unmodifiableList(entities) : Collections.emptyList();
        this.secret = secret;
        this.replyToMessageId = Math.max(0, replyToMessageId);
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

    public List<MessageEntity> entities() {
        return entities;
    }

    public boolean secret() {
        return secret;
    }

    public long replyToMessageId() {
        return replyToMessageId;
    }
}
