/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class CreateGroupRequest {

    private final String title;
    private final long[] userIds;
    private final MediaSource photo;

    private CreateGroupRequest(Builder builder) {
        this.title = builder.title != null ? builder.title : "";
        this.userIds = builder.userIds != null ? builder.userIds.clone() : new long[0];
        this.photo = builder.photo;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String title() {
        return title;
    }

    public long[] userIds() {
        return userIds.clone();
    }

    public MediaSource photo() {
        return photo;
    }

    public static final class Builder {

        private String title;
        private long[] userIds;
        private MediaSource photo;

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder userIds(long[] userIds) {
            this.userIds = userIds;
            return this;
        }

        public Builder photo(MediaSource photo) {
            this.photo = photo;
            return this;
        }

        public CreateGroupRequest build() {
            return new CreateGroupRequest(this);
        }
    }
}
