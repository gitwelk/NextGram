package dev.nextgram.plugin.host;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import dev.nextgram.plugin.v1.ChatAdmin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.capabilities.ChatBannedRights;
import dev.nextgram.plugin.v1.capabilities.InviteLink;
import dev.nextgram.plugin.v1.capabilities.InviteLinkRequest;
import dev.nextgram.plugin.v1.capabilities.MediaSource;

public final class PluginChatAdminImpl implements ChatAdmin {

    private static final int SLOW_MODE_MAX = 86_400;

    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final String pluginId;
    private final DestructiveConfirmation confirmation = new DestructiveConfirmation();
    private volatile boolean automationOrigin;

    public PluginChatAdminImpl(PluginPermissions permissions, PluginAuditLog audit, String pluginId) {
        this.permissions = permissions;
        this.audit = audit;
        this.pluginId = pluginId != null ? pluginId : "";
    }

    public DestructiveConfirmation confirmation() {
        return confirmation;
    }

    public void setAutomationOrigin(boolean automated) {
        this.automationOrigin = automated;
    }

    @Override
    public CompletableFuture<Void> deleteMessagesForAll(int account, long dialogId, int... messageIds) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("delete_for_all", account, dialogId);
        if (error == null) {
            error = CapabilityValidation.messageIdsError(messageIds);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, canDelete(chat), "delete messages");
                ArrayList<Integer> ids = new ArrayList<>(messageIds.length);
                for (int messageId : messageIds) {
                    ids.add(messageId);
                }
                MessagesController.getInstance(account).deleteMessages(
                        ids, null, null, dialogId, 0, true, 0);
                result.complete(null);
                return null;
            });
            record("delete_for_all", account, dialogId, 0, messageIds, "ok");
        } catch (RuntimeException failure) {
            record("delete_for_all", account, dialogId, 0, messageIds, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> banMember(int account, long dialogId, long userId, long untilDate) {
        return setBannedRights("ban_member", account, dialogId, userId, memberBanned(untilDate, true), untilDate);
    }

    @Override
    public CompletableFuture<Void> unbanMember(int account, long dialogId, long userId) {
        return setBannedRights("unban_member", account, dialogId, userId, emptyBannedRights(), 0);
    }

    @Override
    public CompletableFuture<Void> kickMember(int account, long dialogId, long userId) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("kick_member", account, dialogId);
        if (error == null) {
            error = userIdError(userId);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canBlockUsers(chat) || chat.creator, "remove members");
                TLRPC.User user = requireUser(account, userId);
                TLRPC.InputPeer peer = MessagesController.getInputPeer(user);
                if (peer == null) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_TELEGRAM, "member input peer is unavailable");
                }
                MessagesController.getInstance(account).deleteParticipantFromChat(
                        chat.id, peer, false, true, () -> result.complete(null),
                        rpcError -> result.completeExceptionally(telegramError(rpcError)));
                return null;
            });
            record("kick_member", account, dialogId, userId, null, "ok");
        } catch (RuntimeException failure) {
            record("kick_member", account, dialogId, userId, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> muteMember(int account, long dialogId, long userId, long untilDate) {
        return setBannedRights("mute_member", account, dialogId, userId, memberBanned(untilDate, false), untilDate);
    }

    @Override
    public CompletableFuture<Void> unmuteMember(int account, long dialogId, long userId) {
        return setBannedRights("unmute_member", account, dialogId, userId, emptyBannedRights(), 0);
    }

    @Override
    public CompletableFuture<Void> promoteMember(
            int account, long dialogId, long userId, ChatAdminRights rights) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("promote_member", account, dialogId);
        if (error == null) {
            error = userIdError(userId);
        }
        if (error == null && rights == null) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": admin rights are required";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canAddAdmins(chat), "promote members");
                TLRPC.User user = requireUser(account, userId);
                BaseFragment fragment = requireFragment();
                MessagesController.getInstance(account).setUserAdminRole(
                        chat.id,
                        user,
                        adminRights(rights),
                        "",
                        ChatObject.isChannelAndNotMegaGroup(chat),
                        fragment,
                        true,
                        true,
                        null,
                        () -> result.complete(null),
                        failureError -> {
                            result.completeExceptionally(CapabilityValidation.error(
                                    CapabilityValidation.E_TELEGRAM,
                                    failureError != null ? failureError.text : "promotion failed"));
                            return false;
                        });
                return null;
            });
            record("promote_member", account, dialogId, userId, null, "ok");
        } catch (RuntimeException failure) {
            record("promote_member", account, dialogId, userId, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> demoteMember(int account, long dialogId, long userId) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("demote_member", account, dialogId);
        if (error == null) {
            error = userIdError(userId);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canAddAdmins(chat), "demote members");
                TLRPC.User user = requireUser(account, userId);
                BaseFragment fragment = requireFragment();
                MessagesController.getInstance(account).setUserAdminRole(
                        chat.id,
                        user,
                        new TLRPC.TL_chatAdminRights(),
                        "",
                        ChatObject.isChannelAndNotMegaGroup(chat),
                        fragment,
                        false,
                        false,
                        null,
                        () -> result.complete(null),
                        failureError -> {
                            result.completeExceptionally(CapabilityValidation.error(
                                    CapabilityValidation.E_TELEGRAM,
                                    failureError != null ? failureError.text : "demotion failed"));
                            return false;
                        });
                return null;
            });
            record("demote_member", account, dialogId, userId, null, "ok");
        } catch (RuntimeException failure) {
            record("demote_member", account, dialogId, userId, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> restrictMember(
            int account, long dialogId, long userId, ChatBannedRights rights) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("restrict_member", account, dialogId);
        if (error == null) {
            error = userIdError(userId);
        }
        if (error == null && rights == null) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": banned rights are required";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        return setBannedRights(
                "restrict_member", account, dialogId, userId, banned(rights), rights.untilDate());
    }

    @Override
    public CompletableFuture<Void> pinMessage(int account, long dialogId, int messageId, boolean pin) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("pin_message", account, dialogId);
        if (error == null && messageId <= 0) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": message id must be positive";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canPinMessages(chat), "pin messages");
                MessagesController.getInstance(account).pinMessage(chat, null, messageId, !pin, false, true);
                result.complete(null);
                return null;
            });
            record("pin_message", account, dialogId, 0, new int[]{messageId}, "ok");
        } catch (RuntimeException failure) {
            record("pin_message", account, dialogId, 0, new int[]{messageId}, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> setTitle(int account, long dialogId, String title) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("set_title", account, dialogId);
        if (error == null) {
            error = CapabilityValidation.titleError(title);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canChangeChatInfo(chat), "change chat info");
                MessagesController.getInstance(account).changeChatTitle(
                        chat.id, title, () -> result.complete(null));
                return null;
            });
            record("set_title", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("set_title", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> setDescription(int account, long dialogId, String description) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("set_description", account, dialogId);
        if (error == null) {
            error = CapabilityValidation.aboutError(description);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canChangeChatInfo(chat), "change chat info");
                MessagesController controller = MessagesController.getInstance(account);
                controller.updateChatAbout(
                        chat.id, description != null ? description : "", controller.getChatFull(chat.id));
                result.complete(null);
                return null;
            });
            record("set_description", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("set_description", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> setPhoto(int account, long dialogId, MediaSource photo) {
        permissions.require(Permissions.CHATS_ADMIN);
        permissions.require(Permissions.MEDIA_WRITE);
        String error = guard("set_photo", account, dialogId);
        if (error == null) {
            error = CapabilityValidation.mediaSourceError(photo);
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        String path = localMediaPath(photo);
        if (path == null) {
            return CapabilityValidation.failed(
                    CapabilityValidation.E_INVALID_ARGUMENT, "Unsupported media source");
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canChangeChatInfo(chat), "change chat info");
                FileLoader.getInstance(account).uploadFile(path, inputFile -> {
                    if (inputFile == null) {
                        result.completeExceptionally(CapabilityValidation.error(
                                CapabilityValidation.E_TELEGRAM, "chat photo upload failed"));
                        return;
                    }
                    AndroidUtilities.runOnUIThread(() -> {
                        try {
                            MessagesController.getInstance(account).changeChatAvatar(
                                    chat.id,
                                    null,
                                    inputFile,
                                    null,
                                    null,
                                    0,
                                    path,
                                    null,
                                    null,
                                    () -> result.complete(null));
                        } catch (RuntimeException failure) {
                            result.completeExceptionally(failure);
                        }
                    });
                });
                return null;
            });
            record("set_photo", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("set_photo", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> setSlowMode(int account, long dialogId, int seconds) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("set_slow_mode", account, dialogId);
        if (error == null && (seconds < 0 || seconds > SLOW_MODE_MAX)) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": slow mode must be 0.." + SLOW_MODE_MAX;
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                if (!ChatObject.isChannel(chat)) {
                    throw CapabilityValidation.error(
                            CapabilityValidation.E_INVALID_ARGUMENT,
                            "slow mode is only available in channels and supergroups");
                }
                requireRight(chat, ChatObject.canChangeChatInfo(chat), "change chat info");
                MessagesController.getInstance(account).setChannelSlowMode(chat.id, seconds);
                result.complete(null);
                return null;
            });
            record("set_slow_mode", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("set_slow_mode", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<InviteLink> createInviteLink(
            int account, long dialogId, InviteLinkRequest request) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("create_invite_link", account, dialogId);
        if (error == null && request == null) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": invite link request is required";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canAddUsers(chat), "manage invite links");
                return null;
            });
            record("create_invite_link", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return CapabilityValidation.failed(
                    CapabilityValidation.E_TELEGRAM,
                    "MessagesController.exportChatInvite is not available");
        } catch (RuntimeException failure) {
            record("create_invite_link", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return CompletableFuture.failedFuture(failure);
        }
    }

    @Override
    public CompletableFuture<Void> revokeInviteLink(int account, long dialogId, String link) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("revoke_invite_link", account, dialogId);
        if (error == null && (link == null || link.isEmpty())) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": invite link is required";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canAddUsers(chat), "manage invite links");
                return null;
            });
            record("revoke_invite_link", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return CapabilityValidation.failed(
                    CapabilityValidation.E_TELEGRAM,
                    "MessagesController.editExportedChatInvite is not available");
        } catch (RuntimeException failure) {
            record("revoke_invite_link", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return CompletableFuture.failedFuture(failure);
        }
    }

    @Override
    public CompletableFuture<List<InviteLink>> getInviteLinks(int account, long dialogId) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("get_invite_links", account, dialogId);
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        try {
            List<InviteLink> links = MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canAddUsers(chat), "manage invite links");
                TLRPC.TL_chatInviteExported exported =
                        MessagesController.getInstance(account).getExportedInvite(chat.id);
                if (exported == null) {
                    return Collections.emptyList();
                }
                List<InviteLink> result = new ArrayList<>(1);
                result.add(link(exported));
                return result;
            });
            record("get_invite_links", account, dialogId, 0, null, "ok");
            return CompletableFuture.completedFuture(links);
        } catch (RuntimeException failure) {
            record("get_invite_links", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            return CompletableFuture.failedFuture(failure);
        }
    }

    @Override
    public CompletableFuture<Void> clearHistory(int account, long dialogId) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("clear_history", account, dialogId);
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, canDelete(chat), "clear chat history");
                MessagesController.getInstance(account).deleteDialog(dialogId, 1);
                result.complete(null);
                return null;
            });
            record("clear_history", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("clear_history", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> deleteChat(int account, long dialogId) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard("delete_chat", account, dialogId);
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, chat.creator, "delete the chat");
                MessagesController.getInstance(account).deleteDialog(dialogId, 0);
                result.complete(null);
                return null;
            });
            record("delete_chat", account, dialogId, 0, null, "ok");
        } catch (RuntimeException failure) {
            record("delete_chat", account, dialogId, 0, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    private CompletableFuture<Void> setBannedRights(
            String action,
            int account,
            long dialogId,
            long userId,
            TLRPC.TL_chatBannedRights rights,
            long untilDate) {
        permissions.require(Permissions.CHATS_ADMIN);
        String error = guard(action, account, dialogId);
        if (error == null) {
            error = userIdError(userId);
        }
        if (error == null && untilDate < 0) {
            error = CapabilityValidation.E_INVALID_ARGUMENT + ": until date must not be negative";
        }
        if (error != null) {
            return CapabilityValidation.rejected(error);
        }
        CompletableFuture<Void> result = new CompletableFuture<>();
        try {
            MainThreadReads.read(() -> {
                TLRPC.Chat chat = requireChat(account, dialogId);
                requireRight(chat, ChatObject.canBlockUsers(chat) || chat.creator, "restrict members");
                TLRPC.User user = requireUser(account, userId);
                if (ChatObject.isChannel(chat)) {
                    applyBannedRights(account, chat, user, rights, result);
                } else {
                    upgradeAndApplyBannedRights(account, chat, user, rights, result);
                }
                return null;
            });
            record(action, account, dialogId, userId, null, "ok");
        } catch (RuntimeException failure) {
            record(action, account, dialogId, userId, null, CapabilityValidation.E_TELEGRAM);
            result.completeExceptionally(failure);
        }
        return result;
    }

    private static void upgradeAndApplyBannedRights(
            int account,
            TLRPC.Chat chat,
            TLRPC.User user,
            TLRPC.TL_chatBannedRights rights,
            CompletableFuture<Void> result) {
        MessagesController controller = MessagesController.getInstance(account);
        if (chat.migrated_to != null) {
            TLRPC.Chat migrated = controller.getChat(chat.migrated_to.channel_id);
            if (migrated == null) {
                result.completeExceptionally(CapabilityValidation.error(
                        CapabilityValidation.E_TELEGRAM,
                        "the supergroup of this chat is not loaded"));
            } else {
                applyBannedRights(account, migrated, user, rights, result);
            }
            return;
        }
        controller.convertToMegaGroup(null, chat.id, null, migratedChatId -> {
            TLRPC.Chat migrated = migratedChatId != 0 ? controller.getChat(migratedChatId) : null;
            if (migrated == null) {
                result.completeExceptionally(CapabilityValidation.error(
                        CapabilityValidation.E_TELEGRAM,
                        "the chat could not be converted to a supergroup"));
                return;
            }
            applyBannedRights(account, migrated, user, rights, result);
        });
    }

    private static void applyBannedRights(
            int account,
            TLRPC.Chat chat,
            TLRPC.User user,
            TLRPC.TL_chatBannedRights rights,
            CompletableFuture<Void> result) {
        MessagesController.getInstance(account).setParticipantBannedRole(
                chat.id,
                user,
                chat,
                rights,
                true,
                null,
                () -> result.complete(null),
                rpcError -> result.completeExceptionally(telegramError(rpcError)));
    }

    private String guard(String action, int account, long dialogId) {
        String error = CapabilityValidation.accountError(account);
        if (error == null) {
            error = CapabilityValidation.chatDialogIdError(dialogId);
        }
        if (error == null && automationOrigin
                && CapabilityValidation.isDestructiveAdmin(action)
                && !confirmation.isConfirmed(action, dialogId)) {
            error = CapabilityValidation.E_CONFIRMATION_REQUIRED
                    + ": destructive action requires explicit confirmation: " + action;
        }
        if (error != null) {
            record(action, account, dialogId, 0, null, CapabilityValidation.resultCode(error));
        }
        return error;
    }

    private static TLRPC.Chat requireChat(int account, long dialogId) {
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
        if (chat == null) {
            throw CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, "chat is not loaded");
        }
        return chat;
    }

    private static TLRPC.User requireUser(int account, long userId) {
        TLRPC.User user = MessagesController.getInstance(account).getUser(userId);
        if (user == null) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_INVALID_ARGUMENT, "member is not available");
        }
        return user;
    }

    private static void requireRight(TLRPC.Chat chat, boolean granted, String right) {
        if (!granted) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_PERMISSION, "current account cannot " + right);
        }
    }

    private static RuntimeException telegramError(TLRPC.TL_error error) {
        String detail = error != null && error.text != null && !error.text.isEmpty()
                ? error.text
                : "request failed";
        return CapabilityValidation.error(CapabilityValidation.E_TELEGRAM, detail);
    }

    private static BaseFragment requireFragment() {
        BaseFragment fragment;
        try {
            fragment = LaunchActivity.getLastFragment();
        } catch (RuntimeException error) {
            fragment = null;
        }
        if (fragment == null) {
            throw CapabilityValidation.error(
                    CapabilityValidation.E_TELEGRAM, "active chat fragment is unavailable");
        }
        return fragment;
    }

    private static boolean canDelete(TLRPC.Chat chat) {
        return chat.creator
                || ChatObject.canBlockUsers(chat)
                || chat.admin_rights != null && chat.admin_rights.delete_messages;
    }

    private static String userIdError(long userId) {
        return userId > 0 ? null : CapabilityValidation.E_INVALID_ARGUMENT + ": user id must be positive";
    }

    private static TLRPC.TL_chatBannedRights emptyBannedRights() {
        return new TLRPC.TL_chatBannedRights();
    }

    private static TLRPC.TL_chatBannedRights memberBanned(long untilDate, boolean ban) {
        TLRPC.TL_chatBannedRights rights = new TLRPC.TL_chatBannedRights();
        rights.view_messages = ban;
        rights.send_media = true;
        rights.send_stickers = true;
        rights.send_gifs = true;
        rights.send_games = true;
        rights.send_inline = true;
        rights.embed_links = true;
        rights.send_polls = true;
        rights.change_info = true;
        rights.invite_users = true;
        rights.pin_messages = true;
        rights.manage_topics = true;
        rights.send_photos = true;
        rights.send_videos = true;
        rights.send_roundvideos = true;
        rights.send_audios = true;
        rights.send_voices = true;
        rights.send_docs = true;
        rights.send_plain = true;
        rights.send_reactions = true;
        rights.until_date = untilDate(untilDate);
        return rights;
    }

    private static TLRPC.TL_chatBannedRights banned(ChatBannedRights rights) {
        TLRPC.TL_chatBannedRights result = new TLRPC.TL_chatBannedRights();
        result.view_messages = rights.viewMessages();
        result.send_media = rights.sendMedia();
        result.send_stickers = rights.sendStickers();
        result.send_gifs = rights.sendGifs();
        result.send_games = rights.sendGames();
        result.send_inline = rights.sendInline();
        result.embed_links = rights.embedLinks();
        result.send_polls = rights.sendPolls();
        result.change_info = rights.changeInfo();
        result.invite_users = rights.inviteUsers();
        result.pin_messages = rights.pinMessages();
        result.manage_topics = rights.manageTopics();
        result.send_plain = rights.sendMessages();
        result.send_photos = rights.sendMedia();
        result.send_videos = rights.sendMedia();
        result.send_roundvideos = rights.sendMedia();
        result.send_audios = rights.sendMedia();
        result.send_voices = rights.sendMedia();
        result.send_docs = rights.sendMedia();
        result.until_date = untilDate(rights.untilDate());
        return result;
    }

    private static TLRPC.TL_chatAdminRights adminRights(ChatAdminRights rights) {
        TLRPC.TL_chatAdminRights result = new TLRPC.TL_chatAdminRights();
        result.change_info = rights.changeInfo();
        result.post_messages = rights.postMessages();
        result.edit_messages = rights.editMessages();
        result.delete_messages = rights.deleteMessages();
        result.ban_users = rights.banUsers();
        result.invite_users = rights.inviteUsers();
        result.pin_messages = rights.pinMessages();
        result.add_admins = rights.addAdmins();
        result.anonymous = rights.anonymous();
        result.manage_call = rights.manageCall();
        result.manage_topics = rights.manageTopics();
        return result;
    }

    private static int untilDate(long untilDate) {
        if (untilDate <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, untilDate);
    }

    private static InviteLink link(TLRPC.TL_chatInviteExported exported) {
        return new InviteLink(
                exported.link,
                exported.title,
                exported.admin_id,
                exported.date,
                exported.expire_date,
                exported.usage_limit,
                exported.usage,
                exported.request_needed,
                exported.revoked);
    }

    private String localMediaPath(MediaSource source) {
        String path = PluginMessagesImpl.resolveLocalPath(source, pluginId);
        if (path != null) {
            return path;
        }
        if (source.kind() == MediaSource.Kind.FILE) {
            return PluginMessagesImpl.copyContentUriToCache(source.contentUri(), pluginId);
        }
        return null;
    }

    private void record(
            String action, int account, long dialogId, long targetId, int[] messageIds, String result) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId, action, account, dialogId, targetId, messageIds, result, System.currentTimeMillis());
    }

    public static final class DestructiveConfirmation {

        private final Set<String> confirmed = ConcurrentHashMap.newKeySet();

        public boolean isConfirmed(String action, long dialogId) {
            return action != null && confirmed.contains(key(action, dialogId));
        }

        public boolean isConfirmed(String action, String key) {
            return action != null && key != null && confirmed.contains(key(action, key));
        }

        public void confirm(String action, long dialogId) {
            if (action != null) {
                confirmed.add(key(action, dialogId));
            }
        }

        public void confirm(String action, String key) {
            if (action != null && key != null) {
                confirmed.add(key(action, key));
            }
        }

        public void revoke(String action, long dialogId) {
            if (action != null) {
                confirmed.remove(key(action, dialogId));
            }
        }

        public void revoke(String action, String key) {
            if (action != null && key != null) {
                confirmed.remove(key(action, key));
            }
        }

        public void clear() {
            confirmed.clear();
        }

        private static String key(String action, long dialogId) {
            return action + ":" + dialogId;
        }

        private static String key(String action, String key) {
            return action + ":" + key;
        }
    }
}
