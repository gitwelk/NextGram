/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.Objects;

public final class MediaSource {

    public enum Kind {
        ASSET,
        FILE,
        BYTES
    }

    private final Kind kind;
    private final String path;
    private final String contentUri;
    private final byte[] bytes;
    private final String mimeType;
    private final String fileName;

    private MediaSource(Kind kind, String path, String contentUri, byte[] bytes, String mimeType, String fileName) {
        this.kind = kind;
        this.path = path;
        this.contentUri = contentUri;
        this.bytes = bytes;
        this.mimeType = mimeType;
        this.fileName = fileName;
    }

    public static MediaSource asset(String path) {
        return new MediaSource(Kind.ASSET, Objects.requireNonNull(path, "path"), null, null, null, null);
    }

    public static MediaSource file(String contentUri) {
        return file(contentUri, null, null);
    }

    public static MediaSource file(String contentUri, String mimeType, String fileName) {
        return new MediaSource(
                Kind.FILE,
                null,
                Objects.requireNonNull(contentUri, "contentUri"),
                null,
                mimeType,
                fileName
        );
    }

    public static MediaSource bytes(byte[] bytes, String mimeType, String fileName) {
        Objects.requireNonNull(bytes, "bytes");
        return new MediaSource(
                Kind.BYTES,
                null,
                null,
                bytes.clone(),
                mimeType != null ? mimeType : "",
                fileName != null ? fileName : ""
        );
    }

    public Kind kind() {
        return kind;
    }

    public String assetPath() {
        return path;
    }

    public String contentUri() {
        return contentUri;
    }

    public byte[] bytes() {
        return bytes != null ? bytes.clone() : new byte[0];
    }

    public String mimeType() {
        return mimeType;
    }

    public String fileName() {
        return fileName;
    }
}
