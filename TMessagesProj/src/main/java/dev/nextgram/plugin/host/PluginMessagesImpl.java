package dev.nextgram.plugin.host;

import android.net.Uri;

import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.Reactions.ReactionsLayoutInBubble;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.ui.PluginEntities;
import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.EditTextRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

final class PluginMessagesImpl implements Messages {

    private static final PluginRateLimiter.Limit SENDS_PER_MINUTE =
            new PluginRateLimiter.Limit(20, 60_000L);
    private static final PluginRateLimiter.Limit SENDS_PER_DAY =
            new PluginRateLimiter.Limit(500, 86_400_000L);
    private static final PluginRateLimiter.Limit DELETES_PER_MINUTE =
            new PluginRateLimiter.Limit(60, 60_000L);
    private static final PluginRateLimiter.Limit DELETES_PER_DAY =
            new PluginRateLimiter.Limit(2000, 86_400_000L);

    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final String pluginId;
    private final PluginRateLimiter rateLimiter = new PluginRateLimiter();

    PluginMessagesImpl(PluginPermissions permissions) {
        this(permissions, null, "");
    }

    PluginMessagesImpl(PluginPermissions permissions, PluginAuditLog audit, String pluginId) {
        this.permissions = permissions;
        this.audit = audit;
        this.pluginId = pluginId != null ? pluginId : "";
    }

    @Override
    public MessageSnapshot getMessage(int account, long dialogId, int messageId) {
        permissions.require(Permissions.MESSAGES_READ);
        if (!available(account, dialogId) || messageId == 0) {
            return null;
        }
        return MainThreadReads.read(() -> find(account, dialogId, messageId));
    }

