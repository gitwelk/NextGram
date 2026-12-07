/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class RuleLimits {

    private final int maxRunsPerMinute;
    private final int maxRunsPerDay;
    private final boolean stopOnError;

    private RuleLimits(Builder builder) {
        this.maxRunsPerMinute = builder.maxRunsPerMinute;
        this.maxRunsPerDay = builder.maxRunsPerDay;
        this.stopOnError = builder.stopOnError;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int maxRunsPerMinute() {
        return maxRunsPerMinute;
    }

    public int maxRunsPerDay() {
        return maxRunsPerDay;
    }

    public boolean stopOnError() {
        return stopOnError;
    }

    public static final class Builder {

        private int maxRunsPerMinute;
        private int maxRunsPerDay;
        private boolean stopOnError;

        private Builder() {
        }

        public Builder maxRunsPerMinute(int maxRunsPerMinute) {
            this.maxRunsPerMinute = maxRunsPerMinute;
            return this;
        }

        public Builder maxRunsPerDay(int maxRunsPerDay) {
            this.maxRunsPerDay = maxRunsPerDay;
            return this;
        }

        public Builder stopOnError(boolean stopOnError) {
            this.stopOnError = stopOnError;
            return this;
        }

        public RuleLimits build() {
            return new RuleLimits(this);
        }
    }
}
