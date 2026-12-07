/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class RuleAction {

    private final ActionType type;
    private final String text;
    private final int messageId;
    private final String reaction;
    private final long targetDialogId;
    private final String handlerName;
    private final MediaSource media;

    private RuleAction(Builder builder) {
        this.type = builder.type;
        this.text = builder.text != null ? builder.text : "";
        this.messageId = builder.messageId;
        this.reaction = builder.reaction != null ? builder.reaction : "";
        this.targetDialogId = builder.targetDialogId;
        this.handlerName = builder.handlerName != null ? builder.handlerName : "";
        this.media = builder.media;
    }

    public static Builder builder() {
        return new Builder();
    }

    public ActionType type() {
        return type;
    }

    public String text() {
        return text;
    }

    public int messageId() {
        return messageId;
    }

    public String reaction() {
        return reaction;
    }

    public long targetDialogId() {
        return targetDialogId;
    }

    public String handlerName() {
        return handlerName;
    }

    public MediaSource media() {
        return media;
    }

    public static final class Builder {

        private ActionType type;
        private String text;
        private int messageId;
        private String reaction;
        private long targetDialogId;
        private String handlerName;
        private MediaSource media;

        private Builder() {
        }

        public Builder type(ActionType type) {
            this.type = type;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder messageId(int messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder reaction(String reaction) {
            this.reaction = reaction;
            return this;
        }

        public Builder targetDialogId(long targetDialogId) {
            this.targetDialogId = targetDialogId;
            return this;
        }

        public Builder handlerName(String handlerName) {
            this.handlerName = handlerName;
            return this;
        }

        public Builder media(MediaSource media) {
            this.media = media;
            return this;
        }

        public RuleAction build() {
            return new RuleAction(this);
        }
    }
}
