/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class LocationRequest {

    private final boolean highAccuracy;
    private final int timeoutMs;

    private LocationRequest(Builder builder) {
        this.highAccuracy = builder.highAccuracy;
        this.timeoutMs = builder.timeoutMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean highAccuracy() {
        return highAccuracy;
    }

    public int timeoutMs() {
        return timeoutMs;
    }

    public static final class Builder {

        private boolean highAccuracy;
        private int timeoutMs = 15_000;

        private Builder() {
        }

        public Builder highAccuracy(boolean highAccuracy) {
            this.highAccuracy = highAccuracy;
            return this;
        }

        public Builder timeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
            return this;
        }

        public LocationRequest build() {
            return new LocationRequest(this);
        }
    }
}
