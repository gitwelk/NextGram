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

import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.EditTextRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class FakeMessages implements Messages {

    private final PluginPermissions permissions;
    private final List<MessageSnapshot> messages = new ArrayList<>();
    private final List<SendTextRequest> sentTexts = new ArrayList<>();
    private final Map<Long, String> drafts = new LinkedHashMap<>();
    private int nextMessageId = 100;

    public FakeMessages(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public FakeMessages add(MessageSnapshot message) {
        messages.add(message);
        return this;
    }

    public List<SendTextRequest> sentTexts() {
        return Collections.unmodifiableList(sentTexts);
    }

    public Map<Long, String> drafts() {
        return Collections.unmodifiableMap(drafts);
    }

    @Override
    public MessageSnapshot getMessage(int account, long dialogId, int messageId) {
        permissions.require(Permissions.MESSAGES_READ);
        for (MessageSnapshot message : messages) {
            if (message.account() == account && message.dialogId() == dialogId && message.messageId() == messageId) {
                return message;
            }
        }
        return null;
    }

    @Override
    public List<MessageSnapshot> getMessages(int account, long dialogId, int limit, int offset) {
        permissions.require(Permissions.MESSAGES_READ);
        List<MessageSnapshot> matching = new ArrayList<>();
        for (MessageSnapshot message : messages) {
            if (message.account() == account && message.dialogId() == dialogId) {
                matching.add(message);
            }
        }
        int from = Math.max(0, Math.min(offset, matching.size()));
        int to = Math.max(from, Math.min(from + Math.max(0, limit), matching.size()));
        return new ArrayList<>(matching.subList(from, to));
    }

    @Override
    public List<MessageSnapshot> searchMessages(int account, long dialogId, String query, int limit) {
        permissions.require(Permissions.MESSAGES_READ);
        String needle = query != null ? query.toLowerCase(Locale.ROOT) : "";
        List<MessageSnapshot> result = new ArrayList<>();
        for (MessageSnapshot message : messages) {
            String text = message.text() != null ? message.text().toLowerCase(Locale.ROOT) : "";
            if (message.account() == account && message.dialogId() == dialogId && text.contains(needle)) {
                result.add(message);
                if (result.size() >= Math.max(0, limit)) {
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendText(SendTextRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        sentTexts.add(request);
        MessageSnapshot snapshot = new MessageSnapshot(
                request.account(), request.dialogId(), nextMessageId++, System.currentTimeMillis() / 1000L,
                0, "Self", true, MessageKind.TEXT, request.text(), null,
                request.entities(), false, request.replyToMessageId());
        messages.add(snapshot);
        return CompletableFuture.completedFuture(snapshot);
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendMedia(SendMediaRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        MessageKind kind = MessageKind.OTHER;
        if (request.kind() != null) {
            switch (request.kind()) {
                case PHOTO -> kind = MessageKind.PHOTO;
                case DOCUMENT -> kind = MessageKind.FILE;
                case VOICE -> kind = MessageKind.VOICE;
                case STICKER -> kind = MessageKind.STICKER;
            }
        }
        MessageSnapshot snapshot = new MessageSnapshot(
                request.account(), request.dialogId(), nextMessageId++, System.currentTimeMillis() / 1000L,
                0, "Self", true, kind, null, request.caption(),
                Collections.emptyList(), false, request.replyToMessageId());
        messages.add(snapshot);
        return CompletableFuture.completedFuture(snapshot);
    }

    @Override
    public CompletableFuture<MessageSnapshot> editText(EditTextRequest request) {
        permissions.require(Permissions.MESSAGES_MODIFY);
        MessageSnapshot updated = new MessageSnapshot(
                request.account(), request.dialogId(), request.messageId(), System.currentTimeMillis() / 1000L,
                0, "Self", true, MessageKind.TEXT, request.text(), null,
                Collections.emptyList(), false, 0);
        messages.removeIf(item -> item.account() == request.account()
                && item.dialogId() == request.dialogId() && item.messageId() == request.messageId());
        messages.add(updated);
        return CompletableFuture.completedFuture(updated);
    }

    @Override
    public CompletableFuture<Void> deleteMessages(DeleteRequest request) {
        permissions.require(Permissions.MESSAGES_MODIFY);
        for (int messageId : request.messageIds()) {
            messages.removeIf(item -> item.account() == request.account()
                    && item.dialogId() == request.dialogId() && item.messageId() == messageId);
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<List<MessageSnapshot>> forwardMessages(ForwardRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        List<MessageSnapshot> forwarded = new ArrayList<>();
        for (int messageId : request.messageIds()) {
            MessageSnapshot source = getMessage(request.account(), request.fromDialogId(), messageId);
            if (source != null) {
                MessageSnapshot copy = new MessageSnapshot(
                        request.account(), request.toDialogId(), nextMessageId++,
                        System.currentTimeMillis() / 1000L, 0, "Self", true,
                        source.kind(), source.text(), source.caption(), source.entities(), false, 0);
                messages.add(copy);
                forwarded.add(copy);
            }
        }
        return CompletableFuture.completedFuture(forwarded);
    }

    @Override
    public CompletableFuture<Void> sendReaction(ReactionRequest request) {
        permissions.require(Permissions.MESSAGES_REACT);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> markAsRead(int account, long dialogId) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> sendTyping(int account, long dialogId) {
        permissions.require(Permissions.MESSAGES_SEND);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> saveDraft(int account, long dialogId, String text) {
        permissions.require(Permissions.MESSAGES_SEND);
        drafts.put(dialogId, text);
        return CompletableFuture.completedFuture(null);
    }
}
