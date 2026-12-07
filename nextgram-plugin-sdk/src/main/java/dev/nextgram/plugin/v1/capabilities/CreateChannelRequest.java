/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class CreateChannelRequest {

    private final String title;
    private final String about;
    private final MediaSource photo;
    private final boolean megagroup;

    private CreateChannelRequest(Builder builder) {
        this.title = builder.title != null ? builder.title : "";
        this.about = builder.about != null ? builder.about : "";
        this.photo = builder.photo;
        this.megagroup = builder.megagroup;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String title() {
        return title;
    }

    public String about() {
        return about;
    }

    public MediaSource photo() {
        return photo;
    }

    public boolean megagroup() {
        return megagroup;
    }

    public static final class Builder {

        private String title;
        private String about;
        private MediaSource photo;
        private boolean megagroup;

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder about(String about) {
            this.about = about;
            return this;
        }

        public Builder photo(MediaSource photo) {
            this.photo = photo;
            return this;
        }

        public Builder megagroup(boolean megagroup) {
            this.megagroup = megagroup;
            return this;
        }

        public CreateChannelRequest build() {
            return new CreateChannelRequest(this);
        }
    }
}
