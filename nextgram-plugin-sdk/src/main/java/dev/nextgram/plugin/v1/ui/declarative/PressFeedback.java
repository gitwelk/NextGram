/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class PressFeedback {

    public static final int MAX_DURATION_MS = 600;
    public static final double MIN_SCALE = 0.5;
    public static final double MAX_SCALE = 1;
    public static final double MIN_ALPHA = 0.2;
    public static final double MAX_ALPHA = 1;

    private final double scale;
    private final double alpha;
    private final int durationMs;

    private PressFeedback(Builder builder) {
        this.scale = builder.scale;
        this.alpha = builder.alpha;
        this.durationMs = builder.durationMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public double scale() {
        return scale;
    }

    public double alpha() {
        return alpha;
    }

    public int durationMs() {
        return durationMs;
    }

    public static final class Builder {

        private double scale = 0.96;
        private double alpha = 1;
        private int durationMs = 90;

        private Builder() {
        }

        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        public Builder alpha(double alpha) {
            this.alpha = alpha;
            return this;
        }

        public Builder durationMs(int durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        public PressFeedback build() {
            return new PressFeedback(this);
        }
    }
}
