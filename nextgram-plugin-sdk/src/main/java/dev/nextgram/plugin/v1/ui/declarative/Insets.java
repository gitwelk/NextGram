/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class Insets {

    private final double top;
    private final double right;
    private final double bottom;
    private final double left;
    private final double start;
    private final double end;

    private Insets(Builder builder) {
        this.top = builder.top;
        this.right = builder.right;
        this.bottom = builder.bottom;
        this.left = builder.left;
        this.start = builder.start;
        this.end = builder.end;
    }

    public static Insets all(double value) {
        return new Builder().all(value).build();
    }

    public static Insets top(double value) {
        return new Builder().top(value).build();
    }

    public static Insets right(double value) {
        return new Builder().right(value).build();
    }

    public static Insets bottom(double value) {
        return new Builder().bottom(value).build();
    }

    public static Insets left(double value) {
        return new Builder().left(value).build();
    }

    public static Insets start(double value) {
        return new Builder().start(value).build();
    }

    public static Insets end(double value) {
        return new Builder().end(value).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public double top() {
        return top;
    }

    public double right() {
        return right;
    }

    public double bottom() {
        return bottom;
    }

    public double left() {
        return left;
    }

    public double start() {
        return start;
    }

    public double end() {
        return end;
    }

    public static final class Builder {

        private double top;
        private double right;
        private double bottom;
        private double left;
        private double start;
        private double end;

        private Builder() {
        }

        public Builder all(double value) {
            this.top = value;
            this.right = value;
            this.bottom = value;
            this.left = value;
            this.start = value;
            this.end = value;
            return this;
        }

        public Builder top(double top) {
            this.top = top;
            return this;
        }

        public Builder right(double right) {
            this.right = right;
            return this;
        }

        public Builder bottom(double bottom) {
            this.bottom = bottom;
            return this;
        }

        public Builder left(double left) {
            this.left = left;
            return this;
        }

        public Builder start(double start) {
            this.start = start;
            return this;
        }

        public Builder end(double end) {
            this.end = end;
            return this;
        }

        public Insets build() {
            return new Insets(this);
        }
    }
}
