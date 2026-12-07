/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.EditTextRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public interface Messages {

    MessageSnapshot getMessage(int account, long dialogId, int messageId);

    List<MessageSnapshot> getMessages(int account, long dialogId, int limit, int offset);

    List<MessageSnapshot> searchMessages(int account, long dialogId, String query, int limit);

    CompletableFuture<MessageSnapshot> sendText(SendTextRequest request);

    CompletableFuture<MessageSnapshot> sendMedia(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> editText(EditTextRequest request);

    CompletableFuture<Void> deleteMessages(DeleteRequest request);

    CompletableFuture<List<MessageSnapshot>> forwardMessages(ForwardRequest request);

    CompletableFuture<Void> sendReaction(ReactionRequest request);

    CompletableFuture<Void> markAsRead(int account, long dialogId);

    CompletableFuture<Void> sendTyping(int account, long dialogId);

    CompletableFuture<Void> saveDraft(int account, long dialogId, String text);
}
