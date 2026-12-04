package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class IconCatalogueTest {

    @Test
    public void acceptsCatalogueKeys() {
        assertEquals(8, IconCatalogue.keys().size());
        assertTrue(IconCatalogue.isAllowed("chat.action.reply"));
        assertTrue(IconCatalogue.isAllowed("chat.action.forward"));
        assertTrue(IconCatalogue.isAllowed("chat.action.delete"));
        assertTrue(IconCatalogue.isAllowed("settings.icon"));
        assertTrue(IconCatalogue.isAllowed("tab.chat"));
        assertTrue(IconCatalogue.isAllowed("tab.contacts"));
        assertTrue(IconCatalogue.isAllowed("tab.profile"));
        assertTrue(IconCatalogue.isAllowed("chatlist.badge"));
    }

    @Test
    public void rejectsUnknownKeys() {
        assertFalse(IconCatalogue.isAllowed("chat.action.teleport"));
        assertFalse(IconCatalogue.isAllowed("settings.icon.extra"));
        assertFalse(IconCatalogue.isAllowed(""));
        assertFalse(IconCatalogue.isAllowed(null));
    }
}
