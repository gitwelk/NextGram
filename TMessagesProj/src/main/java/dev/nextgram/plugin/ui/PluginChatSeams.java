package dev.nextgram.plugin.ui;

import android.util.SparseArray;

import org.telegram.messenger.ChatObject;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.host.ChatOpenTracker;
import dev.nextgram.plugin.host.ContributionRegistry;
import dev.nextgram.plugin.host.PluginGuard;
import dev.nextgram.plugin.host.PluginRuntime;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginStorage;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.events.ChatClosedEvent;
import dev.nextgram.plugin.v1.events.ChatOpenedEvent;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.ChatToolbarActionContext;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.MessageActionContext;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuContext;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuSpec;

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

    public static MessageMenuSpec resolveMessageMenu(ChatActivity activity, org.telegram.messenger.MessageObject message) {
        if (activity == null || message == null || message.isSecret() || activity.isSecretChat()) {
            return null;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return null;
        }
        MessageSnapshot snapshot = messageSnapshot(activity, message);
        long dialogId = message.getDialogId();
        List<ContributionRegistry.MessageMenuContribution> contributions = runtime.messageMenus();
        for (ContributionRegistry.MessageMenuContribution contribution : contributions) {
            PluginContext plugin = runtime.pluginContext(contribution.pluginId());
            if (plugin == null || !plugin.permissions().isGranted(Permissions.UI_CHAT)) {
                continue;
            }
            MessageMenuSpec spec = PluginGuard.callValue(
                    contribution.pluginId(),
                    "message menu",
                    () -> contribution.provider().build(new MessageMenuContext() {
                        @Override
                        public PluginContext plugin() {
                            return plugin;
                        }

                        @Override
                        public MessageSnapshot message() {
                            return snapshot;
                        }

                        @Override
                        public long dialogId() {
                            return dialogId;
                        }
                    }),
                    null
            );
            if (spec != null && !spec.isEmpty()) {
                return spec;
            }
        }
        return null;
    }

    public static void notifyChatOpened(ChatActivity activity, ChatOpenTracker tracker) {
        if (activity == null || tracker == null || activity.isSecretChat() || activity.isInPreviewMode()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !tracker.markOpened()) {
            return;
        }
        runtime.publish(new ChatOpenedEvent(dialogSnapshot(activity), System.currentTimeMillis()));
    }

    public static void notifyChatClosed(ChatActivity activity, ChatOpenTracker tracker) {
        if (activity == null || tracker == null || activity.isSecretChat() || !tracker.markClosed()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.publish(new ChatClosedEvent(
                    activity.getCurrentAccount(), activity.getDialogId(), System.currentTimeMillis()));
        }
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
        return PluginMessageSnapshots.snapshot(activity.getCurrentAccount(), message);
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

}
