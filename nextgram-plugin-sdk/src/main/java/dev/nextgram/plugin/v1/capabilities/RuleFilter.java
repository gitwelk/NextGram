/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class RuleFilter {

    private final DialogType[] dialogTypes;
    private final long[] senderIds;
    private final MessageKind[] kinds;
    private final boolean outgoing;
    private final RuleCondition condition;

    private RuleFilter(Builder builder) {
        this.dialogTypes = builder.dialogTypes != null ? builder.dialogTypes.clone() : new DialogType[0];
        this.senderIds = builder.senderIds != null ? builder.senderIds.clone() : new long[0];
        this.kinds = builder.kinds != null ? builder.kinds.clone() : new MessageKind[0];
        this.outgoing = builder.outgoing;
        this.condition = builder.condition;
    }

    public static Builder builder() {
        return new Builder();
    }

    public DialogType[] dialogTypes() {
        return dialogTypes.clone();
    }

    public long[] senderIds() {
        return senderIds.clone();
    }

    public MessageKind[] kinds() {
        return kinds.clone();
    }

    public boolean outgoing() {
        return outgoing;
    }

    public RuleCondition condition() {
        return condition;
    }

    public static final class Builder {

        private DialogType[] dialogTypes;
        private long[] senderIds;
        private MessageKind[] kinds;
        private boolean outgoing;
        private RuleCondition condition;

        private Builder() {
        }

        public Builder dialogTypes(DialogType[] dialogTypes) {
            this.dialogTypes = dialogTypes;
            return this;
        }

        public Builder senderIds(long[] senderIds) {
            this.senderIds = senderIds;
            return this;
        }

        public Builder kinds(MessageKind[] kinds) {
            this.kinds = kinds;
            return this;
        }

        public Builder outgoing(boolean outgoing) {
            this.outgoing = outgoing;
            return this;
        }

        public Builder condition(RuleCondition condition) {
            this.condition = condition;
            return this;
        }

        public RuleFilter build() {
            return new RuleFilter(this);
        }
    }
}
