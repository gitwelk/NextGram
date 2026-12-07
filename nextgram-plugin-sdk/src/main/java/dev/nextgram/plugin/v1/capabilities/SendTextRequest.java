/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class SendTextRequest {

    private final int account;
    private final long dialogId;
    private final String text;
    private final List<MessageEntity> entities;
    private final int replyToMessageId;
    private final int topicId;
    private final boolean silent;
    private final long scheduleDate;
    private final Origin origin;

    private SendTextRequest(Builder builder) {
        this.account = builder.account;
        this.dialogId = builder.dialogId;
        this.text = builder.text != null ? builder.text : "";
        this.entities = immutableCopy(builder.entities);
        this.replyToMessageId = builder.replyToMessageId;
        this.topicId = builder.topicId;
        this.silent = builder.silent;
        this.scheduleDate = builder.scheduleDate;
        this.origin = builder.origin != null ? builder.origin : Origin.USER;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public String text() {
        return text;
    }

    public List<MessageEntity> entities() {
        return entities;
    }

    public int replyToMessageId() {
        return replyToMessageId;
    }

    public int topicId() {
        return topicId;
    }

    public boolean silent() {
        return silent;
    }

    public long scheduleDate() {
        return scheduleDate;
    }

    public Origin origin() {
        return origin;
    }

    private static List<MessageEntity> immutableCopy(List<MessageEntity> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Builder {

        private int account;
        private long dialogId;
        private String text;
        private List<MessageEntity> entities;
        private int replyToMessageId;
        private int topicId;
        private boolean silent;
        private long scheduleDate;
        private Origin origin;

        private Builder() {
        }

        public Builder account(int account) {
            this.account = account;
            return this;
        }

        public Builder dialogId(long dialogId) {
            this.dialogId = dialogId;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder entities(List<MessageEntity> entities) {
            this.entities = entities;
            return this;
        }

        public Builder replyToMessageId(int replyToMessageId) {
            this.replyToMessageId = replyToMessageId;
            return this;
        }

        public Builder topicId(int topicId) {
            this.topicId = topicId;
            return this;
        }

        public Builder silent(boolean silent) {
            this.silent = silent;
            return this;
        }

        public Builder scheduleDate(long scheduleDate) {
            this.scheduleDate = scheduleDate;
            return this;
        }

        public Builder origin(Origin origin) {
            this.origin = origin;
            return this;
        }

        public SendTextRequest build() {
            return new SendTextRequest(this);
        }
    }
}
