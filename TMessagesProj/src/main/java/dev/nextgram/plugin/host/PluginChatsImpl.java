package dev.nextgram.plugin.host;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.capabilities.ChatMemberSnapshot;
import dev.nextgram.plugin.v1.capabilities.ChatPermissionsSnapshot;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

final class PluginChatsImpl implements Chats {

    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final String pluginId;

    PluginChatsImpl(PluginPermissions permissions) {
        this(permissions, null, "");
    }

    PluginChatsImpl(PluginPermissions permissions, PluginAuditLog audit, String pluginId) {
        this.permissions = permissions;
        this.audit = audit;
        this.pluginId = pluginId != null ? pluginId : "";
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

    @Override
    public List<DialogSnapshot> searchDialogs(int account, String query, int limit) {
        permissions.require(Permissions.CHATS_READ);
        int safeLimit = ReadLimits.search(limit);
        if (!UserConfig.isValidAccount(account) || query == null || safeLimit == 0) {
            return Collections.emptyList();
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> search(account, needle, safeLimit));
    }

    @Override
    public DialogSnapshot getDialogByUsername(int account, String username) {
        permissions.require(Permissions.CHATS_READ);
        if (!UserConfig.isValidAccount(account) || username == null) {
            return null;
        }
        String normalized = username.trim();
        if (normalized.startsWith("@")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isEmpty()) {
            return null;
        }
        String needle = normalized.toLowerCase(Locale.ROOT);
        return MainThreadReads.read(() -> findByUsername(account, needle));
    }

    @Override
    public CompletableFuture<Void> pinDialog(int account, long dialogId, boolean pinned) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        if (!available(account, dialogId)) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, "invalid dialog");
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                boolean ok = MessagesController.getInstance(account).pinDialog(dialogId, pinned, null, 0);
                if (!ok) {
                    throw CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, "dialog is not available");
                }
                return null;
            });
            record("pin_dialog", account, dialogId, 0, "ok");
            result.complete(null);
        } catch (RuntimeException error) {
            record("pin_dialog", account, dialogId, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> muteDialog(int account, long dialogId, int muteUntil) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        if (!available(account, dialogId)) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, "invalid dialog");
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                NotificationsController notifications = NotificationsController.getInstance(account);
                if (muteUntil <= 0) {
                    notifications.muteDialog(dialogId, 0, false);
                } else if (muteUntil == Integer.MAX_VALUE) {
                    notifications.muteDialog(dialogId, 0, true);
                } else {
                    notifications.muteUntil(dialogId, 0, muteUntil);
                }
                return null;
            });
            record("mute_dialog", account, dialogId, 0, "ok");
            result.complete(null);
        } catch (RuntimeException error) {
            record("mute_dialog", account, dialogId, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> archiveDialog(int account, long dialogId, boolean archived) {
        permissions.require(Permissions.TELEGRAM_ACTIONS);
        if (!available(account, dialogId) || dialogId == clientUserId(account) || dialogId == 777000L) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, "invalid dialog");
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                MessagesController.getInstance(account).addDialogToFolder(dialogId, archived ? 1 : 0, -1, 0);
                return null;
            });
            record("archive_dialog", account, dialogId, 0, "ok");
            result.complete(null);
        } catch (RuntimeException error) {
            record("archive_dialog", account, dialogId, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public List<ChatMemberSnapshot> getMembers(int account, long dialogId, int limit, int offset) {
        permissions.require(Permissions.CHATS_MEMBERS_READ);
        int safeLimit = CapabilityValidation.memberLimit(limit);
        int safeOffset = ReadLimits.offset(offset);
        if (!available(account, dialogId) || dialogId > 0 || safeLimit == 0) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> members(account, dialogId, safeLimit, safeOffset));
    }

    @Override
    public ChatPermissionsSnapshot permissions(int account, long dialogId) {
        permissions.require(Permissions.CHATS_READ);
        if (!available(account, dialogId)) {
            return null;
        }
        return MainThreadReads.read(() -> chatPermissions(account, dialogId));
    }

    @Override
    public CompletableFuture<Void> join(int account, long dialogId) {
        permissions.require(Permissions.CHATS_JOIN);
        String argumentError = chatDialogError(account, dialogId);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                MessagesController controller = MessagesController.getInstance(account);
                TLRPC.Chat chat = controller.getChat(-dialogId);
                if (chat == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "chat is not loaded");
                }
                if (ChatObject.isInChat(chat)) {
                    result.complete(null);
                    return null;
                }
                TLRPC.User self = controller.getUser(clientUserId(account));
                if (self == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "current user is not available");
                }
                controller.addUserToChat(
                        chat.id,
                        self,
                        0,
                        null,
                        null,
                        false,
                        () -> result.complete(null),
                        error -> result.completeExceptionally(CapabilityValidation.error(
                                CapabilityValidation.E_TELEGRAM,
                                error != null ? error.text : "join failed")));
                return null;
            });
            record("join", account, dialogId, 0, "ok");
        } catch (RuntimeException error) {
            record("join", account, dialogId, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> leave(int account, long dialogId) {
        permissions.require(Permissions.CHATS_JOIN);
        String argumentError = chatDialogError(account, dialogId);
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                MessagesController controller = MessagesController.getInstance(account);
                TLRPC.Chat chat = controller.getChat(-dialogId);
                if (chat == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "chat is not loaded");
                }
                if (!ChatObject.isInChat(chat)) {
                    result.complete(null);
                    return null;
                }
                TLRPC.User self = controller.getUser(clientUserId(account));
                TLRPC.InputPeer peer = MessagesController.getInputPeer(self);
                if (peer == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "current user is not available");
                }
                controller.deleteParticipantFromChat(
                        chat.id, peer, false, false, () -> result.complete(null));
                return null;
            });
            record("leave", account, dialogId, 0, "ok");
        } catch (RuntimeException error) {
            record("leave", account, dialogId, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    @Override
    public CompletableFuture<DialogSnapshot> createGroup(CreateGroupRequest request) {
        permissions.require(Permissions.CHATS_CREATE);
        int account = UserConfig.selectedAccount;
        String argumentError = request == null
                ? "request is required"
                : firstError(
                        CapabilityValidation.accountError(account),
                        CapabilityValidation.titleError(request.title()),
                        CapabilityValidation.userIdsError(request.userIds()));
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        return createChat(
                account,
                request.title(),
                null,
                request.userIds(),
                ChatObject.CHAT_TYPE_CHAT,
                "create_group");
    }

    @Override
    public CompletableFuture<DialogSnapshot> createChannel(CreateChannelRequest request) {
        permissions.require(Permissions.CHATS_CREATE);
        int account = UserConfig.selectedAccount;
        String argumentError = request == null
                ? "request is required"
                : firstError(
                        CapabilityValidation.accountError(account),
                        CapabilityValidation.titleError(request.title()),
                        CapabilityValidation.aboutError(request.about()));
        if (argumentError != null) {
            return CapabilityValidation.failed(CapabilityValidation.E_INVALID_ARGUMENT, argumentError);
        }
        return createChat(
                account,
                request.title(),
                request.about(),
                new long[0],
                request.megagroup() ? ChatObject.CHAT_TYPE_MEGAGROUP : ChatObject.CHAT_TYPE_CHANNEL,
                "create_channel");
    }

    private CompletableFuture<DialogSnapshot> createChat(
            int account, String title, String about, long[] userIds, int type, String action) {
        CompletableFuture<DialogSnapshot> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                ArrayList<Long> members = new ArrayList<>(userIds.length);
                for (long userId : userIds) {
                    members.add(userId);
                }
                NotificationCenter center = NotificationCenter.getInstance(account);
                NotificationCenter.NotificationCenterDelegate[] delegate =
                        new NotificationCenter.NotificationCenterDelegate[1];
                delegate[0] = (id, eventAccount, args) -> {
                    center.removeObserver(delegate[0], NotificationCenter.chatDidCreated);
                    center.removeObserver(delegate[0], NotificationCenter.chatDidFailCreate);
                    if (id == NotificationCenter.chatDidCreated && args.length > 0 && args[0] instanceof Long) {
                        long chatId = (Long) args[0];
                        DialogSnapshot snapshot = dialog(eventAccount, -chatId);
                        if (snapshot != null) {
                            record(action, eventAccount, -chatId, 0, "ok");
                            result.complete(snapshot);
                            return;
                        }
                    }
                    record(action, eventAccount, 0, 0, CapabilityValidation.E_TELEGRAM);
                    result.completeExceptionally(CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "chat creation failed"));
                };
                center.addObserver(delegate[0], NotificationCenter.chatDidCreated);
                center.addObserver(delegate[0], NotificationCenter.chatDidFailCreate);
                MessagesController.getInstance(account).createChat(
                        title, members, about, type, false, null, null, 0, null);
                return null;
            });
        } catch (RuntimeException error) {
            record(action, account, 0, 0, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(
                    CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, messageOf(error)));
        }
        return result;
    }

    private static List<ChatMemberSnapshot> members(int account, long dialogId, int limit, int offset) {
        MessagesController controller = MessagesController.getInstance(account);
        TLRPC.ChatFull full = controller.getChatFull(-dialogId);
        if (full == null || full.participants == null || full.participants.participants == null) {
            return Collections.emptyList();
        }
        List<ChatMemberSnapshot> result = new ArrayList<>(Math.min(limit, full.participants.participants.size()));
        int skipped = 0;
        for (TLRPC.ChatParticipant participant : full.participants.participants) {
            if (participant == null) {
                continue;
            }
            if (skipped < offset) {
                skipped++;
                continue;
            }
            result.add(member(controller, participant));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private static ChatMemberSnapshot member(
            MessagesController controller, TLRPC.ChatParticipant participant) {
        TLRPC.User user = controller.getUser(participant.user_id);
        boolean creator = participant instanceof TLRPC.TL_chatParticipantCreator;
        boolean admin = creator || participant instanceof TLRPC.TL_chatParticipantAdmin;
        ChatAdminRights rights = admin
                ? ChatAdminRights.builder()
                        .changeInfo(true)
                        .postMessages(true)
                        .editMessages(true)
                        .deleteMessages(true)
                        .banUsers(true)
                        .inviteUsers(true)
                        .pinMessages(true)
                        .addAdmins(creator)
                        .manageTopics(true)
                        .build()
                : ChatAdminRights.none();
        return new ChatMemberSnapshot(
                participant.user_id,
                user != null ? UserObject.getUserName(user) : "",
                user != null && user.username != null ? user.username : "",
                user != null && user.bot,
                admin,
                creator,
                participant.date,
                rights);
    }

    private static ChatPermissionsSnapshot chatPermissions(int account, long dialogId) {
        if (dialogId > 0) {
            return new ChatPermissionsSnapshot(
                    true, false, false, true, false, false, false, false, false, false, false);
        }
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
        if (chat == null) {
            return null;
        }
        boolean admin = chat.creator || chat.admin_rights != null && chat.admin_rights.flags != 0;
        return new ChatPermissionsSnapshot(
                ChatObject.canSendMessages(chat),
                ChatObject.canPost(chat),
                ChatObject.canChangeChatInfo(chat),
                ChatObject.canBlockUsers(chat),
                ChatObject.canBlockUsers(chat),
                ChatObject.canPinMessages(chat),
                ChatObject.canAddUsers(chat),
                ChatObject.canAddAdmins(chat),
                ChatObject.canManageTopics(chat),
                admin,
                chat.creator);
    }

    private static boolean available(int account, long dialogId) {
        return UserConfig.isValidAccount(account)
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    private static String chatDialogError(int account, long dialogId) {
        String error = CapabilityValidation.accountError(account);
        if (error == null) {
            error = CapabilityValidation.chatDialogIdError(dialogId);
        }
        return error;
    }

    private static String firstError(String... errors) {
        for (String error : errors) {
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    private static long clientUserId(int account) {
        return UserConfig.getInstance(account).getClientUserId();
    }

    private static String messageOf(Throwable error) {
        String message = error.getMessage();
        return message != null && !message.isEmpty() ? message : error.getClass().getSimpleName();
    }

    private void record(String action, int account, long dialogId, long targetId, String result) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId, action, account, dialogId, targetId, null, result, System.currentTimeMillis());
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

    private static List<DialogSnapshot> search(int account, String needle, int limit) {
        MessagesController controller = MessagesController.getInstance(account);
        List<DialogSnapshot> result = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (TLRPC.Dialog dialog : controller.getAllDialogs()) {
            if (dialog == null || !available(account, dialog.id) || !seen.add(dialog.id)) {
                continue;
            }
            DialogSnapshot snapshot = dialog(account, dialog.id);
            if (snapshot == null) {
                continue;
            }
            if (snapshot.title().toLowerCase(Locale.ROOT).contains(needle)
                    || snapshot.username().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(snapshot);
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result;
    }

    private static DialogSnapshot findByUsername(int account, String needle) {
        MessagesController controller = MessagesController.getInstance(account);
        for (TLRPC.Dialog dialog : controller.getAllDialogs()) {
            if (dialog == null || !available(account, dialog.id)) {
                continue;
            }
            DialogSnapshot snapshot = dialog(account, dialog.id);
            if (snapshot != null && snapshot.username().equalsIgnoreCase(needle)) {
                return snapshot;
            }
        }
        return null;
    }

    private static DialogSnapshot dialog(int account, long dialogId) {
        MessagesController controller = MessagesController.getInstance(account);
        TLRPC.Dialog dialog = controller.getDialog(dialogId);
        if (dialog instanceof TLRPC.TL_dialogFolder) {
            return null;
        }
        int unreadCount = dialog != null ? dialog.unread_count : 0;
        boolean pinned = dialog != null && dialog.pinned;
        int folderId = dialog != null ? dialog.folder_id : 0;
        boolean archived = folderId == 1;
        long lastMessageDate = dialog != null ? dialog.last_message_date : 0L;
        if (dialogId > 0) {
            TLRPC.User user = controller.getUser(dialogId);
            if (dialog == null && user == null) {
                return null;
            }
            String title = user != null ? UserObject.getUserName(user) : "";
            String username = user != null && user.username != null ? user.username : "";
            boolean muted = controller.isDialogMuted(dialogId, 0);
            return new DialogSnapshot(
                    account, dialogId, title, false, false, false,
                    unreadCount, pinned, muted, archived, username, lastMessageDate, 0, folderId);
        }
        TLRPC.Chat chat = controller.getChat(-dialogId);
        if (dialog == null && chat == null) {
            return null;
        }
        boolean channel = chat != null && ChatObject.isChannelAndNotMegaGroup(chat);
        boolean group = chat != null && !channel;
        String title = chat != null && chat.title != null ? chat.title : "";
        String username = chat != null && chat.username != null ? chat.username : "";
        int participantsCount = chat != null ? chat.participants_count : 0;
        boolean muted = controller.isDialogMuted(dialogId, 0, chat);
        return new DialogSnapshot(
                account, dialogId, title, group, channel, false,
                unreadCount, pinned, muted, archived, username, lastMessageDate, participantsCount, folderId);
    }
}
