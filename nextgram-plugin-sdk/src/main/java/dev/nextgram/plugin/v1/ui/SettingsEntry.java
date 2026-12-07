/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import java.util.Objects;

public final class SettingsEntry {

    private final String id;
    private final LocalizedText title;
    private final LocalizedText subtitle;
    private final IconRef icon;
    private final SettingsScreenFactory screenFactory;
    private final SettingsAction action;

    private SettingsEntry(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.title = Objects.requireNonNull(builder.title, "title");
        this.subtitle = builder.subtitle;
        this.icon = builder.icon;
        this.screenFactory = builder.screenFactory;
        this.action = builder.action;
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

    public LocalizedText subtitle() {
        return subtitle;
    }

    public IconRef icon() {
        return icon;
    }

    public SettingsScreenFactory screenFactory() {
        return screenFactory;
    }

    public SettingsAction action() {
        return action;
    }

    public static final class Builder {
        private final String id;
        private LocalizedText title;
        private LocalizedText subtitle;
        private IconRef icon;
        private SettingsScreenFactory screenFactory;
        private SettingsAction action;

        private Builder(String id) {
            this.id = id;
        }

        public Builder title(LocalizedText title) {
            this.title = title;
            return this;
        }

        public Builder subtitle(LocalizedText subtitle) {
            this.subtitle = subtitle;
            return this;
        }

        public Builder icon(IconRef icon) {
            this.icon = icon;
            return this;
        }

        public Builder screen(SettingsScreenFactory factory) {
            this.screenFactory = factory;
            return this;
        }

        public Builder action(SettingsAction action) {
            this.action = action;
            return this;
        }

        public SettingsEntry build() {
            return new SettingsEntry(this);
        }
    }
}
