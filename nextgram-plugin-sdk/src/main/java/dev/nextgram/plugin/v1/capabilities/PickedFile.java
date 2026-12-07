/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class PickedFile {

    private final String contentUri;
    private final String displayName;
    private final String mimeType;
    private final long size;

    public PickedFile(String contentUri, String displayName, String mimeType, long size) {
        this.contentUri = contentUri != null ? contentUri : "";
        this.displayName = displayName != null ? displayName : "";
        this.mimeType = mimeType != null ? mimeType : "";
        this.size = size;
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
}
