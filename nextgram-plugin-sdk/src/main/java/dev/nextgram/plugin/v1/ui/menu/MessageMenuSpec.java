package dev.nextgram.plugin.v1.ui.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MessageMenuSpec {

    private final List<MessageMenuAction> primary;
    private final List<MessageMenuAction> secondary;
    private final boolean showReactions;
    private final boolean blurBackground;

    private MessageMenuSpec(Builder builder) {
        this.primary = Collections.unmodifiableList(new ArrayList<>(builder.primary));
        this.secondary = Collections.unmodifiableList(new ArrayList<>(builder.secondary));
        this.showReactions = builder.showReactions;
        this.blurBackground = builder.blurBackground;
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

    public boolean isEmpty() {
        return primary.isEmpty() && secondary.isEmpty();
    }

    public static final class Builder {
        private final List<MessageMenuAction> primary = new ArrayList<>();
        private final List<MessageMenuAction> secondary = new ArrayList<>();
        private boolean showReactions = true;
        private boolean blurBackground = true;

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

        public MessageMenuSpec build() {
            return new MessageMenuSpec(this);
        }
    }
}
