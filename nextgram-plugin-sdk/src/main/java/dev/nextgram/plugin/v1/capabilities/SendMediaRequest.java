/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class SendMediaRequest {

    private final int account;
    private final long dialogId;
    private final MediaKind kind;
    private final MediaSource source;
    private final String caption;
    private final int replyToMessageId;
    private final int topicId;
    private final boolean silent;
    private final long scheduleDate;
    private final Origin origin;

    private SendMediaRequest(Builder builder) {
        this.account = builder.account;
        this.dialogId = builder.dialogId;
        this.kind = builder.kind;
        this.source = builder.source;
        this.caption = builder.caption != null ? builder.caption : "";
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

    public MediaKind kind() {
        return kind;
    }

    public MediaSource source() {
        return source;
    }

    public String caption() {
        return caption;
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

    public static final class Builder {

        private int account;
        private long dialogId;
        private MediaKind kind;
        private MediaSource source;
        private String caption;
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

        public Builder kind(MediaKind kind) {
            this.kind = kind;
            return this;
        }

        public Builder source(MediaSource source) {
            this.source = source;
            return this;
        }

        public Builder caption(String caption) {
            this.caption = caption;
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

        public SendMediaRequest build() {
            return new SendMediaRequest(this);
        }
    }
}
