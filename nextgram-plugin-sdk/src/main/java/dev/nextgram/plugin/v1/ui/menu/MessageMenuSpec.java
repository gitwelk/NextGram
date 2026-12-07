/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MessageMenuSpec {

    public static final int DEFAULT_BACKGROUND_BLUR_STRENGTH = 50;

    private final List<MessageMenuAction> primary;
    private final List<MessageMenuAction> secondary;
    private final boolean showReactions;
    private final boolean blurBackground;
    private final int backgroundBlurStrength;

    private MessageMenuSpec(Builder builder) {
        this.primary = Collections.unmodifiableList(new ArrayList<>(builder.primary));
        this.secondary = Collections.unmodifiableList(new ArrayList<>(builder.secondary));
        this.showReactions = builder.showReactions;
        this.blurBackground = builder.blurBackground;
        this.backgroundBlurStrength = builder.backgroundBlurStrength;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<MessageMenuAction> primary() {
        return primary;
    }

    public List<MessageMenuAction> secondary() {
        return secondary;
    }

    public boolean showReactions() {
        return showReactions;
    }

    public boolean blurBackground() {
        return blurBackground;
    }

    public int backgroundBlurStrength() {
        return backgroundBlurStrength;
    }

    public boolean isEmpty() {
        return primary.isEmpty() && secondary.isEmpty();
    }

    public static final class Builder {
        private final List<MessageMenuAction> primary = new ArrayList<>();
        private final List<MessageMenuAction> secondary = new ArrayList<>();
        private boolean showReactions = true;
        private boolean blurBackground = true;
        private int backgroundBlurStrength = DEFAULT_BACKGROUND_BLUR_STRENGTH;

        public Builder primary(MessageMenuAction action) {
            if (action != null && !primary.contains(action)) {
                primary.add(action);
            }
            return this;
        }

        public Builder secondary(MessageMenuAction action) {
            if (action != null && !secondary.contains(action)) {
                secondary.add(action);
            }
            return this;
        }

        public Builder showReactions(boolean showReactions) {
            this.showReactions = showReactions;
            return this;
        }

        public Builder blurBackground(boolean blurBackground) {
            this.blurBackground = blurBackground;
            return this;
        }

        public Builder backgroundBlurStrength(int strength) {
            this.backgroundBlurStrength = Math.max(0, Math.min(100, strength));
            return this;
        }

        public MessageMenuSpec build() {
            return new MessageMenuSpec(this);
        }
    }
}