    @Override
    public List<MessageSnapshot> getMessages(int account, long dialogId, int limit, int offset) {
        permissions.require(Permissions.MESSAGES_READ);
        int safeLimit = ReadLimits.messages(limit);
        int safeOffset = ReadLimits.offset(offset);
        if (!available(account, dialogId) || safeLimit == 0) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> page(account, dialogId, safeLimit, safeOffset));
    }

    @Override
    public List<MessageSnapshot> searchMessages(int account, long dialogId, String query, int limit) {
        permissions.require(Permissions.MESSAGES_READ);
        int safeLimit = ReadLimits.search(limit);
        if (!available(account, dialogId) || safeLimit == 0) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> search(account, dialogId, query, safeLimit));
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendText(SendTextRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        String argumentError = textRequestError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        if (CapabilityValidation.requiresAutomation(request.origin())) {
            permissions.require(Permissions.MESSAGES_AUTOMATION);
        }
        long now = System.currentTimeMillis();
        if (!withinSendLimit(request.account(), now)) {
            record("send_text", request.account(), request.dialogId(), 0, null, CapabilityValidation.E_RATE_LIMITED);
            return CapabilityValidation.failed(
                    CapabilityValidation.E_RATE_LIMITED, "message send rate limit exceeded");
        }
        try {
            MessageSnapshot snapshot = MainThreadReads.read(() -> {
                SendMessagesHelper.SendMessageParams params =
                        SendMessagesHelper.SendMessageParams.of(request.text(), request.dialogId());
                params.notify = !request.silent();
                params.scheduleDate = CapabilityValidation.scheduleDate(request.scheduleDate());
                params.entities = PluginEntities.toTelegram(request.entities());
                params.replyToMsg = replyMessage(
                        request.account(), request.dialogId(), request.replyToMessageId());
                params.replyToTopMsg = topicMessage(
                        request.account(), request.dialogId(), request.topicId());
                SendMessagesHelper.getInstance(request.account()).sendMessage(params);
                return pendingText(
                        request.account(),
                        request.dialogId(),
                        request.text(),
                        request.entities(),
                        request.replyToMessageId());
            });
            record("send_text", request.account(), request.dialogId(), 0, null, "ok");
            return CompletableFuture.completedFuture(snapshot);
        } catch (RuntimeException error) {
            record("send_text", request.account(), request.dialogId(), 0, null, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendMedia(SendMediaRequest request) {
        permissions.require(Permissions.MEDIA_WRITE);
        permissions.require(Permissions.MESSAGES_SEND);
        String argumentError = mediaRequestError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        if (CapabilityValidation.requiresAutomation(request.origin())) {
            permissions.require(Permissions.MESSAGES_AUTOMATION);
        }
        String path = resolveLocalPath(request.source(), pluginId);
        Uri uri = request.source().kind() == MediaSource.Kind.FILE
                ? Uri.parse(request.source().contentUri())
                : null;
        if (uri != null) {
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime != null) {
                String authority = PluginMediaUris.providerAuthority(
                        runtime.appContext().getPackageName());
                String raw = request.source().contentUri();
                if (PluginMediaUris.isOwnProviderUri(authority, raw)
                        && !PluginMediaUris.isPluginMediaUri(authority, raw)) {
                    record("send_media", request.account(), request.dialogId(), 0, null,
                            CapabilityValidation.E_INVALID_ARGUMENT);
                    return CapabilityValidation.failed(
                            CapabilityValidation.E_INVALID_ARGUMENT,
                            "Media URI is outside the plugin media cache");
                }
            }
        }
        if (path == null && uri == null) {
            record("send_media", request.account(), request.dialogId(), 0, null,
                    CapabilityValidation.E_INVALID_ARGUMENT);
            return CapabilityValidation.failed(
                    CapabilityValidation.E_INVALID_ARGUMENT, "Unsupported media source");
        }
        long now = System.currentTimeMillis();
        if (!withinSendLimit(request.account(), now)) {
            record("send_media", request.account(), request.dialogId(), 0, null,
                    CapabilityValidation.E_RATE_LIMITED);
            return CapabilityValidation.failed(
                    CapabilityValidation.E_RATE_LIMITED, "message send rate limit exceeded");
        }
        try {
            MessageSnapshot snapshot = MainThreadReads.read(() -> {
                dispatchMedia(request, path, uri);
                return pendingMedia(request);
            });
            record("send_media", request.account(), request.dialogId(), 0, null, "ok");
            return CompletableFuture.completedFuture(snapshot);
        } catch (RuntimeException error) {
            record("send_media", request.account(), request.dialogId(), 0, null, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<MessageSnapshot> editText(EditTextRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        permissions.require(Permissions.MESSAGES_MODIFY);
        String argumentError = editRequestError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            MessageSnapshot snapshot = MainThreadReads.read(() -> {
                MessageObject target = message(request.account(), request.dialogId(), request.messageId());
                if (target == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_INVALID_ARGUMENT, "message was not found");
                }
                if (!target.isOut() && !canEditForeign(request.account(), request.dialogId())) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_PERMISSION, "editing another sender requires chat admin rights");
                }
                BaseFragment fragment = activeFragment();
                if (fragment == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "active chat fragment is unavailable");
                }
                int requestId = SendMessagesHelper.getInstance(request.account()).editMessage(
                        target,
                        request.text(),
                        true,
                        fragment,
                        PluginEntities.toTelegram(request.entities()),
                        0,
                        0);
                if (requestId == 0) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "message edit was rejected by the current chat state");
                }
                return pendingEdit(request);
            });
            record("edit_text", request.account(), request.dialogId(), 0,
                    new int[]{request.messageId()}, "ok");
            return CompletableFuture.completedFuture(snapshot);
        } catch (RuntimeException error) {
            record("edit_text", request.account(), request.dialogId(), 0,
                    new int[]{request.messageId()}, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<Void> deleteMessages(DeleteRequest request) {
        permissions.require(Permissions.MESSAGES_MODIFY);
        String argumentError = deleteRequestError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            boolean forAll = request.mode() == DeleteMode.FOR_ALL;
            if (forAll) {
                permissions.require(Permissions.CHATS_ADMIN);
                MainThreadReads.read(() -> {
                    if (!canDeleteForAll(request.account(), request.dialogId(), request.messageIds())) {
                        throw CapabilityValidation.error(
                                CapabilityValidation.E_PERMISSION,
                                "deleting messages for all requires a current chat admin right");
                    }
                    return null;
                });
            }
            long now = System.currentTimeMillis();
            if (!withinDeleteLimit(request.account(), now)) {
                record("delete_messages", request.account(), request.dialogId(), 0,
                        request.messageIds(), CapabilityValidation.E_RATE_LIMITED);
                return CapabilityValidation.failed(
                        CapabilityValidation.E_RATE_LIMITED, "message delete rate limit exceeded");
            }
            MainThreadReads.read(() -> {
                ArrayList<Integer> ids = new ArrayList<>(request.messageIds().length);
                for (int messageId : request.messageIds()) {
                    ids.add(messageId);
                }
                MessagesController.getInstance(request.account()).deleteMessages(
                        ids, null, null, request.dialogId(), 0, forAll, 0);
                return null;
            });
            record("delete_messages", request.account(), request.dialogId(), 0, request.messageIds(), "ok");
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            record("delete_messages", request.account(), request.dialogId(), 0,
                    request.messageIds(), CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<List<MessageSnapshot>> forwardMessages(ForwardRequest request) {
        permissions.require(Permissions.MESSAGES_SEND);
        permissions.require(Permissions.MESSAGES_MODIFY);
        String argumentError = forwardRequestError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            List<MessageSnapshot> snapshots = MainThreadReads.read(() -> {
                ArrayList<MessageObject> messages = new ArrayList<>();
                for (int messageId : request.messageIds()) {
                    MessageObject message = message(request.account(), request.fromDialogId(), messageId);
                    if (message == null || !PluginMessageSnapshots.readable(message)) {
                        throw CapabilityValidation.error(
                                CapabilityValidation.E_INVALID_ARGUMENT,
                                "message was not found: " + messageId);
                    }
                    messages.add(message);
                }
                SendMessagesHelper.getInstance(request.account()).sendMessage(
                        messages,
                        request.toDialogId(),
                        false,
                        false,
                        !request.silent(),
                        0,
                        0);
                return forwardedSnapshots(request, messages);
            });
            record("forward_messages", request.account(), request.toDialogId(), 0,
                    request.messageIds(), "ok");
            return CompletableFuture.completedFuture(snapshots);
        } catch (RuntimeException error) {
            record("forward_messages", request.account(), request.toDialogId(), 0,
                    request.messageIds(), CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<Void> sendReaction(ReactionRequest request) {
        permissions.require(Permissions.MESSAGES_REACT);
        String argumentError = reactionError(request);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                MessageObject target = message(request.account(), request.dialogId(), request.messageId());
                if (target == null || !PluginMessageSnapshots.readable(target)) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_INVALID_ARGUMENT, "message was not found");
                }
                BaseFragment fragment = activeFragment();
                if (fragment == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "active chat fragment is unavailable");
                }
                ArrayList<ReactionsLayoutInBubble.VisibleReaction> visible = new ArrayList<>();
                ReactionsLayoutInBubble.VisibleReaction added = null;
                if (!request.remove()) {
                    added = ReactionsLayoutInBubble.VisibleReaction.fromEmojicon(request.reaction());
                    visible.add(added);
                }
                SendMessagesHelper.getInstance(request.account()).sendReaction(
                        target,
                        visible,
                        added,
                        false,
                        false,
                        fragment,
                        () -> result.complete(null));
                return null;
            });
            record("send_reaction", request.account(), request.dialogId(), 0,
                    new int[]{request.messageId()}, "ok");
        } catch (RuntimeException error) {
            record("send_reaction", request.account(), request.dialogId(), 0,
                    new int[]{request.messageId()}, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> markAsRead(int account, long dialogId) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        String argumentError = dialogOnlyError(account, dialogId);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            MainThreadReads.read(() -> {
                MessagesController.getInstance(account).markDialogAsReadNow(dialogId, 0);
                return null;
            });
            record("mark_as_read", account, dialogId, 0, null, "ok");
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            record("mark_as_read", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<Void> sendTyping(int account, long dialogId) {
        permissions.require(Permissions.MESSAGES_SEND);
        String argumentError = dialogOnlyError(account, dialogId);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            MainThreadReads.read(() -> {
                MessagesController.getInstance(account).sendTyping(dialogId, 0, 0, 0);
                return null;
            });
            record("send_typing", account, dialogId, 0, null, "ok");
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            record("send_typing", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    @Override
    public CompletableFuture<Void> saveDraft(int account, long dialogId, String text) {
        permissions.require(Permissions.MESSAGES_SEND);
        String argumentError = dialogOnlyError(account, dialogId);
        if (argumentError == null) {
            argumentError = CapabilityValidation.editTextError(text);
        }
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        try {
            MainThreadReads.read(() -> {
                MediaDataController.getInstance(account).saveDraft(
                        dialogId, 0, text, null, null, false, 0);
                return null;
            });
            record("save_draft", account, dialogId, 0, null, "ok");
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            record("save_draft", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return failedFrom(error);
        }
    }

    private void dispatchMedia(SendMediaRequest request, String path, Uri uri) {
        AccountInstance instance = AccountInstance.getInstance(request.account());
        ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();
        boolean notify = !request.silent();
        int scheduleDate = CapabilityValidation.scheduleDate(request.scheduleDate());
        MessageObject replyTo = replyMessage(request.account(), request.dialogId(), request.replyToMessageId());
        MessageObject topic = topicMessage(request.account(), request.dialogId(), request.topicId());
        if (request.kind() == MediaKind.PHOTO) {
            SendMessagesHelper.prepareSendingPhoto(
                    instance,
                    path,
                    uri,
                    request.dialogId(),
                    replyTo,
                    topic,
                    null,
                    request.caption(),
                    entities,
                    null,
                    null,
                    0,
                    null,
                    notify,
                    scheduleDate,
                    0,
                    null);
        } else {
            SendMessagesHelper.prepareSendingDocument(
                    instance,
                    path,
                    path,
                    uri,
                    request.caption(),
                    request.source().mimeType(),
                    request.dialogId(),
                    replyTo,
                    topic,
                    null,
                    null,
                    null,
                    notify,
                    scheduleDate,
                    null,
                    null,
                    false);
        }
    }

    private String textRequestError(SendTextRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.dialogId());
        }
        if (error == null) {
            error = CapabilityValidation.textError(request.text());
        }
        if (error == null) {
            error = CapabilityValidation.entitiesError(request.text(), request.entities());
        }
        if (error == null) {
            error = PluginActionLinks.actionLinksError(pluginId, request.entities());
        }
        if (error == null) {
            error = CapabilityValidation.topicIdError(request.topicId());
        }
        return error;
    }

    private static String mediaRequestError(SendMediaRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.dialogId());
        }
        if (error == null && request.kind() == null) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": media kind is required";
        }
        if (error == null) {
            error = CapabilityValidation.mediaSourceError(request.source());
        }
        if (error == null) {
            error = CapabilityValidation.captionError(request.caption());
        }
        if (error == null) {
            error = CapabilityValidation.topicIdError(request.topicId());
        }
        return error;
    }

    private String editRequestError(EditTextRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.dialogId());
        }
        if (error == null && request.messageId() <= 0) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": message id must be positive";
        }
        if (error == null) {
            error = CapabilityValidation.editTextError(request.text());
        }
        if (error == null) {
            error = CapabilityValidation.entitiesError(request.text(), request.entities());
        }
        if (error == null) {
            error = PluginActionLinks.actionLinksError(pluginId, request.entities());
        }
        return error;
    }

    private static String deleteRequestError(DeleteRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.dialogId());
        }
        if (error == null) {
            error = CapabilityValidation.messageIdsError(request.messageIds());
        }
        if (error == null && request.mode() == null) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": delete mode is required";
        }
        return error;
    }

    private static String forwardRequestError(ForwardRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.fromDialogId());
        }
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.toDialogId());
        }
        if (error == null && request.fromDialogId() == request.toDialogId()) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": source and destination dialogs must differ";
        }
        if (error == null) {
            error = CapabilityValidation.messageIdsError(request.messageIds());
        }
        return error;
    }

    private static String reactionError(ReactionRequest request) {
        if (request == null) {
            return "request is required";
        }
        String error = CapabilityValidation.accountError(request.account());
        if (error == null) {
            error = CapabilityValidation.dialogIdError(request.dialogId());
        }
        if (error == null && request.messageId() <= 0) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": message id must be positive";
        }
        if (error == null && !request.remove()
                && (request.reaction() == null || request.reaction().isEmpty())) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": reaction is required";
        }
        return error;
    }

    private static String dialogOnlyError(int account, long dialogId) {
        String error = CapabilityValidation.accountError(account);
        return error != null ? error : CapabilityValidation.dialogIdError(dialogId);
    }

    private static MessageSnapshot pendingText(
            int account,
            long dialogId,
            String text,
            List<MessageEntity> entities,
            long replyToMessageId) {
        long senderId = clientUserId(account);
        return PluginMessageSnapshots.create(
                account,
                dialogId,
                0,
                nowSeconds(),
                senderId,
                peerName(account, senderId),
                true,
                MessageKind.TEXT,
                text,
                null,
                entities,
                false,
                replyToMessageId);
    }

    private MessageSnapshot pendingMedia(SendMediaRequest request) {
        long senderId = clientUserId(request.account());
        return PluginMessageSnapshots.create(
                request.account(),
                request.dialogId(),
                0,
                nowSeconds(),
                senderId,
                peerName(request.account(), senderId),
                true,
                mediaKind(request.kind()),
                null,
                request.caption(),
                null,
                false,
                request.replyToMessageId());
    }

    private static MessageSnapshot pendingEdit(EditTextRequest request) {
        long senderId = clientUserId(request.account());
        return PluginMessageSnapshots.create(
                request.account(),
                request.dialogId(),
                request.messageId(),
                nowSeconds(),
                senderId,
                peerName(request.account(), senderId),
                true,
                MessageKind.TEXT,
                request.text(),
                null,
                request.entities(),
                false);
    }

    private static List<MessageSnapshot> forwardedSnapshots(
            ForwardRequest request, List<MessageObject> messages) {
        List<MessageSnapshot> result = new ArrayList<>(messages.size());
        long senderId = clientUserId(request.account());
        String senderName = peerName(request.account(), senderId);
        for (MessageObject message : messages) {
            MessageSnapshot source = PluginMessageSnapshots.snapshot(request.account(), message);
            if (source == null) {
                continue;
            }
            result.add(new MessageSnapshot(
                    request.account(),
                    request.toDialogId(),
                    0,
                    source.date(),
                    senderId,
                    senderName,
                    true,
                    source.kind(),
                    source.text(),
                    source.caption(),
                    source.entities(),
                    false,
                    0));
        }
        return result;
    }

    private static MessageKind mediaKind(MediaKind kind) {
        switch (kind) {
            case PHOTO:
                return MessageKind.PHOTO;
            case DOCUMENT:
                return MessageKind.FILE;
            case VOICE:
                return MessageKind.VOICE;
            case STICKER:
                return MessageKind.STICKER;
            default:
                return MessageKind.OTHER;
        }
    }

    private static boolean canEditForeign(int account, long dialogId) {
        if (dialogId > 0) {
            return false;
        }
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
        return chat != null && (chat.creator
                || ChatObject.canChangeChatInfo(chat)
                || chat.admin_rights != null && chat.admin_rights.edit_messages);
    }

    private static boolean canDeleteForAll(int account, long dialogId, int[] messageIds) {
        long selfId = clientUserId(account);
        boolean foreign = false;
        for (int messageId : messageIds) {
            MessageObject message = message(account, dialogId, messageId);
            if (message == null || message.getFromChatId() != selfId) {
                foreign = true;
                break;
            }
        }
        if (!foreign) {
            return true;
        }
        if (dialogId > 0) {
            return false;
        }
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
        return chat != null && (chat.creator
                || ChatObject.canBlockUsers(chat)
                || chat.admin_rights != null && chat.admin_rights.delete_messages);
    }

    private static boolean available(int account, long dialogId) {
        return UserConfig.isValidAccount(account)
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    private boolean withinSendLimit(int account, long now) {
        String minuteKey = "send:minute:" + pluginId + ":" + account;
        String dayKey = "send:day:" + pluginId + ":" + account;
        if (rateLimiter.count(minuteKey, SENDS_PER_MINUTE, now) >= SENDS_PER_MINUTE.count()) {
            return false;
        }
        if (rateLimiter.count(dayKey, SENDS_PER_DAY, now) >= SENDS_PER_DAY.count()) {
            return false;
        }
        rateLimiter.tryAcquire(minuteKey, SENDS_PER_MINUTE, now);
        rateLimiter.tryAcquire(dayKey, SENDS_PER_DAY, now);
        return true;
    }

    private boolean withinDeleteLimit(int account, long now) {
        String minuteKey = "delete:minute:" + pluginId + ":" + account;
        String dayKey = "delete:day:" + pluginId + ":" + account;
        if (rateLimiter.count(minuteKey, DELETES_PER_MINUTE, now) >= DELETES_PER_MINUTE.count()) {
            return false;
        }
        if (rateLimiter.count(dayKey, DELETES_PER_DAY, now) >= DELETES_PER_DAY.count()) {
            return false;
        }
        rateLimiter.tryAcquire(minuteKey, DELETES_PER_MINUTE, now);
        rateLimiter.tryAcquire(dayKey, DELETES_PER_DAY, now);
        return true;
    }

    private void record(
            String action, int account, long dialogId, long targetId, int[] messageIds, String result) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId, action, account, dialogId, targetId, messageIds, result, System.currentTimeMillis());
    }

    private static String messageOf(Throwable error) {
        String message = error.getMessage();
        return message != null && !message.isEmpty() ? message : error.getClass().getSimpleName();
    }

    private static <T> CompletableFuture<T> failedFrom(RuntimeException error) {
        String message = messageOf(error);
        if (message.startsWith("E_")) {
            return CapabilityValidation.rejected(message);
        }
        return CapabilityValidation.failed(CapabilityValidation.E_TELEGRAM, message);
    }

    private static long clientUserId(int account) {
        return UserConfig.getInstance(account).getClientUserId();
    }

    private static long nowSeconds() {
        return System.currentTimeMillis() / 1000L;
    }

    private static String peerName(int account, long peerId) {
        if (peerId > 0) {
            TLRPC.User user = MessagesController.getInstance(account).getUser(peerId);
            return user != null ? UserObject.getUserName(user) : "";
        }
        if (peerId < 0) {
            TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-peerId);
            return chat != null && chat.title != null ? chat.title : "";
        }
        return "";
    }

    private static BaseFragment activeFragment() {
        try {
            return LaunchActivity.getLastFragment();
        } catch (RuntimeException error) {
            return null;
        }
    }

    private static MessageObject message(int account, long dialogId, int messageId) {
        List<MessageObject> source = MessagesController.getInstance(account).dialogMessage.get(dialogId);
        if (source == null) {
            return null;
        }
        for (MessageObject message : source) {
            if (message != null && message.getId() == messageId) {
                return message;
            }
        }
        return null;
    }

    private static MessageObject replyMessage(int account, long dialogId, int replyToMessageId) {
        if (replyToMessageId <= 0) {
            return null;
        }
        MessageObject reply = message(account, dialogId, replyToMessageId);
        if (reply == null) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "reply message was not found");
        }
        return reply;
    }

    private static MessageObject topicMessage(int account, long dialogId, int topicId) {
        if (topicId <= 1) {
            return null;
        }
        MessageObject topic = message(account, dialogId, topicId);
        if (topic == null) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "topic message was not found");
        }
        boolean topicTop = topic.isTopicMainMessage
                || topic.messageOwner != null
                && topic.messageOwner.action instanceof TLRPC.TL_messageActionTopicCreate;
        if (!topicTop) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "topic id must be a topic top message id");
        }
        topic.isTopicMainMessage = true;
        return topic;
    }

    static String resolveLocalPath(MediaSource source, String pluginId) {
        if (source == null) {
            return null;
        }
        switch (source.kind()) {
            case ASSET:
                return assetPath(pluginId, source.assetPath());
            case BYTES:
                return writeBytes(source, pluginId);
            default:
                return null;
        }
    }

    static String copyContentUriToCache(String contentUri, String pluginId) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || contentUri == null) {
            return null;
        }
        try (InputStream input = runtime.appContext().getContentResolver().openInputStream(Uri.parse(contentUri))) {
            if (input == null) {
                return null;
            }
            File target = new File(cacheDir(pluginId), System.currentTimeMillis() + "-upload.bin");
            writeStream(input, target);
            return target.getAbsolutePath();
        } catch (IOException | SecurityException error) {
            return null;
        }
    }

    private static String assetPath(String pluginId, String entry) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || entry == null) {
            return null;
        }
        InstalledPlugin plugin = runtime.installedPlugin(pluginId);
        if (plugin == null || plugin.payloadPath() == null) {
            return null;
        }
        try {
            File root = new File(plugin.payloadPath()).getCanonicalFile();
            File target = new File(root, entry).getCanonicalFile();
            String rootPath = root.getPath();
            String targetPath = target.getPath();
            if (!targetPath.equals(rootPath) && !targetPath.startsWith(rootPath + File.separator)) {
                return null;
            }
            return target.isFile() ? targetPath : null;
        } catch (IOException error) {
            return null;
        }
    }

    private static String writeBytes(MediaSource source, String pluginId) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return null;
        }
        try {
            File target = new File(
                    cacheDir(pluginId),
                    System.currentTimeMillis() + "-" + CapabilityValidation.mediaFileName(source));
            try (OutputStream output = new FileOutputStream(target)) {
                output.write(source.bytes());
            }
            return target.getAbsolutePath();
        } catch (IOException error) {
            return null;
        }
    }

    private static File cacheDir(String pluginId) {
        PluginRuntime runtime = PluginRuntime.get();
        File dir = new File(runtime.appContext().getCacheDir(), "plugins/" + pluginId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Plugin cache directory is unavailable");
        }
        return dir;
    }

    private static void writeStream(InputStream input, File target) throws IOException {
        try (OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
    }

    private static List<MessageSnapshot> page(int account, long dialogId, int limit, int offset) {
        List<MessageObject> source = messages(account, dialogId);
        if (source == null) {
            return Collections.emptyList();
        }
        List<MessageSnapshot> result = new ArrayList<>(Math.min(limit, source.size()));
        int skipped = 0;
        for (MessageObject message : source) {
            if (!PluginMessageSnapshots.readable(message)) {
                continue;
            }
            if (skipped < offset) {
                skipped++;
                continue;
            }
            result.add(PluginMessageSnapshots.snapshot(account, message));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private static List<MessageSnapshot> search(int account, long dialogId, String query, int limit) {
        List<MessageObject> source = messages(account, dialogId);
        if (source == null) {
            return Collections.emptyList();
        }
        List<MessageSnapshot> result = new ArrayList<>(Math.min(limit, source.size()));
        for (MessageObject message : source) {
            if (!PluginMessageSnapshots.readable(message)) {
                continue;
            }
            if (!ReadFilters.matches(message.messageText, message.caption, query)) {
                continue;
            }
            result.add(PluginMessageSnapshots.snapshot(account, message));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private static MessageSnapshot find(int account, long dialogId, int messageId) {
        MessageObject message = message(account, dialogId, messageId);
        if (message == null || !PluginMessageSnapshots.readable(message)) {
            return null;
        }
        return PluginMessageSnapshots.snapshot(account, message);
    }

    private static List<MessageObject> messages(int account, long dialogId) {
        return MessagesController.getInstance(account).dialogMessage.get(dialogId);
    }
}
