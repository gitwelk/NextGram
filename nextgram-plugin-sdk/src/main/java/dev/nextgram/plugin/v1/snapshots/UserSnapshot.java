/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

public final class UserSnapshot {

    private final long id;
    private final String displayName;
    private final String username;
    private final boolean bot;

    public UserSnapshot(long id, String displayName, String username, boolean bot) {
        this.id = id;
        this.displayName = displayName != null ? displayName : "";
        this.username = username;
        this.bot = bot;
    }

    public long id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String username() {
        return username;
    }

    public boolean bot() {
        return bot;
    }
}
