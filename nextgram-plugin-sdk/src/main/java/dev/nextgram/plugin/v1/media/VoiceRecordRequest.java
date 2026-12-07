/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public final class VoiceRecordRequest {

    private final long maxDurationMs;
    private final long maxBytes;
    private final String fileName;

    private VoiceRecordRequest(Builder builder) {
        this.maxDurationMs = builder.maxDurationMs;
        this.maxBytes = builder.maxBytes;
        this.fileName = builder.fileName;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long maxDurationMs() {
        return maxDurationMs;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public String fileName() {
        return fileName;
    }

    public static final class Builder {

        private long maxDurationMs = MediaLimits.DEFAULT_VOICE_DURATION_MS;
        private long maxBytes = MediaLimits.DEFAULT_VOICE_BYTES;
        private String fileName = "";

        private Builder() {
        }

        public Builder maxDurationMs(long maxDurationMs) {
            this.maxDurationMs = maxDurationMs;
            return this;
        }

        public Builder maxBytes(long maxBytes) {
            this.maxBytes = maxBytes;
            return this;
        }

        public Builder fileName(String fileName) {
            this.fileName = fileName;
            return this;
        }

        public VoiceRecordRequest build() {
            return new VoiceRecordRequest(this);
        }
    }
}
