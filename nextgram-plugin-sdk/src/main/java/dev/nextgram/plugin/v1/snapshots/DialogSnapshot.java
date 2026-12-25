/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

public final class DialogSnapshot {

    private final int account;
    private final long dialogId;
    private final String title;
    private final boolean group;
    private final boolean channel;
    private final boolean secret;
    private final int unreadCount;
    private final boolean pinned;
    private final boolean muted;
    private final boolean archived;
    private final String username;
    private final long lastMessageDate;
    private final int participantsCount;
    private final int folderId;

    public DialogSnapshot(int account, long dialogId, String title, boolean group, boolean channel, boolean secret) {
        this(account, dialogId, title, group, channel, secret, 0, false, false, false, "", 0L, 0, 0);
    }

    public DialogSnapshot(
            int account,
            long dialogId,
            String title,
            boolean group,
            boolean channel,
            boolean secret,
            int unreadCount,
            boolean pinned,
            boolean muted,
            boolean archived,
            String username,
            long lastMessageDate,
            int participantsCount,
            int folderId
    ) {
        this.account = account;
        this.dialogId = dialogId;
        this.title = title != null ? title : "";
        this.group = group;
        this.channel = channel;
        this.secret = secret;
        this.unreadCount = Math.max(0, unreadCount);
        this.pinned = pinned;
        this.muted = muted;
        this.archived = archived;
        this.username = username != null ? username : "";
        this.lastMessageDate = Math.max(0L, lastMessageDate);
        this.participantsCount = Math.max(0, participantsCount);
        this.folderId = Math.max(0, folderId);
    }

    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public String title() {
        return title;
    }

    public boolean group() {
        return group;
    }

    public boolean channel() {
        return channel;
    }

    public boolean secret() {
        return secret;
    }

    public int unreadCount() {
        return unreadCount;
    }

    public boolean pinned() {
        return pinned;
    }

    public boolean muted() {
        return muted;
    }

    public boolean archived() {
        return archived;
    }

    public String username() {
        return username;
    }

    public long lastMessageDate() {
        return lastMessageDate;
    }

    public int participantsCount() {
        return participantsCount;
    }

    public int folderId() {
        return folderId;
    }
}
