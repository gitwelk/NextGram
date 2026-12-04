package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ui.ChatToolbarAction;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;
import dev.nextgram.plugin.v1.ui.menu.MessageMenuProvider;

public final class ContributionRegistry {

    public static final class SettingsContribution {
        private final String pluginId;
        private final SettingsEntry entry;

        SettingsContribution(String pluginId, SettingsEntry entry) {
            this.pluginId = pluginId;
            this.entry = entry;
        }

        public String pluginId() {
            return pluginId;
        }

        public SettingsEntry entry() {
            return entry;
        }
    }

    public static final class MessageActionContribution {
        private final String pluginId;
        private final MessageAction action;

        MessageActionContribution(String pluginId, MessageAction action) {
            this.pluginId = pluginId;
            this.action = action;
        }

        public String pluginId() {
            return pluginId;
        }

        public MessageAction action() {
            return action;
        }
    }

    public static final class ChatToolbarContribution {
        private final String pluginId;
        private final ChatToolbarAction action;

        ChatToolbarContribution(String pluginId, ChatToolbarAction action) {
            this.pluginId = pluginId;
            this.action = action;
        }

        public String pluginId() {
            return pluginId;
        }

        public ChatToolbarAction action() {
            return action;
        }
    }

    public static final class MessageMenuContribution {
        private final String pluginId;
        private final MessageMenuProvider provider;

        MessageMenuContribution(String pluginId, MessageMenuProvider provider) {
            this.pluginId = pluginId;
            this.provider = provider;
        }

        public String pluginId() {
            return pluginId;
        }

        public MessageMenuProvider provider() {
            return provider;
        }
    }

    private final Map<String, SettingsContribution> settings = new LinkedHashMap<>();
    private final Map<String, MessageActionContribution> messageActions = new LinkedHashMap<>();
    private final Map<String, ChatToolbarContribution> toolbarActions = new LinkedHashMap<>();
    private final Map<String, MessageMenuContribution> messageMenus = new LinkedHashMap<>();

    public synchronized Registration addSettings(String pluginId, SettingsEntry entry) {
        String key = key(pluginId, entry.id());
        if (settings.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate settings entry id: " + entry.id());
        }
        SettingsContribution contribution = new SettingsContribution(pluginId, entry);
        settings.put(key, contribution);
        return new ContributionRegistration(key, () -> settings.remove(key));
    }

    public synchronized Registration addMessageAction(String pluginId, MessageAction action) {
        String key = key(pluginId, action.id());
        if (messageActions.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate message action id: " + action.id());
        }
        MessageActionContribution contribution = new MessageActionContribution(pluginId, action);
        messageActions.put(key, contribution);
        return new ContributionRegistration(key, () -> messageActions.remove(key));
    }

    public synchronized Registration addChatToolbarAction(String pluginId, ChatToolbarAction action) {
        String key = key(pluginId, action.id());
        if (toolbarActions.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate toolbar action id: " + action.id());
        }
        ChatToolbarContribution contribution = new ChatToolbarContribution(pluginId, action);
        toolbarActions.put(key, contribution);
        return new ContributionRegistration(key, () -> toolbarActions.remove(key));
    }

    public synchronized Registration addMessageMenuProvider(String pluginId, MessageMenuProvider provider) {
        if (messageMenus.containsKey(pluginId)) {
            throw new IllegalArgumentException("Duplicate message menu provider: " + pluginId);
        }
        MessageMenuContribution contribution = new MessageMenuContribution(pluginId, provider);
        messageMenus.put(pluginId, contribution);
        return new ContributionRegistration(pluginId, () -> messageMenus.remove(pluginId));
    }

    public synchronized List<SettingsContribution> settings() {
        return Collections.unmodifiableList(new ArrayList<>(settings.values()));
    }

    public synchronized List<MessageActionContribution> messageActions() {
        return Collections.unmodifiableList(new ArrayList<>(messageActions.values()));
    }

    public synchronized List<ChatToolbarContribution> chatToolbarActions() {
        return Collections.unmodifiableList(new ArrayList<>(toolbarActions.values()));
    }

    public synchronized List<MessageMenuContribution> messageMenus() {
        return Collections.unmodifiableList(new ArrayList<>(messageMenus.values()));
    }

    public synchronized boolean hasSettings() {
        return !settings.isEmpty();
    }

    public synchronized boolean hasMessageActions() {
        return !messageActions.isEmpty();
    }

    public synchronized void removeAll(String pluginId) {
        String prefix = pluginId + "/";
        settings.keySet().removeIf(key -> key.startsWith(prefix));
        messageActions.keySet().removeIf(key -> key.startsWith(prefix));
        toolbarActions.keySet().removeIf(key -> key.startsWith(prefix));
        messageMenus.remove(pluginId);
    }

    private static String key(String pluginId, String contributionId) {
        return pluginId + "/" + contributionId;
    }

    private static final class ContributionRegistration implements Registration {
        private final String id;
        private final Runnable remover;
        private volatile boolean active = true;

        ContributionRegistration(String id, Runnable remover) {
            this.id = id;
            this.remover = remover;
        }

        @Override
        public synchronized void close() {
            if (active) {
                active = false;
                remover.run();
            }
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public String contributionId() {
            return id;
        }
    }
}
