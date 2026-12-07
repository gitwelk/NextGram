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

    List<ChatMemberSnapshot> getMembers(int account, long dialogId, int limit, int offset);

    ChatPermissionsSnapshot permissions(int account, long dialogId);

    CompletableFuture<Void> join(int account, long dialogId);

    CompletableFuture<Void> leave(int account, long dialogId);

    CompletableFuture<DialogSnapshot> createGroup(CreateGroupRequest request);

    CompletableFuture<DialogSnapshot> createChannel(CreateChannelRequest request);
}
