package dev.nextgram.plugin.host;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

final class PluginMessagesImpl implements Messages {

    private final PluginPermissions permissions;

    PluginMessagesImpl(PluginPermissions permissions) {
        this.permissions = permissions;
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

    private static boolean available(int account, long dialogId) {
        return UserConfig.isValidAccount(account)
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    private static MessageSnapshot find(int account, long dialogId, int messageId) {
        List<MessageObject> source = messages(account, dialogId);
        if (source == null) {
            return null;
        }
        for (MessageObject message : source) {
            if (PluginMessageSnapshots.readable(message) && message.getId() == messageId) {
                return PluginMessageSnapshots.snapshot(account, message);
            }
        }
        return null;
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

    private static List<MessageObject> messages(int account, long dialogId) {
        return MessagesController.getInstance(account).dialogMessage.get(dialogId);
    }
}
