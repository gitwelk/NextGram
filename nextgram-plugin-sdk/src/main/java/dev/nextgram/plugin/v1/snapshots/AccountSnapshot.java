/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

public final class AccountSnapshot {

    private final int id;
    private final String displayName;
    private final boolean active;

    public AccountSnapshot(int id, String displayName, boolean active) {
        this.id = id;
        this.displayName = displayName != null ? displayName : "";
        this.active = active;
    }

    public int id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public boolean active() {
        return active;
    }
}
