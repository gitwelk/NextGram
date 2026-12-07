/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class PickFileRequest {

    private final MediaKind kind;
    private final long maxBytes;
    private final String[] mimeTypes;

    private PickFileRequest(Builder builder) {
        this.kind = builder.kind;
        this.maxBytes = builder.maxBytes;
        this.mimeTypes = builder.mimeTypes != null ? builder.mimeTypes.clone() : new String[0];
    }

    public static Builder builder() {
        return new Builder();
    }

    public MediaKind kind() {
        return kind;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public String[] mimeTypes() {
        return mimeTypes.clone();
    }

    public static final class Builder {

        private MediaKind kind;
        private long maxBytes;
        private String[] mimeTypes;

        private Builder() {
        }

        public Builder kind(MediaKind kind) {
            this.kind = kind;
            return this;
        }

        public Builder maxBytes(long maxBytes) {
            this.maxBytes = maxBytes;
            return this;
        }

        public Builder mimeTypes(String[] mimeTypes) {
            this.mimeTypes = mimeTypes;
            return this;
        }

        public PickFileRequest build() {
            return new PickFileRequest(this);
        }
    }
}
