/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class DeleteRequest {

    private final int account;
    private final long dialogId;
    private final int[] messageIds;
    private final DeleteMode mode;
    private final Origin origin;

    private DeleteRequest(Builder builder) {
        this.account = builder.account;
        this.dialogId = builder.dialogId;
        this.messageIds = builder.messageIds != null ? builder.messageIds.clone() : new int[0];
        this.mode = builder.mode != null ? builder.mode : DeleteMode.FOR_ME;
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

    public int[] messageIds() {
        return messageIds.clone();
    }

    public DeleteMode mode() {
        return mode;
    }

    public Origin origin() {
        return origin;
    }

    public static final class Builder {

        private int account;
        private long dialogId;
        private int[] messageIds;
        private DeleteMode mode;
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

        public Builder messageIds(int[] messageIds) {
            this.messageIds = messageIds;
            return this;
        }

        public Builder mode(DeleteMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder origin(Origin origin) {
            this.origin = origin;
            return this;
        }

        public DeleteRequest build() {
            return new DeleteRequest(this);
        }
    }
}
