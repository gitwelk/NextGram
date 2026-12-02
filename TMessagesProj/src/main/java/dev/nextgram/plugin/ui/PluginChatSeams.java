package dev.nextgram.plugin.ui;

import android.util.SparseArray;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginStorage;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.ChatToolbarActionContext;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.MessageActionContext;

public final class PluginChatSeams {

    public static final int MESSAGE_OPTION_BASE = 10000;
    public static final int TOOLBAR_ID_BASE = 20000;

    private PluginChatSeams() {
    }

    public static final class MessageTarget {
        private final String pluginId;
        private final MessageAction action;
        private final MessageSnapshot snapshot;

        private MessageTarget(String pluginId, MessageAction action, MessageSnapshot snapshot) {
            this.pluginId = pluginId;
            this.action = action;
            this.snapshot = snapshot;
        }
    }

    public static final class ToolbarTarget {
        private final String pluginId;
        private final ChatToolbarAction action;
        private final DialogSnapshot snapshot;

        private ToolbarTarget(String pluginId, ChatToolbarAction action, DialogSnapshot snapshot) {
            this.pluginId = pluginId;
            this.action = action;
            this.snapshot = snapshot;
        }
    }

    public static void appendMessageActions(
            ChatActivity activity,
            org.telegram.messenger.MessageObject message,
            SparseArray<MessageTarget> targets,
            ArrayList<CharSequence> items,
            ArrayList<Integer> icons,
            ArrayList<Integer> options
    ) {
        if (activity == null || message == null || message.isSecret() || activity.isSecretChat()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        MessageSnapshot snapshot = messageSnapshot(activity, message);
        List<ContributionRegistry.MessageActionContribution> contributions = runtime.messageActions();
        for (ContributionRegistry.MessageActionContribution contribution : contributions) {
            MessageAction action = contribution.action();
            PluginContext plugin = runtime.pluginContext(contribution.pluginId());
            if (plugin == null || !allowed(plugin, action.permission())) {
                continue;
            }
            boolean visible = PluginGuard.callValue(
                    contribution.pluginId(),
                    "message action visibility",
                    () -> action.visibility() == null || action.visibility().isVisible(snapshot),
                    false
            );
            if (!visible) {
                continue;
            }
            CharSequence title = action.title().fallback();
            if (title == null || title.length() == 0) {
                continue;
            }
            int option = MESSAGE_OPTION_BASE + targets.size();
            targets.put(option, new MessageTarget(contribution.pluginId(), action, snapshot));
            items.add(title);
            icons.add(PluginIcons.resolve(action.icon()));
            options.add(option);
        }
    }

    public static boolean invokeMessageAction(ChatActivity activity, int option, SparseArray<MessageTarget> targets) {
        MessageTarget target = targets.get(option);
        if (target == null) {
            return false;
        }
        targets.clear();
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext plugin = runtime != null ? runtime.pluginContext(target.pluginId) : null;
        if (plugin == null || !allowed(plugin, target.action.permission())) {
            return true;
        }
        PluginGuard.call(target.pluginId, "message action", () ->
                target.action.handler().handle(messageContext(plugin), target.snapshot));
        return true;
    }

    public static void appendToolbarActions(
            ChatActivity activity,
            ActionBarMenuItem headerItem,
            SparseArray<ToolbarTarget> targets
    ) {
        if (activity == null || headerItem == null || activity.isSecretChat()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        DialogSnapshot snapshot = dialogSnapshot(activity);
        List<ContributionRegistry.ChatToolbarContribution> contributions = runtime.chatToolbarActions();
        boolean gapAdded = false;
        for (ContributionRegistry.ChatToolbarContribution contribution : contributions) {
            ChatToolbarAction action = contribution.action();
            PluginContext plugin = runtime.pluginContext(contribution.pluginId());
            if (plugin == null || !allowed(plugin, action.permission())) {
                continue;
            }
            boolean visible = PluginGuard.callValue(
                    contribution.pluginId(),
                    "chat action visibility",
                    () -> action.visibility() == null || action.visibility().isVisible(snapshot),
                    false
            );
            if (!visible) {
                continue;
            }
            CharSequence title = action.title().fallback();
            if (title == null || title.length() == 0) {
                continue;
            }
            if (!gapAdded) {
                headerItem.lazilyAddColoredGap();
                gapAdded = true;
            }
            int id = TOOLBAR_ID_BASE + targets.size();
            targets.put(id, new ToolbarTarget(contribution.pluginId(), action, snapshot));
            ActionBarMenuItem.Item item = headerItem.lazilyAddSubItem(id, PluginIcons.resolve(action.icon()), title);
            item.setOnClickListener(view -> {
                headerItem.closeSubMenu();
                invokeToolbarAction(id, targets);
            });
        }
    }

    private static boolean invokeToolbarAction(int id, SparseArray<ToolbarTarget> targets) {
        ToolbarTarget target = targets.get(id);
        if (target == null) {
            return false;
        }
        targets.clear();
        PluginRuntime runtime = PluginRuntime.peek();
        PluginContext plugin = runtime != null ? runtime.pluginContext(target.pluginId) : null;
        if (plugin == null || !allowed(plugin, target.action.permission())) {
            return true;
        }
        PluginGuard.call(target.pluginId, "chat action", () ->
                target.action.handler().handle(toolbarContext(plugin), target.snapshot));
        return true;
    }

    private static boolean allowed(PluginContext plugin, String permission) {
        if (!plugin.permissions().isGranted(Permissions.UI_CHAT)) {
            return false;
        }
        return permission == null || plugin.permissions().isGranted(permission);
    }

    private static MessageActionContext messageContext(PluginContext plugin) {
        return new MessageActionContext() {
            @Override
            public PluginContext plugin() {
                return plugin;
            }

            @Override
            public PluginUi ui() {
                return plugin.ui();
            }

            @Override
            public PluginStorage storage() {
                return plugin.storage();
            }

            @Override
            public dev.nextgram.plugin.v1.PluginPermissions permissions() {
                return plugin.permissions();
            }
        };
    }

    private static ChatToolbarActionContext toolbarContext(PluginContext plugin) {
        return new ChatToolbarActionContext() {
            @Override
            public PluginContext plugin() {
                return plugin;
            }

            @Override
            public PluginUi ui() {
                return plugin.ui();
            }

            @Override
            public PluginStorage storage() {
                return plugin.storage();
            }

            @Override
            public dev.nextgram.plugin.v1.PluginPermissions permissions() {
                return plugin.permissions();
            }
        };
    }

    private static MessageSnapshot messageSnapshot(ChatActivity activity, org.telegram.messenger.MessageObject message) {
        int account = activity.getCurrentAccount();
        long senderId = message.getFromChatId();
        return new MessageSnapshot(
                account,
                message.getDialogId(),
                message.getId(),
                message.messageOwner != null ? message.messageOwner.date : 0,
                senderId,
                peerName(account, senderId),
                message.isOut(),
                messageKind(message),
                text(message.messageText),
                text(message.caption),
                entities(message),
                message.isSecret()
        );
    }

    private static DialogSnapshot dialogSnapshot(ChatActivity activity) {
        TLRPC.User user = activity.getCurrentUser();
        TLRPC.Chat chat = activity.getCurrentChat();
        String title = user != null ? UserObject.getUserName(user) : chat != null ? chat.title : "";
        boolean channel = chat != null && ChatObject.isChannelAndNotMegaGroup(chat);
        return new DialogSnapshot(
                activity.getCurrentAccount(),
                activity.getDialogId(),
                title,
                chat != null && !channel,
                channel,
                activity.isSecretChat()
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

    private static MessageKind messageKind(org.telegram.messenger.MessageObject message) {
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
        if (message.messageOwner != null && message.messageOwner.media instanceof TLRPC.TL_messageMediaContact) {
            return MessageKind.CONTACT;
        }
        if (!message.isMediaEmpty()) {
            return MessageKind.FILE;
        }
        if (message.messageOwner != null && message.messageOwner.action != null) {
            return MessageKind.SERVICE;
        }
        return MessageKind.TEXT;
    }

    private static String text(CharSequence value) {
        return value != null ? value.toString() : null;
    }

    private static List<MessageEntity> entities(org.telegram.messenger.MessageObject message) {
        if (message.messageOwner == null || message.messageOwner.entities == null
                || message.messageOwner.entities.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        List<MessageEntity> result = new ArrayList<>();
        for (TLRPC.MessageEntity entity : message.messageOwner.entities) {
            result.add(new MessageEntity(entityType(entity), entity.offset, entity.length, entity.url));
        }
        return result;
    }

    private static MessageEntity.Type entityType(TLRPC.MessageEntity entity) {
        if (entity instanceof TLRPC.TL_messageEntityBold) {
            return MessageEntity.Type.BOLD;
        }
        if (entity instanceof TLRPC.TL_messageEntityItalic) {
            return MessageEntity.Type.ITALIC;
        }
        if (entity instanceof TLRPC.TL_messageEntityUnderline) {
            return MessageEntity.Type.UNDERLINE;
        }
        if (entity instanceof TLRPC.TL_messageEntityStrike) {
            return MessageEntity.Type.STRIKETHROUGH;
        }
        if (entity instanceof TLRPC.TL_messageEntitySpoiler) {
            return MessageEntity.Type.SPOILER;
        }
        if (entity instanceof TLRPC.TL_messageEntityCode) {
            return MessageEntity.Type.CODE;
        }
        if (entity instanceof TLRPC.TL_messageEntityPre) {
            return MessageEntity.Type.PRE;
        }
        if (entity instanceof TLRPC.TL_messageEntityBlockquote) {
            return MessageEntity.Type.BLOCKQUOTE;
        }
        if (entity instanceof TLRPC.TL_messageEntityTextUrl) {
            return MessageEntity.Type.TEXT_URL;
        }
        if (entity instanceof TLRPC.TL_messageEntityMentionName) {
            return MessageEntity.Type.MENTION;
        }
        if (entity instanceof TLRPC.TL_messageEntityHashtag) {
            return MessageEntity.Type.HASHTAG;
        }
        if (entity instanceof TLRPC.TL_messageEntityCashtag) {
            return MessageEntity.Type.CASHTAG;
        }
        if (entity instanceof TLRPC.TL_messageEntityBotCommand) {
            return MessageEntity.Type.BOT_COMMAND;
        }
        if (entity instanceof TLRPC.TL_messageEntityUrl) {
            return MessageEntity.Type.URL;
        }
        if (entity instanceof TLRPC.TL_messageEntityEmail) {
            return MessageEntity.Type.EMAIL;
        }
        if (entity instanceof TLRPC.TL_messageEntityPhone) {
            return MessageEntity.Type.PHONE;
        }
        if (entity instanceof TLRPC.TL_messageEntityCustomEmoji) {
            return MessageEntity.Type.CUSTOM_EMOJI;
        }
        return MessageEntity.Type.OTHER;
    }
}
