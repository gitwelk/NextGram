package dev.nextgram.plugin.debug;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class BridgeTraceTest {

    @Before
    public void enableTracing() {
        BridgeTrace.setEnabledForTests(true);
        BridgeTrace.clear();
    }

    @After
    public void disableTracing() {
        BridgeTrace.setEnabledForTests(false);
        BridgeTrace.clear();
    }

    @Test
    public void bufferIsBounded() {
        BridgeTrace.clear();
        for (int index = 0; index < BridgeTrace.MAX_ENTRIES + 5; index++) {
            record("dev.test", "method." + index, "ok", null);
        }

        List<BridgeTrace.Entry> entries = BridgeTrace.snapshot("dev.test", BridgeTrace.MAX_ENTRIES);

        assertEquals(BridgeTrace.MAX_ENTRIES, entries.size());
        assertEquals("method." + (BridgeTrace.MAX_ENTRIES + 4), entries.get(0).method());
        assertEquals("method.5", entries.get(entries.size() - 1).method());
    }

    @Test
    public void snapshotFiltersByPluginAndClampsLimit() {
        BridgeTrace.clear();
        record("dev.one", "messages.getMessages", "ok", null);
        record("dev.two", "chats.getDialogs", "error", "E_PERMISSION");
        record("dev.one", "storage.get", "ok", null);

        List<BridgeTrace.Entry> one = BridgeTrace.snapshot("dev.one", 0);
        List<BridgeTrace.Entry> two = BridgeTrace.snapshot("dev.two", 10);

        assertEquals(1, one.size());
        assertEquals("storage.get", one.get(0).method());
        assertEquals(1, two.size());
        assertEquals("E_PERMISSION", two.get(0).errorCode());
        assertNull(one.get(0).errorCode());
    }

    @Test
    public void entriesCarryOnlySafeMetadata() {
        BridgeTrace.clear();
        long started = 1_000_000L;
        BridgeTrace.record("dev.test", "http.request", started, started + 12_000_000L, 100, 2048, "ok", null);

        BridgeTrace.Entry entry = BridgeTrace.snapshot("dev.test", 1).get(0);

        assertEquals("dev.test", entry.pluginId());
        assertEquals("http.request", entry.method());
        assertEquals(12L, entry.durationMs());
        assertEquals(100, entry.requestBytes());
        assertEquals(2048, entry.responseBytes());
        assertEquals("ok", entry.outcome());
        assertTrue(entry.at() > 0L);
    }

    @Test
    public void methodNamesAreSanitized() {
        BridgeTrace.clear();
        record("dev.test", "secret message\nwith spaces", "ok", null);

        BridgeTrace.Entry entry = BridgeTrace.snapshot("dev.test", 1).get(0);

        assertEquals("secret?message?with?spaces", entry.method());
    }

    @Test
    public void clearRemovesEntries() {
        record("dev.test", "log", "ok", null);
        BridgeTrace.clear();

        assertTrue(BridgeTrace.snapshot("dev.test", 10).isEmpty());
    }

    @Test
    public void recordAndSnapshotAreEmptyWhileDisabled() {
        BridgeTrace.setEnabledForTests(false);
        record("dev.test", "log", "ok", null);

        assertTrue(BridgeTrace.snapshot(10).isEmpty());
        assertTrue(BridgeTrace.snapshot("dev.test", 10).isEmpty());
    }

    private static void record(String pluginId, String method, String outcome, String errorCode) {
        BridgeTrace.record(pluginId, method, 0L, 1_000_000L, 10, 20, outcome, errorCode);
    }
}
