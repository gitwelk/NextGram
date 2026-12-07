/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class FileEntry {

    private final String name;
    private final String path;
    private final boolean directory;
    private final long size;
    private final long modifiedAt;

    public FileEntry(String name, String path, boolean directory, long size, long modifiedAt) {
        this.name = name != null ? name : "";
        this.path = path != null ? path : "";
        this.directory = directory;
        this.size = size;
        this.modifiedAt = modifiedAt;
    }

    public String name() {
        return name;
    }

    public String path() {
        return path;
    }

    public boolean directory() {
        return directory;
    }

    public long size() {
        return size;
    }

    public long modifiedAt() {
        return modifiedAt;
    }
}
