package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

public class PluginPrivacyGateTest {

    @After
    public void tearDown() {
        PluginPrivacyGate.remove("test.one");
        PluginPrivacyGate.remove("test.two");
    }

    @Test
    public void aggregatesHidingAcrossProviders() {
        PluginPrivacyGate.setHideTyping("test.one", true);
        PluginPrivacyGate.setHideReadReceipts("test.two", true);
        PluginPrivacyGate.setHideStoryViews("test.two", true);
        PluginPrivacyGate.setSendDelaySeconds("test.one", 10);
        PluginPrivacyGate.setSendDelaySeconds("test.two", 25);

        assertTrue(PluginPrivacyGate.shouldSuppressTyping());
        assertTrue(PluginPrivacyGate.shouldSuppressReadReceipts());
        assertTrue(PluginPrivacyGate.shouldSuppressStoryViews());
        assertEquals(25, PluginPrivacyGate.sendDelaySeconds());
    }

    @Test
    public void invisiblePresenceSuppressesTyping() {
        PluginPrivacyGate.setPresenceMode("test.one", PluginPrivacyGate.PRESENCE_INVISIBLE);

        assertTrue(PluginPrivacyGate.shouldSuppressTyping());
    }

    @Test
    public void strongestPresenceWinsAndRemovalRestoresDefaults() {
        PluginPrivacyGate.setPresenceMode("test.one", PluginPrivacyGate.PRESENCE_ALWAYS_ONLINE);
        PluginPrivacyGate.setPresenceMode("test.two", PluginPrivacyGate.PRESENCE_INVISIBLE);
        assertEquals(PluginPrivacyGate.PRESENCE_INVISIBLE, PluginPrivacyGate.presenceMode());

        PluginPrivacyGate.remove("test.two");
        assertEquals(PluginPrivacyGate.PRESENCE_ALWAYS_ONLINE, PluginPrivacyGate.presenceMode());

        PluginPrivacyGate.remove("test.one");
        assertEquals(PluginPrivacyGate.PRESENCE_NORMAL, PluginPrivacyGate.presenceMode());
        assertFalse(PluginPrivacyGate.shouldSuppressTyping());
    }
}
