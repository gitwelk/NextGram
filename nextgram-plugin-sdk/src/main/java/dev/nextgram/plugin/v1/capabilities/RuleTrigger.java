/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class RuleTrigger {

    private final TriggerType type;
    private final int[] accountIds;
    private final long[] dialogIds;
    private final long intervalMs;
    private final long atEpochMs;

    private RuleTrigger(Builder builder) {
        this.type = builder.type != null ? builder.type : TriggerType.MANUAL;
        this.accountIds = builder.accountIds != null ? builder.accountIds.clone() : new int[0];
        this.dialogIds = builder.dialogIds != null ? builder.dialogIds.clone() : new long[0];
        this.intervalMs = builder.intervalMs;
        this.atEpochMs = builder.atEpochMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public TriggerType type() {
        return type;
    }

    public int[] accountIds() {
        return accountIds.clone();
    }

    public long[] dialogIds() {
        return dialogIds.clone();
    }

    public long intervalMs() {
        return intervalMs;
    }

    public long atEpochMs() {
        return atEpochMs;
    }

    public static final class Builder {

        private TriggerType type;
        private int[] accountIds;
        private long[] dialogIds;
        private long intervalMs;
        private long atEpochMs;

        private Builder() {
        }

        public Builder type(TriggerType type) {
            this.type = type;
            return this;
        }

        public Builder accountIds(int[] accountIds) {
            this.accountIds = accountIds;
            return this;
        }

        public Builder dialogIds(long[] dialogIds) {
            this.dialogIds = dialogIds;
            return this;
        }

        public Builder intervalMs(long intervalMs) {
            this.intervalMs = intervalMs;
            return this;
        }

        public Builder atEpochMs(long atEpochMs) {
            this.atEpochMs = atEpochMs;
            return this;
        }

        public RuleTrigger build() {
            return new RuleTrigger(this);
        }
    }
}
