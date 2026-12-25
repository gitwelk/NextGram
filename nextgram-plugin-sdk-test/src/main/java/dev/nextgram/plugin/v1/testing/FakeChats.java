/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ChatMemberSnapshot;
import dev.nextgram.plugin.v1.capabilities.ChatPermissionsSnapshot;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public final class FakeChats implements Chats {

    private final PluginPermissions permissions;
    private final Map<Long, DialogSnapshot> dialogs = new LinkedHashMap<>();
    private final Map<Long, List<ChatMemberSnapshot>> members = new LinkedHashMap<>();
    private final Map<Long, ChatPermissionsSnapshot> chatPermissions = new LinkedHashMap<>();

    public FakeChats(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public FakeChats add(DialogSnapshot dialog) {
        dialogs.put(dialog.dialogId(), dialog);
        return this;
    }

    public FakeChats setMembers(long dialogId, List<ChatMemberSnapshot> list) {
        members.put(dialogId, new ArrayList<>(list));
        return this;
    }

    public FakeChats setPermissions(long dialogId, ChatPermissionsSnapshot snapshot) {
        chatPermissions.put(dialogId, snapshot);
        return this;
    }

    @Override
    public DialogSnapshot getDialog(int account, long dialogId) {
        permissions.require(Permissions.CHATS_READ);
        return dialogs.get(dialogId);
    }

    @Override
    public List<DialogSnapshot> getDialogs(int account, int limit) {
        permissions.require(Permissions.CHATS_READ);
        if (limit <= 0) {
            return Collections.emptyList();
        }
        List<DialogSnapshot> result = new ArrayList<>();
        for (DialogSnapshot dialog : dialogs.values()) {
            if (dialog.account() == account) {
                result.add(dialog);
                if (result.size() >= Math.min(limit, 100)) {
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public List<DialogSnapshot> searchDialogs(int account, String query, int limit) {
        permissions.require(Permissions.CHATS_READ);
        String needle = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        if (needle.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        List<DialogSnapshot> result = new ArrayList<>();
        for (DialogSnapshot dialog : dialogs.values()) {
            if (dialog.account() == account
                    && (dialog.title().toLowerCase(Locale.ROOT).contains(needle)
                    || dialog.username().toLowerCase(Locale.ROOT).contains(needle))) {
                result.add(dialog);
                if (result.size() >= Math.min(limit, 50)) {
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public DialogSnapshot getDialogByUsername(int account, String username) {
        permissions.require(Permissions.CHATS_READ);
        if (username == null) {
            return null;
        }
        String normalized = username.startsWith("@") ? username.substring(1) : username;
        normalized = normalized.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        for (DialogSnapshot dialog : dialogs.values()) {
            if (dialog.account() == account && dialog.username().equalsIgnoreCase(normalized)) {
                return dialog;
            }
        }
        return null;
    }

    @Override
    public List<ChatMemberSnapshot> getMembers(int account, long dialogId, int limit, int offset) {
        permissions.require(Permissions.CHATS_MEMBERS_READ);
        List<ChatMemberSnapshot> all = members.getOrDefault(dialogId, Collections.emptyList());
        int from = Math.max(0, Math.min(offset, all.size()));
        int to = Math.max(from, Math.min(from + Math.max(0, limit), all.size()));
        return new ArrayList<>(all.subList(from, to));
    }

    @Override
    public ChatPermissionsSnapshot permissions(int account, long dialogId) {
        permissions.require(Permissions.CHATS_READ);
        return chatPermissions.get(dialogId);
    }

    @Override
    public CompletableFuture<Void> pinDialog(int account, long dialogId, boolean pinned) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        DialogSnapshot existing = dialogs.get(dialogId);
        if (existing != null) {
            dialogs.put(dialogId, new DialogSnapshot(
                    existing.account(), existing.dialogId(), existing.title(), existing.group(),
                    existing.channel(), existing.secret(), existing.unreadCount(), pinned,
                    existing.muted(), existing.archived(), existing.username(),
                    existing.lastMessageDate(), existing.participantsCount(), existing.folderId()));
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> muteDialog(int account, long dialogId, int muteUntil) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        DialogSnapshot existing = dialogs.get(dialogId);
        if (existing != null) {
            dialogs.put(dialogId, new DialogSnapshot(
                    existing.account(), existing.dialogId(), existing.title(), existing.group(),
                    existing.channel(), existing.secret(), existing.unreadCount(), existing.pinned(),
                    muteUntil > 0, existing.archived(), existing.username(),
                    existing.lastMessageDate(), existing.participantsCount(), existing.folderId()));
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> archiveDialog(int account, long dialogId, boolean archived) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        DialogSnapshot existing = dialogs.get(dialogId);
        if (existing != null) {
            dialogs.put(dialogId, new DialogSnapshot(
                    existing.account(), existing.dialogId(), existing.title(), existing.group(),
                    existing.channel(), existing.secret(), existing.unreadCount(), existing.pinned(),
                    existing.muted(), archived, existing.username(),
                    existing.lastMessageDate(), existing.participantsCount(), archived ? 1 : 0));
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> join(int account, long dialogId) {
        permissions.require(Permissions.CHATS_JOIN);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> leave(int account, long dialogId) {
        permissions.require(Permissions.CHATS_JOIN);
        dialogs.remove(dialogId);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<DialogSnapshot> createGroup(CreateGroupRequest request) {
        permissions.require(Permissions.CHATS_CREATE);
        long id = -(1000L + dialogs.size() + 1);
        DialogSnapshot dialog = new DialogSnapshot(0, id, request.title(), true, false, false);
        dialogs.put(id, dialog);
        return CompletableFuture.completedFuture(dialog);
    }

    @Override
    public CompletableFuture<DialogSnapshot> createChannel(CreateChannelRequest request) {
        permissions.require(Permissions.CHATS_CREATE);
        long id = -(2000L + dialogs.size() + 1);
        DialogSnapshot dialog = new DialogSnapshot(0, id, request.title(), false, true, false);
        dialogs.put(id, dialog);
        return CompletableFuture.completedFuture(dialog);
    }
}
