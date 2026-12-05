package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.events.AutomationEvent;
import dev.nextgram.plugin.v1.events.ChatAdminChangedEvent;
import dev.nextgram.plugin.v1.events.ChatMemberEvent;
import dev.nextgram.plugin.v1.events.ChatTitleChangedEvent;
import dev.nextgram.plugin.v1.events.MessagePinnedEvent;
import dev.nextgram.plugin.v1.events.MessageReactionEvent;
import dev.nextgram.plugin.v1.events.MessageReadEvent;
import dev.nextgram.plugin.v1.events.NotificationEvent;
import dev.nextgram.plugin.v1.events.ResourceChangedEvent;
import dev.nextgram.plugin.v1.host.ResourceKind;

public class PluginEventClassesTest {

    @Test
    public void reactionCarriesAccountAndBoundedReaction() {
        MessageReactionEvent event = new MessageReactionEvent(
                1, -100L, 7, repeat('x', 100), 42L, 1000L);

        assertEquals(1, event.account());
        assertEquals(-100L, event.dialogId());
        assertEquals(7, event.messageId());
        assertEquals(42L, event.senderId());
        assertEquals(64, event.reaction().length());
        assertEquals(1000L, event.timestamp());
    }

    @Test
    public void pinnedCarriesState() {
        MessagePinnedEvent event = new MessagePinnedEvent(2, -200L, 8, false, 2000L);

        assertEquals(2, event.account());
        assertEquals(-200L, event.dialogId());
        assertEquals(8, event.messageId());
        assertFalse(event.pinned());
        assertEquals(2000L, event.timestamp());
    }

    @Test
    public void readCopiesAndBoundsMessageIds() {
        List<Integer> ids = new ArrayList<>(Arrays.asList(1, 2, 3));
        MessageReadEvent event = new MessageReadEvent(3, 300L, ids, 3000L);
        ids.add(4);

        assertEquals(Arrays.asList(1, 2, 3), event.messageIds());
        assertFalse(event.messageIds().contains(4));

        List<Integer> many = new ArrayList<>();
        for (int id = 0; id < 150; id++) {
            many.add(id);
        }
        assertEquals(100, new MessageReadEvent(3, 300L, many, 0L).messageIds().size());
    }

    @Test
    public void titleIsBounded() {
        ChatTitleChangedEvent event = new ChatTitleChangedEvent(4, -400L, repeat('t', 400), 4000L);

        assertEquals(4, event.account());
        assertEquals(-400L, event.dialogId());
        assertEquals(256, event.title().length());
    }

    @Test
    public void memberCarriesChangeEnum() {
        ChatMemberEvent event = new ChatMemberEvent(
                5, -500L, 55L, ChatMemberEvent.Change.BANNED, 5000L);

        assertEquals(5, event.account());
        assertEquals(-500L, event.dialogId());
        assertEquals(55L, event.userId());
        assertEquals(ChatMemberEvent.Change.BANNED, event.change());
    }

    @Test
    public void adminDefaultsToNoRights() {
        ChatAdminChangedEvent event = new ChatAdminChangedEvent(6, -600L, 66L, null, 6000L);

        assertEquals(6, event.account());
        assertEquals(66L, event.userId());
        assertFalse(event.rights().addAdmins());
        assertFalse(event.rights().banUsers());
    }

    @Test
    public void resourceChangedIsGlobalAndImmutable() {
        EnumSet<ResourceKind> kinds = EnumSet.of(ResourceKind.FONT, ResourceKind.SOUND);
        ResourceChangedEvent event = new ResourceChangedEvent("dev.example.provider", kinds, 7000L);
        kinds.add(ResourceKind.CHROME);

        assertEquals(-1, event.account());
        assertEquals("dev.example.provider", event.providerPluginId());
        assertEquals(2, event.kinds().size());
        assertTrue(event.kinds().contains(ResourceKind.FONT));
        assertFalse(event.kinds().contains(ResourceKind.CHROME));
    }

    @Test
    public void automationCarriesStatusAndNullableError() {
        AutomationEvent event = new AutomationEvent("rule", "RUN_FAILED", "E_FLOOD_WAIT", 8000L);

        assertEquals(-1, event.account());
        assertEquals("rule", event.ruleId());
        assertEquals("RUN_FAILED", event.status());
        assertEquals("E_FLOOD_WAIT", event.errorCode());

        assertNull(new AutomationEvent("rule", "RUN_OK", null, 0L).errorCode());
    }

    @Test
    public void notificationCarriesBoundedContent() {
        NotificationEvent event = new NotificationEvent(
                7, 700L, repeat('a', 400), repeat('b', 900), 9000L);

        assertEquals(7, event.account());
        assertEquals(700L, event.dialogId());
        assertEquals(256, event.title().length());
        assertEquals(512, event.text().length());
        assertEquals(9000L, event.timestamp());
    }

    private static String repeat(char value, int count) {
        StringBuilder result = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            result.append(value);
        }
        return result.toString();
    }
}
