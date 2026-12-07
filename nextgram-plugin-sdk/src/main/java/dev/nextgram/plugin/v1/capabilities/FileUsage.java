/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class FileUsage {

    private final long usedBytes;
    private final long quotaBytes;
    private final int fileCount;

    public FileUsage(long usedBytes, long quotaBytes, int fileCount) {
        this.usedBytes = usedBytes;
        this.quotaBytes = quotaBytes;
        this.fileCount = fileCount;
    }

    public long usedBytes() {
        return usedBytes;
    }

    public long quotaBytes() {
        return quotaBytes;
    }

    public int fileCount() {
        return fileCount;
    }
}
