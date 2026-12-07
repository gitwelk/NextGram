/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ForwardRequest {

    private final int account;
    private final long fromDialogId;
    private final long toDialogId;
    private final int[] messageIds;
    private final boolean silent;

    private ForwardRequest(Builder builder) {
        this.account = builder.account;
        this.fromDialogId = builder.fromDialogId;
        this.toDialogId = builder.toDialogId;
        this.messageIds = builder.messageIds != null ? builder.messageIds.clone() : new int[0];
        this.silent = builder.silent;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int account() {
        return account;
    }

    public long fromDialogId() {
        return fromDialogId;
    }

    public long toDialogId() {
        return toDialogId;
    }

    public int[] messageIds() {
        return messageIds.clone();
    }

    public boolean silent() {
        return silent;
    }

    public static final class Builder {

        private int account;
        private long fromDialogId;
        private long toDialogId;
        private int[] messageIds;
        private boolean silent;

        private Builder() {
        }

        public Builder account(int account) {
            this.account = account;
            return this;
        }

        public Builder fromDialogId(long fromDialogId) {
            this.fromDialogId = fromDialogId;
            return this;
        }

        public Builder toDialogId(long toDialogId) {
            this.toDialogId = toDialogId;
            return this;
        }

        public Builder messageIds(int[] messageIds) {
            this.messageIds = messageIds;
            return this;
        }

        public Builder silent(boolean silent) {
            this.silent = silent;
            return this;
        }

        public ForwardRequest build() {
            return new ForwardRequest(this);
        }
    }
}
