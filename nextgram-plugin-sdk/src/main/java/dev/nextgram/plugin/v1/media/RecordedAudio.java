/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public final class RecordedAudio {

    private final String contentUri;
    private final String displayName;
    private final String mimeType;
    private final long size;
    private final long durationMs;

    public RecordedAudio(
            String contentUri,
            String displayName,
            String mimeType,
            long size,
            long durationMs
    ) {
        this.contentUri = contentUri != null ? contentUri : "";
        this.displayName = displayName != null ? displayName : "";
        this.mimeType = mimeType != null ? mimeType : "";
        this.size = size;
        this.durationMs = durationMs;
    }

    public String contentUri() {
        return contentUri;
    }

    public String displayName() {
        return displayName;
    }

    public String mimeType() {
        return mimeType;
    }

    public long size() {
        return size;
    }

    public long durationMs() {
        return durationMs;
    }
}
