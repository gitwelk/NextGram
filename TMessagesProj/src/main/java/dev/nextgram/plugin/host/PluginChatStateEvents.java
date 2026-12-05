package dev.nextgram.plugin.host;

import org.telegram.tgnet.TLRPC;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.events.ChatAdminChangedEvent;
import dev.nextgram.plugin.v1.events.ChatMemberEvent;
import dev.nextgram.plugin.v1.events.ChatTitleChangedEvent;

public final class PluginChatStateEvents {

    private static final PluginUpdateGate gate = new PluginUpdateGate();

    private PluginChatStateEvents() {
    }

    public static void title(int account, long dialogId, String previous, String updated) {
        if (previous == null || updated == null || previous.equals(updated)) {
            return;
        }
        if (updated.isEmpty() || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        runtime.publish(new ChatTitleChangedEvent(
                account, dialogId, updated, System.currentTimeMillis()));
    }

    public static void memberChanged(
            int account,
            long chatId,
            long userId,
            ChatMemberEvent.Change change,
            int version) {
        long dialogId = -chatId;
        if (userId == 0 || change == null || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !gate.allowMember(account, dialogId, userId, change.ordinal(), version)) {
            return;
        }
        runtime.publish(new ChatMemberEvent(
                account, dialogId, userId, change, System.currentTimeMillis()));
    }

    public static void adminChanged(
            int account,
            long chatId,
            long userId,
            ChatAdminRights rights,
            int version) {
        long dialogId = -chatId;
        if (userId == 0 || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        ChatAdminRights safeRights = rights != null ? rights : ChatAdminRights.none();
        if (runtime == null || !gate.allowAdmin(
                account, dialogId, userId, version, fingerprint(safeRights))) {
            return;
        }
        runtime.publish(new ChatAdminChangedEvent(
                account, dialogId, userId, safeRights, System.currentTimeMillis()));
    }

    public static void participants(
            int account,
            TLRPC.ChatParticipants previous,
            TLRPC.ChatParticipants updated,
            int version) {
        if (previous == null || updated == null
                || previous.participants == null || updated.participants == null) {
            return;
        }
        long dialogId = -updated.chat_id;
        if (!PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        Map<Long, TLRPC.ChatParticipant> before = index(previous);
        Map<Long, TLRPC.ChatParticipant> after = index(updated);
        long now = System.currentTimeMillis();
        for (Map.Entry<Long, TLRPC.ChatParticipant> entry : after.entrySet()) {
            long userId = entry.getKey();
            TLRPC.ChatParticipant oldParticipant = before.get(userId);
            if (oldParticipant == null) {
                if (gate.allowMember(account, dialogId, userId, ChatMemberEvent.Change.JOINED.ordinal(), version)) {
                    runtime.publish(new ChatMemberEvent(
                            account, dialogId, userId, ChatMemberEvent.Change.JOINED, now));
                }
                ChatAdminRights rights = basicRights(entry.getValue());
                if (hasRights(rights) && gate.allowAdmin(
                        account, dialogId, userId, version, fingerprint(rights))) {
                    runtime.publish(new ChatAdminChangedEvent(
                            account, dialogId, userId, rights, now));
                }
            } else {
                ChatAdminRights oldRights = basicRights(oldParticipant);
                ChatAdminRights newRights = basicRights(entry.getValue());
                if (!sameRights(oldRights, newRights) && gate.allowAdmin(
                        account, dialogId, userId, version, fingerprint(newRights))) {
                    runtime.publish(new ChatAdminChangedEvent(
                            account, dialogId, userId, newRights, now));
                }
            }
        }
        for (Long userId : before.keySet()) {
            if (!after.containsKey(userId) && gate.allowMember(
                    account, dialogId, userId, ChatMemberEvent.Change.LEFT.ordinal(), version)) {
                runtime.publish(new ChatMemberEvent(
                        account, dialogId, userId, ChatMemberEvent.Change.LEFT, now));
            }
        }
    }

    public static void channelParticipant(
            int account,
            long channelId,
            long userId,
            TLRPC.ChannelParticipant previous,
            TLRPC.ChannelParticipant updated,
            int version) {
        long dialogId = -channelId;
        if (userId == 0 || !PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean banned = updated instanceof TLRPC.TL_channelParticipantBanned;
        ChatMemberEvent.Change change = null;
        if (previous == null && updated != null) {
            change = banned ? ChatMemberEvent.Change.BANNED : ChatMemberEvent.Change.JOINED;
        } else if (previous != null && updated == null) {
            change = ChatMemberEvent.Change.LEFT;
        } else if (banned && !(previous instanceof TLRPC.TL_channelParticipantBanned)) {
            change = ChatMemberEvent.Change.BANNED;
        }
        if (change != null && gate.allowMember(
                account, dialogId, userId, change.ordinal(), version)) {
            runtime.publish(new ChatMemberEvent(account, dialogId, userId, change, now));
        }
        ChatAdminRights oldRights = channelRights(previous);
        ChatAdminRights newRights = channelRights(updated);
        if (!sameRights(oldRights, newRights) && gate.allowAdmin(
                account, dialogId, userId, version, fingerprint(newRights))) {
            runtime.publish(new ChatAdminChangedEvent(
                    account, dialogId, userId, newRights, now));
        }
    }

    private static Map<Long, TLRPC.ChatParticipant> index(TLRPC.ChatParticipants participants) {
        Map<Long, TLRPC.ChatParticipant> result = new LinkedHashMap<>();
        for (TLRPC.ChatParticipant participant : participants.participants) {
            if (participant != null) {
                result.put(participant.user_id, participant);
            }
        }
        return result;
    }

    public static ChatAdminRights basicAdminRights(boolean admin) {
        if (!admin) {
            return ChatAdminRights.none();
        }
        return ChatAdminRights.builder()
                .changeInfo(true)
                .postMessages(true)
                .editMessages(true)
                .deleteMessages(true)
                .banUsers(true)
                .inviteUsers(true)
                .pinMessages(true)
                .manageTopics(true)
                .build();
    }

    private static ChatAdminRights basicRights(TLRPC.ChatParticipant participant) {
        if (participant instanceof TLRPC.TL_chatParticipantCreator) {
            return ChatAdminRights.builder()
                    .changeInfo(true)
                    .postMessages(true)
                    .editMessages(true)
                    .deleteMessages(true)
                    .banUsers(true)
                    .inviteUsers(true)
                    .pinMessages(true)
                    .addAdmins(true)
                    .manageTopics(true)
                    .build();
        }
        if (participant instanceof TLRPC.TL_chatParticipantAdmin) {
            return basicAdminRights(true);
        }
        return ChatAdminRights.none();
    }

    private static ChatAdminRights channelRights(TLRPC.ChannelParticipant participant) {
        if (participant instanceof TLRPC.TL_channelParticipantCreator) {
            return copy(((TLRPC.TL_channelParticipantCreator) participant).admin_rights, true);
        }
        if (participant instanceof TLRPC.TL_channelParticipantAdmin) {
            return copy(((TLRPC.TL_channelParticipantAdmin) participant).admin_rights, false);
        }
        return ChatAdminRights.none();
    }

    private static ChatAdminRights copy(TLRPC.TL_chatAdminRights rights, boolean creator) {
        if (rights == null) {
            return ChatAdminRights.none();
        }
        return ChatAdminRights.builder()
                .changeInfo(rights.change_info)
                .postMessages(rights.post_messages)
                .editMessages(rights.edit_messages)
                .deleteMessages(rights.delete_messages)
                .banUsers(rights.ban_users)
                .inviteUsers(rights.invite_users)
                .pinMessages(rights.pin_messages)
                .addAdmins(creator || rights.add_admins)
                .anonymous(rights.anonymous)
                .manageCall(rights.manage_call)
                .manageTopics(rights.manage_topics)
                .build();
    }

    private static boolean hasRights(ChatAdminRights rights) {
        return rights.changeInfo()
                || rights.postMessages()
                || rights.editMessages()
                || rights.deleteMessages()
                || rights.banUsers()
                || rights.inviteUsers()
                || rights.pinMessages()
                || rights.addAdmins()
                || rights.anonymous()
                || rights.manageCall()
                || rights.manageTopics();
    }

    static boolean sameRights(ChatAdminRights first, ChatAdminRights second) {
        return first.changeInfo() == second.changeInfo()
                && first.postMessages() == second.postMessages()
                && first.editMessages() == second.editMessages()
                && first.deleteMessages() == second.deleteMessages()
                && first.banUsers() == second.banUsers()
                && first.inviteUsers() == second.inviteUsers()
                && first.pinMessages() == second.pinMessages()
                && first.addAdmins() == second.addAdmins()
                && first.anonymous() == second.anonymous()
                && first.manageCall() == second.manageCall()
                && first.manageTopics() == second.manageTopics();
    }

    static int fingerprint(ChatAdminRights rights) {
        int result = 17;
        result = 31 * result + (rights.changeInfo() ? 1 : 0);
        result = 31 * result + (rights.postMessages() ? 1 : 0);
        result = 31 * result + (rights.editMessages() ? 1 : 0);
        result = 31 * result + (rights.deleteMessages() ? 1 : 0);
        result = 31 * result + (rights.banUsers() ? 1 : 0);
        result = 31 * result + (rights.inviteUsers() ? 1 : 0);
        result = 31 * result + (rights.pinMessages() ? 1 : 0);
        result = 31 * result + (rights.addAdmins() ? 1 : 0);
        result = 31 * result + (rights.anonymous() ? 1 : 0);
        result = 31 * result + (rights.manageCall() ? 1 : 0);
        result = 31 * result + (rights.manageTopics() ? 1 : 0);
        return result;
    }
}
