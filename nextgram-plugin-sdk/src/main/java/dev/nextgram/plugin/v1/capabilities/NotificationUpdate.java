/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class NotificationUpdate {

    private final String title;
    private final String text;
    private final String iconKey;
    private final String sound;
    private final Boolean silent;

    private NotificationUpdate(Builder builder) {
        this.title = builder.title != null ? builder.title : "";
        this.text = builder.text != null ? builder.text : "";
        this.iconKey = builder.iconKey != null ? builder.iconKey : "";
        this.sound = builder.sound != null ? builder.sound : "";
        this.silent = builder.silent;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String title() {
        return title;
    }

    public String text() {
        return text;
    }

    public String iconKey() {
        return iconKey;
    }

    public String sound() {
        return sound;
    }

    public Boolean silent() {
        return silent;
    }

    public static final class Builder {

        private String title;
        private String text;
        private String iconKey;
        private String sound;
        private Boolean silent;

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder iconKey(String iconKey) {
            this.iconKey = iconKey;
            return this;
        }

        public Builder sound(String sound) {
            this.sound = sound;
            return this;
        }

        public Builder silent(boolean silent) {
            this.silent = silent;
            return this;
        }

        public NotificationUpdate build() {
            return new NotificationUpdate(this);
        }
    }
}
