package dev.nextgram.plugin.host;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

final class PluginChatsImpl implements Chats {

    private final PluginPermissions permissions;

    PluginChatsImpl(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public DialogSnapshot getDialog(int account, long dialogId) {
        permissions.require(Permissions.CHATS_READ);
        if (!available(account, dialogId)) {
            return null;
        }
        return MainThreadReads.read(() -> dialog(account, dialogId));
    }

    @Override
    public List<DialogSnapshot> getDialogs(int account, int limit) {
        permissions.require(Permissions.CHATS_READ);
        int safeLimit = ReadLimits.dialogs(limit);
        if (!UserConfig.isValidAccount(account) || safeLimit == 0) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> dialogs(account, safeLimit));
    }

    private static boolean available(int account, long dialogId) {
        return UserConfig.isValidAccount(account)
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    private static List<DialogSnapshot> dialogs(int account, int limit) {
        MessagesController controller = MessagesController.getInstance(account);
        List<DialogSnapshot> result = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (TLRPC.Dialog dialog : controller.getAllDialogs()) {
            if (dialog == null) {
                continue;
            }
            long dialogId = dialog.id;
            if (!available(account, dialogId) || !seen.add(dialogId)) {
                continue;
            }
            DialogSnapshot snapshot = dialog(account, dialogId);
            if (snapshot != null) {
                result.add(snapshot);
            }
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private static DialogSnapshot dialog(int account, long dialogId) {
        MessagesController controller = MessagesController.getInstance(account);
        TLRPC.Dialog dialog = controller.getDialog(dialogId);
        if (dialog instanceof TLRPC.TL_dialogFolder) {
            return null;
        }
        if (dialogId > 0) {
            TLRPC.User user = controller.getUser(dialogId);
            if (dialog == null && user == null) {
                return null;
            }
            String title = user != null ? UserObject.getUserName(user) : "";
            return new DialogSnapshot(account, dialogId, title, false, false, false);
        }
        TLRPC.Chat chat = controller.getChat(-dialogId);
        if (dialog == null && chat == null) {
            return null;
        }
        boolean channel = chat != null && ChatObject.isChannelAndNotMegaGroup(chat);
        boolean group = chat != null && !channel;
        String title = chat != null && chat.title != null ? chat.title : "";
        return new DialogSnapshot(account, dialogId, title, group, channel, false);
    }
}
