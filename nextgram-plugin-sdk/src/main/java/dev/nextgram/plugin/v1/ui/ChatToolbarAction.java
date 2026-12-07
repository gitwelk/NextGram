/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Objects;

public final class ChatToolbarAction {

    private final String id;
    private final LocalizedText title;
    private final IconRef icon;
    private final String permission;
    private final ChatToolbarActionVisibility visibility;
    private final ChatToolbarActionHandler handler;

    private ChatToolbarAction(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.title = Objects.requireNonNull(builder.title, "title");
        this.icon = builder.icon;
        this.permission = builder.permission;
        this.visibility = builder.visibility;
        this.handler = Objects.requireNonNull(builder.handler, "handler");
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public String id() {
        return id;
    }

    public LocalizedText title() {
        return title;
    }

    public IconRef icon() {
        return icon;
    }

    public String permission() {
        return permission;
    }

    public ChatToolbarActionVisibility visibility() {
        return visibility;
    }

    public ChatToolbarActionHandler handler() {
        return handler;
    }

    public static final class Builder {
        private final String id;
        private LocalizedText title;
        private IconRef icon;
        private String permission;
        private ChatToolbarActionVisibility visibility;
        private ChatToolbarActionHandler handler;

        private Builder(String id) {
            this.id = id;
        }

        public Builder title(LocalizedText title) {
            this.title = title;
            return this;
        }

        public Builder icon(IconRef icon) {
            this.icon = icon;
            return this;
        }

        public Builder permission(String permission) {
            this.permission = permission;
            return this;
        }

        public Builder visible(ChatToolbarActionVisibility visibility) {
            this.visibility = visibility;
            return this;
        }

        public Builder handler(ChatToolbarActionHandler handler) {
            this.handler = handler;
            return this;
        }

        public ChatToolbarAction build() {
            return new ChatToolbarAction(this);
        }
    }
}
