package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginEventGateTest {

    @Test
    public void dialogEventsRequireUnlockedActivatedAccountAndNoSecret() {
        assertTrue(PluginEventGate.visible(false, true, false));
        assertFalse(PluginEventGate.visible(true, true, false));
        assertFalse(PluginEventGate.visible(false, false, false));
        assertFalse(PluginEventGate.visible(false, true, true));
    }

    @Test
    public void globalEventsRequireUnlockedAppWithAnAccount() {
        assertTrue(PluginEventGate.globalVisible(false, 1));
        assertFalse(PluginEventGate.globalVisible(true, 1));
        assertFalse(PluginEventGate.globalVisible(false, 0));
    }
}
