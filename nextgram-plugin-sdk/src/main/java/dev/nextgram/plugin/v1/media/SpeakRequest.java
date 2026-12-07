/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public final class SpeakRequest {

    private final String text;
    private final String locale;
    private final float rate;
    private final float pitch;
    private final String utteranceId;
    private final boolean flushQueue;

    private SpeakRequest(Builder builder) {
        this.text = builder.text;
        this.locale = builder.locale;
        this.rate = builder.rate;
        this.pitch = builder.pitch;
        this.utteranceId = builder.utteranceId;
        this.flushQueue = builder.flushQueue;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String text() {
        return text;
    }

    public String locale() {
        return locale;
    }

    public float rate() {
        return rate;
    }

    public float pitch() {
        return pitch;
    }

    public String utteranceId() {
        return utteranceId;
    }

    public boolean flushQueue() {
        return flushQueue;
    }

    public static final class Builder {

        private String text;
        private String locale;
        private float rate = 1.0f;
        private float pitch = 1.0f;
        private String utteranceId = "";
        private boolean flushQueue;

        private Builder() {
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder locale(String locale) {
            this.locale = locale;
            return this;
        }

        public Builder rate(float rate) {
            this.rate = rate;
            return this;
        }

        public Builder pitch(float pitch) {
            this.pitch = pitch;
            return this;
        }

        public Builder utteranceId(String utteranceId) {
            this.utteranceId = utteranceId;
            return this;
        }

        public Builder flushQueue(boolean flushQueue) {
            this.flushQueue = flushQueue;
            return this;
        }

        public SpeakRequest build() {
            return new SpeakRequest(this);
        }
    }
}
