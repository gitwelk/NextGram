/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Objects;

import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class SavedMedia {

    private final String uri;
    private final String fileName;
    private final String mimeType;
    private final long size;
    private final MessageKind kind;

    public SavedMedia(String uri, String fileName, String mimeType, long size, MessageKind kind) {
        this.uri = Objects.requireNonNull(uri, "uri");
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.size = size;
        this.kind = kind;
    }

    public String uri() {
        return uri;
    }

    public String fileName() {
        return fileName;
    }

    public String mimeType() {
        return mimeType;
    }

    public long size() {
        return size;
    }

    public MessageKind kind() {
        return kind;
    }
}
