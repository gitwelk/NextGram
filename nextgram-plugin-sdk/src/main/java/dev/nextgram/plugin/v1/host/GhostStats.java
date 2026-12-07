/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

/**
 * Current usage of the deleted-message vault.
 */
public final class GhostStats {

    private final int count;
    private final long bytes;
    private final long oldestDeletedAt;
    private final long newestDeletedAt;

    public GhostStats(int count, long bytes, long oldestDeletedAt, long newestDeletedAt) {
        this.count = Math.max(0, count);
        this.bytes = Math.max(0, bytes);
        this.oldestDeletedAt = oldestDeletedAt;
        this.newestDeletedAt = newestDeletedAt;
    }

    public int count() {
        return count;
    }

    public long bytes() {
        return bytes;
    }

    public long oldestDeletedAt() {
        return oldestDeletedAt;
    }

    public long newestDeletedAt() {
        return newestDeletedAt;
    }
}
