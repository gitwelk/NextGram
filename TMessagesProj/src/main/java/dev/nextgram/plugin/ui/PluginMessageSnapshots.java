package dev.nextgram.plugin.ui;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class PluginMessageSnapshots {

    private PluginMessageSnapshots() {
    }

    public static MessageSnapshot snapshot(int account, MessageObject message) {
        if (message == null) {
            return null;
        }
        TLRPC.Message owner = message.messageOwner;
        if (owner == null) {
            return create(account, 0, 0, 0, 0, "", false, MessageKind.OTHER, null, null, null, false);
        }
        long senderId = message.getFromChatId();
        return create(
                account,
                message.getDialogId(),
                message.getId(),
                owner.date,
                senderId,
                peerName(account, senderId),
                message.isOut(),
                messageKind(message),
                message.messageText,
                message.caption,
                PluginEntities.toSdk(owner.entities),
                message.isSecret(),
                message.getReplyMsgId()
        );
    }

    public static MessageSnapshot minimal(int account, long dialogId, int messageId) {
        return create(account, dialogId, messageId, 0, 0, "", false, MessageKind.OTHER, "", null, null, false);
    }

    public static boolean readable(MessageObject message) {
        if (message == null || message.messageOwner == null) {
            return false;
        }
        if (message.isSecret() || DialogObject.isEncryptedDialog(message.getDialogId())) {
            return false;
        }
        return !message.scheduled && !message.isQuickReply() && !message.isWelcomeMessage();
    }

    public static MessageSnapshot create(
            int account,
            long dialogId,
            int messageId,
            long date,
            long senderId,
            String senderName,
            boolean outgoing,
            MessageKind kind,
            CharSequence text,
            CharSequence caption,
            List<MessageEntity> entities,
            boolean secret
    ) {
        return create(
                account,
                dialogId,
                messageId,
                date,
                senderId,
                senderName,
                outgoing,
                kind,
                text,
                caption,
                entities,
                secret,
                0);
    }

    public static MessageSnapshot create(
            int account,
            long dialogId,
            int messageId,
            long date,
            long senderId,
            String senderName,
            boolean outgoing,
            MessageKind kind,
            CharSequence text,
            CharSequence caption,
            List<MessageEntity> entities,
            boolean secret,
            long replyToMessageId
    ) {
        return new MessageSnapshot(
                account,
                dialogId,
                messageId,
                date,
                senderId,
                senderName,
                outgoing,
                kind,
                text(text),
                text(caption),
                entities,
                secret,
                replyToMessageId
        );
    }

    private static String peerName(int account, long peerId) {
        MessagesController controller = MessagesController.getInstance(account);
        if (peerId > 0) {
            TLRPC.User user = controller.getUser(peerId);
            return user != null ? UserObject.getUserName(user) : "";
        }
        if (peerId < 0) {
            TLRPC.Chat chat = controller.getChat(-peerId);
            return chat != null && chat.title != null ? chat.title : "";
        }
        return "";
    }

    private static MessageKind messageKind(MessageObject message) {
        if (message.messageOwner == null) {
            return MessageKind.OTHER;
        }
        if (message.isPhoto()) {
            return MessageKind.PHOTO;
        }
        if (message.isGif()) {
            return MessageKind.GIF;
        }
        if (message.isVideo()) {
            return MessageKind.VIDEO;
        }
        if (message.isVoice()) {
            return MessageKind.VOICE;
        }
        if (message.isSticker()) {
            return MessageKind.STICKER;
        }
        if (message.isPoll()) {
            return MessageKind.POLL;
        }
        if (message.isLocation()) {
            return MessageKind.LOCATION;
        }
        if (message.messageOwner.media instanceof TLRPC.TL_messageMediaContact) {
            return MessageKind.CONTACT;
        }
        if (!message.isMediaEmpty()) {
            return MessageKind.FILE;
        }
        if (message.messageOwner.action != null) {
            return MessageKind.SERVICE;
        }
        return MessageKind.TEXT;
    }

    private static String text(CharSequence value) {
        return value != null ? value.toString() : null;
    }

}
