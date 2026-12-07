/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

import dev.nextgram.plugin.v1.capabilities.MediaSource;

public final class PlayMediaRequest {

    private final MediaSource source;
    private final float volume;
    private final boolean loop;
    private final long startPositionMs;

    private PlayMediaRequest(Builder builder) {
        this.source = builder.source;
        this.volume = builder.volume;
        this.loop = builder.loop;
        this.startPositionMs = builder.startPositionMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public MediaSource source() {
        return source;
    }

    public float volume() {
        return volume;
    }

    public boolean loop() {
        return loop;
    }

    public long startPositionMs() {
        return startPositionMs;
    }

    public static final class Builder {

        private MediaSource source;
        private float volume = 1.0f;
        private boolean loop;
        private long startPositionMs;

        private Builder() {
        }

        public Builder source(MediaSource source) {
            this.source = source;
            return this;
        }

        public Builder volume(float volume) {
            this.volume = volume;
            return this;
        }

        public Builder loop(boolean loop) {
            this.loop = loop;
            return this;
        }

        public Builder startPositionMs(long startPositionMs) {
            this.startPositionMs = startPositionMs;
            return this;
        }

        public PlayMediaRequest build() {
            return new PlayMediaRequest(this);
        }
    }
}
