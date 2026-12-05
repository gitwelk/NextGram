package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import dev.nextgram.plugin.v1.Permissions;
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

public class PluginEventPermissionsTest {

    @Test
    public void mapsMessageEventsToReadPermission() {
        assertEquals(Permissions.MESSAGES_READ, PluginEventPermissions.required(MessageEvent.class));
        assertEquals(Permissions.MESSAGES_READ, PluginEventPermissions.required(MessageReactionEvent.class));
        assertEquals(Permissions.MESSAGES_READ, PluginEventPermissions.required(MessagePinnedEvent.class));
        assertEquals(Permissions.MESSAGES_READ, PluginEventPermissions.required(MessageReadEvent.class));
    }

    @Test
    public void mapsChatEventsToChatPermissions() {
        assertEquals(Permissions.CHATS_READ, PluginEventPermissions.required(ChatOpenedEvent.class));
        assertEquals(Permissions.CHATS_READ, PluginEventPermissions.required(ChatClosedEvent.class));
        assertEquals(Permissions.CHATS_READ, PluginEventPermissions.required(ChatTitleChangedEvent.class));
        assertEquals(Permissions.CHATS_MEMBERS_READ, PluginEventPermissions.required(ChatMemberEvent.class));
        assertEquals(Permissions.CHATS_MEMBERS_READ, PluginEventPermissions.required(ChatAdminChangedEvent.class));
    }

    @Test
    public void mapsGlobalEventsToTheirPermissions() {
        assertEquals(Permissions.UI_RESOURCES, PluginEventPermissions.required(ResourceChangedEvent.class));
        assertEquals(Permissions.MESSAGES_AUTOMATION, PluginEventPermissions.required(AutomationEvent.class));
        assertEquals(Permissions.NOTIFICATIONS_READ, PluginEventPermissions.required(NotificationEvent.class));
    }
}
