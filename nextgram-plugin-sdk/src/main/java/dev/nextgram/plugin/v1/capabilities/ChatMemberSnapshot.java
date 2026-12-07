/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ChatMemberSnapshot {

    private final long userId;
    private final String displayName;
    private final String username;
    private final boolean bot;
    private final boolean admin;
    private final boolean creator;
    private final long joinedDate;
    private final ChatAdminRights rights;

    public ChatMemberSnapshot(
            long userId,
            String displayName,
            String username,
            boolean bot,
            boolean admin,
            boolean creator,
            long joinedDate,
            ChatAdminRights rights
    ) {
        this.userId = userId;
        this.displayName = displayName != null ? displayName : "";
        this.username = username != null ? username : "";
        this.bot = bot;
        this.admin = admin;
        this.creator = creator;
        this.joinedDate = joinedDate;
        this.rights = rights != null ? rights : ChatAdminRights.none();
    }

    public long userId() {
        return userId;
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

    public boolean admin() {
        return admin;
    }

    public boolean creator() {
        return creator;
    }

    public long joinedDate() {
        return joinedDate;
    }

    public ChatAdminRights rights() {
        return rights;
    }
}
