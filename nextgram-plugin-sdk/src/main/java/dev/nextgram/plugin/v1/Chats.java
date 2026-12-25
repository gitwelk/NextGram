/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.ChatMemberSnapshot;
import dev.nextgram.plugin.v1.capabilities.ChatPermissionsSnapshot;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public interface Chats {

    DialogSnapshot getDialog(int account, long dialogId);

    List<DialogSnapshot> getDialogs(int account, int limit);

    List<DialogSnapshot> searchDialogs(int account, String query, int limit);

    DialogSnapshot getDialogByUsername(int account, String username);

    List<ChatMemberSnapshot> getMembers(int account, long dialogId, int limit, int offset);

    ChatPermissionsSnapshot permissions(int account, long dialogId);

    CompletableFuture<Void> pinDialog(int account, long dialogId, boolean pinned);

    CompletableFuture<Void> muteDialog(int account, long dialogId, int muteUntil);

    CompletableFuture<Void> archiveDialog(int account, long dialogId, boolean archived);

    CompletableFuture<Void> join(int account, long dialogId);

    CompletableFuture<Void> leave(int account, long dialogId);

    CompletableFuture<DialogSnapshot> createGroup(CreateGroupRequest request);

    CompletableFuture<DialogSnapshot> createChannel(CreateChannelRequest request);
}
