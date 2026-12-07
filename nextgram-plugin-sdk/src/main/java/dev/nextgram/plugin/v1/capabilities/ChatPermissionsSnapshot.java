/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class ChatPermissionsSnapshot {

    private final boolean canSend;
    private final boolean canPost;
    private final boolean canEdit;
    private final boolean canDelete;
    private final boolean canBan;
    private final boolean canPin;
    private final boolean canInvite;
    private final boolean canPromote;
    private final boolean canManageTopics;
    private final boolean admin;
    private final boolean creator;

    public ChatPermissionsSnapshot(
            boolean canSend,
            boolean canPost,
            boolean canEdit,
            boolean canDelete,
            boolean canBan,
            boolean canPin,
            boolean canInvite,
            boolean canPromote,
            boolean canManageTopics,
            boolean admin,
            boolean creator
    ) {
        this.canSend = canSend;
        this.canPost = canPost;
        this.canEdit = canEdit;
        this.canDelete = canDelete;
        this.canBan = canBan;
        this.canPin = canPin;
        this.canInvite = canInvite;
        this.canPromote = canPromote;
        this.canManageTopics = canManageTopics;
        this.admin = admin;
        this.creator = creator;
    }

    public boolean canSend() {
        return canSend;
    }

    public boolean canPost() {
        return canPost;
    }

    public boolean canEdit() {
        return canEdit;
    }

    public boolean canDelete() {
        return canDelete;
    }

    public boolean canBan() {
        return canBan;
    }

    public boolean canPin() {
        return canPin;
    }

    public boolean canInvite() {
        return canInvite;
    }

    public boolean canPromote() {
        return canPromote;
    }

    public boolean canManageTopics() {
        return canManageTopics;
    }

    public boolean admin() {
        return admin;
    }

    public boolean creator() {
        return creator;
    }
}
