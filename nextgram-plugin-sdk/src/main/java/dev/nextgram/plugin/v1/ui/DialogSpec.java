/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Objects;

public final class DialogSpec {

    private final CharSequence title;
    private final CharSequence message;
    private final CharSequence positive;
    private final CharSequence negative;
    private final boolean destructive;
    private final Runnable onPositive;
    private final Runnable onNegative;

    private DialogSpec(Builder builder) {
        this.title = builder.title;
        this.message = builder.message;
        this.positive = builder.positive;
        this.negative = builder.negative;
        this.destructive = builder.destructive;
        this.onPositive = builder.onPositive;
        this.onNegative = builder.onNegative;
    }

    public static Builder builder() {
        return new Builder();
    }

    public CharSequence title() {
        return title;
    }

    public CharSequence message() {
        return message;
    }

    public CharSequence positive() {
        return positive;
    }

    public CharSequence negative() {
        return negative;
    }

    public boolean destructive() {
        return destructive;
    }

    public Runnable onPositive() {
        return onPositive;
    }

    public Runnable onNegative() {
        return onNegative;
    }

    public static final class Builder {
        private CharSequence title;
        private CharSequence message;
        private CharSequence positive;
        private CharSequence negative;
        private boolean destructive;
        private Runnable onPositive;
        private Runnable onNegative;

        public Builder title(CharSequence title) {
            this.title = title;
            return this;
        }

        public Builder message(CharSequence message) {
            this.message = message;
            return this;
        }

        public Builder positive(CharSequence positive, Runnable action) {
            this.positive = positive;
            this.onPositive = action;
            return this;
        }

        public Builder negative(CharSequence negative, Runnable action) {
            this.negative = negative;
            this.onNegative = action;
            return this;
        }

        public Builder destructive(boolean destructive) {
            this.destructive = destructive;
            return this;
        }

        public DialogSpec build() {
            Objects.requireNonNull(positive, "positive");
            return new DialogSpec(this);
        }
    }
}
