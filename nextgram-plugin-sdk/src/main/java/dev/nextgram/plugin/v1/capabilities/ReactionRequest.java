/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ReactionRequest {

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final String reaction;
    private final boolean remove;

    private ReactionRequest(Builder builder) {
        this.account = builder.account;
        this.dialogId = builder.dialogId;
        this.messageId = builder.messageId;
        this.reaction = builder.reaction != null ? builder.reaction : "";
        this.remove = builder.remove;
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

    public int messageId() {
        return messageId;
    }

    public String reaction() {
        return reaction;
    }

    public boolean remove() {
        return remove;
    }

    public static final class Builder {

        private int account;
        private long dialogId;
        private int messageId;
        private String reaction;
        private boolean remove;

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

        public Builder messageId(int messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder reaction(String reaction) {
            this.reaction = reaction;
            return this;
        }

        public Builder remove(boolean remove) {
            this.remove = remove;
            return this;
        }

        public ReactionRequest build() {
            return new ReactionRequest(this);
        }
    }
}
