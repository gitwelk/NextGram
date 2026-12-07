/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

import java.util.Objects;

public final class MessageEntity {

    public enum Type {
        BOLD,
        ITALIC,
        UNDERLINE,
        STRIKETHROUGH,
        SPOILER,
        CODE,
        PRE,
        BLOCKQUOTE,
        TEXT_URL,
        MENTION,
        HASHTAG,
        CASHTAG,
        BOT_COMMAND,
        URL,
        EMAIL,
        PHONE,
        CUSTOM_EMOJI,
        OTHER
    }

    private final Type type;
    private final int offset;
    private final int length;
    private final String url;

    public MessageEntity(Type type, int offset, int length, String url) {
        this.type = Objects.requireNonNull(type, "type");
        this.offset = offset;
        this.length = length;
        this.url = url;
    }

    public Type type() {
        return type;
    }

    public int offset() {
        return offset;
    }

    public int length() {
        return length;
    }

    public String url() {
        return url;
    }
}
