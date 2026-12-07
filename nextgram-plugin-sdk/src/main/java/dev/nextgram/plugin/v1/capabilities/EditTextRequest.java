/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public final class EditTextRequest {

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final String text;
    private final List<MessageEntity> entities;

    private EditTextRequest(Builder builder) {
        this.account = builder.account;
        this.dialogId = builder.dialogId;
        this.messageId = builder.messageId;
        this.text = builder.text != null ? builder.text : "";
        this.entities = immutableCopy(builder.entities);
    }

    public static Builder builder() {
        return new Builder();
    }

    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public int messageId() {
        return messageId;
    }

    public String text() {
        return text;
    }

    public List<MessageEntity> entities() {
        return entities;
    }

    private static List<MessageEntity> immutableCopy(List<MessageEntity> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Builder {

        private int account;
        private long dialogId;
        private int messageId;
        private String text;
        private List<MessageEntity> entities;

        private Builder() {
        }

        public Builder account(int account) {
            this.account = account;
            return this;
        }

        public Builder dialogId(long dialogId) {
            this.dialogId = dialogId;
            return this;
        }

        public Builder messageId(int messageId) {
            this.messageId = messageId;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder entities(List<MessageEntity> entities) {
            this.entities = entities;
            return this;
        }

        public EditTextRequest build() {
            return new EditTextRequest(this);
        }
    }
}
