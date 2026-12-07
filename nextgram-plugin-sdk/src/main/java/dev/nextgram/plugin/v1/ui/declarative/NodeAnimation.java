/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class NodeAnimation {

    public enum Effect {
        FADE,
        SLIDE,
        SCALE
    }

    public enum Direction {
        START,
        END,
        UP,
        DOWN
    }

    public enum Easing {
        LINEAR,
        DECELERATE,
        ACCELERATE,
        OVERSHOOT
    }

    public static final int MAX_DURATION_MS = 3_000;
    public static final int MAX_DELAY_MS = 3_000;
    public static final int MAX_REPEAT = 10;
    public static final double MAX_DISTANCE_DP = 400;
    public static final double MIN_SCALE = 0.05;
    public static final double MAX_SCALE = 4;

    private final Effect effect;
    private final int durationMs;
    private final int delayMs;
    private final double distanceDp;
    private final double scale;
    private final Direction direction;
    private final int repeat;
    private final Easing easing;

    private NodeAnimation(Builder builder) {
        this.effect = builder.effect;
        this.durationMs = builder.durationMs;
        this.delayMs = builder.delayMs;
        this.distanceDp = builder.distanceDp;
        this.scale = builder.scale;
        this.direction = builder.direction;
        this.repeat = builder.repeat;
        this.easing = builder.easing;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Effect effect() {
        return effect;
    }

    public int durationMs() {
        return durationMs;
    }

    public int delayMs() {
        return delayMs;
    }

    public double distanceDp() {
        return distanceDp;
    }

    public double scale() {
        return scale;
    }

    public Direction direction() {
        return direction;
    }

    public int repeat() {
        return repeat;
    }

    public Easing easing() {
        return easing;
    }

    public static final class Builder {

        private Effect effect = Effect.FADE;
        private int durationMs = 200;
        private int delayMs;
        private double distanceDp = 24;
        private double scale = 0.92;
        private Direction direction = Direction.START;
        private int repeat;
        private Easing easing = Easing.DECELERATE;

        private Builder() {
        }

        public Builder effect(Effect effect) {
            this.effect = effect;
            return this;
        }

        public Builder durationMs(int durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        public Builder delayMs(int delayMs) {
            this.delayMs = delayMs;
            return this;
        }

        public Builder distanceDp(double distanceDp) {
            this.distanceDp = distanceDp;
            return this;
        }

        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        public Builder direction(Direction direction) {
            this.direction = direction;
            return this;
        }

        public Builder repeat(int repeat) {
            this.repeat = repeat;
            return this;
        }

        public Builder easing(Easing easing) {
            this.easing = easing;
            return this;
        }

        public NodeAnimation build() {
            return new NodeAnimation(this);
        }
    }
}
