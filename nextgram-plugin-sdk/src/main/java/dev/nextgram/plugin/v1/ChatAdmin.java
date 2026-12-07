/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.capabilities.ChatBannedRights;
import dev.nextgram.plugin.v1.capabilities.InviteLink;
import dev.nextgram.plugin.v1.capabilities.InviteLinkRequest;
import dev.nextgram.plugin.v1.capabilities.MediaSource;

public interface ChatAdmin {

    CompletableFuture<Void> deleteMessagesForAll(int account, long dialogId, int... messageIds);

    CompletableFuture<Void> banMember(int account, long dialogId, long userId, long untilDate);

    CompletableFuture<Void> unbanMember(int account, long dialogId, long userId);

    CompletableFuture<Void> kickMember(int account, long dialogId, long userId);

    CompletableFuture<Void> muteMember(int account, long dialogId, long userId, long untilDate);

    CompletableFuture<Void> unmuteMember(int account, long dialogId, long userId);

    CompletableFuture<Void> promoteMember(int account, long dialogId, long userId, ChatAdminRights rights);

    CompletableFuture<Void> demoteMember(int account, long dialogId, long userId);

    CompletableFuture<Void> restrictMember(int account, long dialogId, long userId, ChatBannedRights rights);

    CompletableFuture<Void> pinMessage(int account, long dialogId, int messageId, boolean pin);

    CompletableFuture<Void> setTitle(int account, long dialogId, String title);

    CompletableFuture<Void> setDescription(int account, long dialogId, String description);

    CompletableFuture<Void> setPhoto(int account, long dialogId, MediaSource photo);

    CompletableFuture<InviteLink> createInviteLink(int account, long dialogId, InviteLinkRequest request);

    CompletableFuture<Void> revokeInviteLink(int account, long dialogId, String link);

    CompletableFuture<List<InviteLink>> getInviteLinks(int account, long dialogId);

    CompletableFuture<Void> clearHistory(int account, long dialogId);

    CompletableFuture<Void> deleteChat(int account, long dialogId);

    CompletableFuture<Void> setSlowMode(int account, long dialogId, int seconds);
}
