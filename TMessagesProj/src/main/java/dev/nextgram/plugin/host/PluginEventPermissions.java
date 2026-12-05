package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.EventListener;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.events.AutomationEvent;
import dev.nextgram.plugin.v1.events.ChatAdminChangedEvent;
import dev.nextgram.plugin.v1.events.ChatClosedEvent;
import dev.nextgram.plugin.v1.events.ChatMemberEvent;
import dev.nextgram.plugin.v1.events.ChatOpenedEvent;
import dev.nextgram.plugin.v1.events.ChatTitleChangedEvent;
import dev.nextgram.plugin.v1.events.MessageEvent;
import dev.nextgram.plugin.v1.events.MessagePinnedEvent;
import dev.nextgram.plugin.v1.events.MessageReactionEvent;
import dev.nextgram.plugin.v1.events.MessageReadEvent;
import dev.nextgram.plugin.v1.events.NotificationEvent;
import dev.nextgram.plugin.v1.events.ResourceChangedEvent;

final class PluginEventPermissions {

    private PluginEventPermissions() {
    }

    static String required(Class<? extends Event> type) {
        if (type == MessageEvent.class
                || type == MessageReactionEvent.class
                || type == MessagePinnedEvent.class
                || type == MessageReadEvent.class) {
            return Permissions.MESSAGES_READ;
        }
        if (type == ChatOpenedEvent.class || type == ChatClosedEvent.class || type == ChatTitleChangedEvent.class) {
            return Permissions.CHATS_READ;
        }
        if (type == ChatMemberEvent.class || type == ChatAdminChangedEvent.class) {
            return Permissions.CHATS_MEMBERS_READ;
        }
        if (type == ResourceChangedEvent.class) {
            return Permissions.UI_RESOURCES;
        }
        if (type == AutomationEvent.class) {
            return Permissions.MESSAGES_AUTOMATION;
        }
        if (type == NotificationEvent.class) {
            return Permissions.NOTIFICATIONS_READ;
        }
        return null;
    }

    static <T extends Event> EventListener<T> guard(
            PluginPermissions permissions,
            String permission,
            EventListener<T> listener) {
        if (permission == null) {
            return listener;
        }
        return event -> {
            if (permissions.isGranted(permission)) {
                listener.onEvent(event);
            }
        };
    }
}
