package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.List;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.android.ScreenKey;
import dev.nextgram.plugin.v1.android.SlotKey;

public class PluginScreenCatalogueTest {

    @Test
    public void cataloguesEveryP0ScreenWithContentPermissions() {
        String[] ids = {
                "chat_list", "chat", "settings", "profile", "main_navigation",
                "contacts", "chat_topics", "chat_edit", "chat_members", "invite_links",
                "group_create", "channel_create", "theme", "data"
        };
        for (String id : ids) {
            ScreenKey key = ScreenKey.of(id);
            assertTrue(id, PluginScreenCatalogue.isCatalogued(key));
        }
        assertEquals(Permissions.CHATS_READ, PluginScreenCatalogue.screenPermissions(ScreenKey.CHAT_LIST).get(0));
        assertTrue(PluginScreenCatalogue.screenPermissions(ScreenKey.CHAT).contains(Permissions.MESSAGES_READ));
        assertTrue(PluginScreenCatalogue.screenPermissions(ScreenKey.CHAT_MEMBERS)
                .contains(Permissions.CHATS_MEMBERS_READ));
        assertTrue(PluginScreenCatalogue.screenPermissions(ScreenKey.CHAT_EDIT)
                .contains(Permissions.CHATS_ADMIN));
        assertTrue(PluginScreenCatalogue.screenPermissions(ScreenKey.GROUP_CREATE)
                .contains(Permissions.CHATS_CREATE));
        assertTrue(PluginScreenCatalogue.screenPermissions(ScreenKey.CHAT_TOPICS)
                .contains(Permissions.MESSAGES_READ));
    }

    @Test
    public void rejectsUnknownAndProtectedScreenIds() {
        assertUnknown("login");
        assertUnknown("passcode");
        assertUnknown("payments");
        assertUnknown("secret_chat");
        assertUnknown("nextgram_plugin_manager");
        assertUnknown(null);
    }

    @Test
    public void marksOnlySeamBackedSlotsAsAttached() {
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.CHAT_LIST_HEADER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.CHAT_LIST_FOOTER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.SETTINGS_HEADER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.SETTINGS_FOOTER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.CHAT_HEADER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.CHAT_COMPOSER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.PROFILE_HEADER));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.MAIN_NAVIGATION_START));
        assertTrue(PluginScreenCatalogue.isAttached(SlotKey.MAIN_NAVIGATION_END));

        assertFalse(PluginScreenCatalogue.isAttached(SlotKey.MESSAGE_BUBBLE_HEADER));
        assertFalse(PluginScreenCatalogue.isAttached(SlotKey.MESSAGE_BUBBLE_FOOTER));
        assertFalse(PluginScreenCatalogue.isAttached(SlotKey.CHAT_LIST_ITEM_BADGE));
        assertFalse(PluginScreenCatalogue.isAttached(SlotKey.NOTIFICATION_FOOTER));
        assertFalse(PluginScreenCatalogue.isAttached(null));

        assertEquals(9, PluginScreenCatalogue.attachedSlots().size());
        for (SlotKey key : PluginScreenCatalogue.attachedSlots()) {
            assertFalse(key.id(), PluginScreenCatalogue.slotPermissions(key).isEmpty());
        }
    }

    @Test
    public void cataloguesSlotsWithPermissions() {
        List<String> chatList = PluginScreenCatalogue.slotPermissions(SlotKey.CHAT_LIST_FOOTER);
        assertEquals(Permissions.UI_CHATLIST, chatList.get(0));
        assertEquals(Permissions.UI_SCREENS,
                PluginScreenCatalogue.slotPermissions(SlotKey.MAIN_NAVIGATION_END).get(0));
        assertEquals(Permissions.NOTIFICATIONS_MANAGE,
                PluginScreenCatalogue.slotPermissions(SlotKey.NOTIFICATION_FOOTER).get(0));
        assertFalse(PluginScreenCatalogue.slotPermissions(SlotKey.SETTINGS_HEADER).isEmpty());
    }

    private static void assertUnknown(String id) {
        try {
            ScreenKey.of(id);
            fail("Expected IllegalArgumentException for " + id);
        } catch (IllegalArgumentException expected) {
        }
    }
}
