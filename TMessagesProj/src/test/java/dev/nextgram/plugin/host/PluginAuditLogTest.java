package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginAuditLogTest {

    @Test
    public void keepsOnlyTheNewestEntriesPerPlugin() {
        PluginAuditLog log = new PluginAuditLog();
        for (int index = 0; index < PluginAuditLog.MAX_ENTRIES_PER_PLUGIN + 40; index++) {
            log.record("plugin.a", "send_text", 0, 0, 0, new int[0], "ok", index);
            log.record("plugin.b", "send_text", 0, 0, 0, new int[0], "ok", index);
        }
        assertEquals(PluginAuditLog.MAX_ENTRIES_PER_PLUGIN, log.entries("plugin.a").size());
        assertEquals(PluginAuditLog.MAX_ENTRIES_PER_PLUGIN, log.entries("plugin.b").size());
        assertEquals(
                PluginAuditLog.MAX_ENTRIES_PER_PLUGIN + 39,
                log.entries("plugin.a").get(PluginAuditLog.MAX_ENTRIES_PER_PLUGIN - 1).timestamp()
        );
    }

    @Test
    public void clearRemovesOnlyOnePlugin() {
        PluginAuditLog log = new PluginAuditLog();
        log.record("plugin.a", "send_text", 0, 0, 0, new int[0], "ok", 1);
        log.record("plugin.b", "send_text", 0, 0, 0, new int[0], "ok", 1);
        log.clear("plugin.a");
        assertTrue(log.entries("plugin.a").isEmpty());
        assertEquals(1, log.entries("plugin.b").size());
    }
}
