package dev.nextgram.plugin.host;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;

import java.util.List;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.events.MessageEvent;
import dev.nextgram.plugin.v1.events.MessageSendFailedEvent;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class PluginMessageEvents {

    private static final MessageEventGate gate = new MessageEventGate();

    private PluginMessageEvents() {
    }

    public static void received(int account, MessageObject message) {
        publishMessageEvent(MessageEvent.Type.RECEIVED, account, message);
    }

    public static void sent(int account, MessageObject message) {
        publishMessageEvent(MessageEvent.Type.SENT, account, message);
    }

    public static void edited(int account, MessageObject message) {
        publishMessageEvent(MessageEvent.Type.EDITED, account, message);
    }

    public static void deleted(int account, long dialogId, List<Integer> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        MessagesController controller = MessagesController.getInstance(account);
        for (Integer messageId : messageIds) {
            if (messageId == null) {
                continue;
            }
            MessageObject message = controller.dialogMessagesByIds.get(messageId);
            if (message != null && message.messageOwner == null) {
                message = null;
            }
            long resolvedDialogId = resolveDialogId(dialogId, message);
            if (resolvedDialogId == 0 || DialogObject.isEncryptedDialog(resolvedDialogId)) {
                continue;
            }
            if (message != null && !PluginMessageSnapshots.readable(message)) {
                continue;
            }
            if (!gate.allowDeleted(account, resolvedDialogId, messageId)) {
                continue;
            }
            if (message != null) {
                GhostRuntime.capture(account, resolvedDialogId,
                        java.util.Collections.singletonList(messageId));
            }
            MessageSnapshot snapshot = message != null
                    ? PluginMessageSnapshots.snapshot(account, message)
                    : PluginMessageSnapshots.minimal(account, resolvedDialogId, messageId);
            runtime.publish(new MessageEvent(MessageEvent.Type.DELETED, snapshot, System.currentTimeMillis()));
        }
    }

    public static void sendFailed(int account, MessageObject message, int errorCode) {
        if (!PluginMessageSnapshots.readable(message)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        runtime.publish(new MessageSendFailedEvent(
                account, message.getDialogId(), errorCode, System.currentTimeMillis()));
    }

    private static void publishMessageEvent(MessageEvent.Type type, int account, MessageObject message) {
        if (!PluginMessageSnapshots.readable(message)) {
            return;
        }
        if (type == MessageEvent.Type.RECEIVED && message.isOut()) {
            return;
        }
        long dialogId = message.getDialogId();
        int messageId = message.getId();
        if (type == MessageEvent.Type.RECEIVED && !gate.allowReceived(account, dialogId, messageId)) {
            return;
        }
        if (type == MessageEvent.Type.EDITED && !gate.allowEdited(account, dialogId, messageId, editDate(message))) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        runtime.publish(new MessageEvent(type, PluginMessageSnapshots.snapshot(account, message), System.currentTimeMillis()));
    }

    private static long editDate(MessageObject message) {
        if (message.messageOwner == null) {
            return 0;
        }
        return message.messageOwner.edit_date != 0 ? message.messageOwner.edit_date : message.messageOwner.date;
    }

    private static long resolveDialogId(long dialogId, MessageObject message) {
        if (message == null || message.messageOwner == null) {
            return dialogId;
        }
        long messageDialogId = message.getDialogId();
        if (dialogId == 0 || messageDialogId == dialogId) {
            return messageDialogId;
        }
        return 0;
    }

}
