/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public final class CapturePhotoRequest {

    private final long maxBytes;
    private final String fileName;

    private CapturePhotoRequest(Builder builder) {
        this.maxBytes = builder.maxBytes;
        this.fileName = builder.fileName;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long maxBytes() {
        return maxBytes;
    }

    public String fileName() {
        return fileName;
    }

    public static final class Builder {

        private long maxBytes = MediaLimits.DEFAULT_CAPTURE_BYTES;
        private String fileName = "";

        private Builder() {
        }

        public Builder maxBytes(long maxBytes) {
            this.maxBytes = maxBytes;
            return this;
        }

        public Builder fileName(String fileName) {
            this.fileName = fileName;
            return this;
        }

        public CapturePhotoRequest build() {
            return new CapturePhotoRequest(this);
        }
    }
}
