package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class PluginAuditPresentationTest {

    @Test
    public void rowsAreBoundedToTheNewestEntries() {
        List<PluginAuditLog.Entry> entries = new ArrayList<>();
        for (int index = 0; index < 150; index++) {
            entries.add(entry("send_text", "ok", index));
        }
        List<PluginAuditPresentation.Row> rows = PluginAuditPresentation.recent(entries);
        assertEquals(PluginAuditPresentation.MAX_ROWS, rows.size());
        assertEquals(149, rows.get(rows.size() - 1).timestamp());
        assertEquals(130, rows.get(0).timestamp());
    }

    @Test
    public void explicitLimitIsAlsoBounded() {
        List<PluginAuditLog.Entry> entries = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            entries.add(entry("send_text", "ok", index));
        }
        assertEquals(3, PluginAuditPresentation.recent(entries, 3).size());
        assertEquals(0, PluginAuditPresentation.recent(entries, 0).size());
        assertEquals(10, PluginAuditPresentation.recent(entries, 500).size());
    }

    @Test
    public void messageTextNamesAndPhoneNumbersNeverReachTheRow() {
        PluginAuditLog.Entry entry = entry(
                "send_text",
                "top secret message from Alice +7 999 123-45-67",
                7
        );
        PluginAuditPresentation.Row row = PluginAuditPresentation.recent(
                java.util.Collections.singletonList(entry)
        ).get(0);
        assertEquals("send_text", row.action());
        assertEquals("done", row.result());
        assertFalse(row.result().contains("Alice"));
        assertFalse(row.result().contains("999"));
        assertFalse(row.result().contains("secret"));
    }

    @Test
    public void codeOnlyResultsSurvive() {
        PluginAuditPresentation.Row row = PluginAuditPresentation.recent(
                java.util.Collections.singletonList(entry("send_text", "E_TELEGRAM", 1))
        ).get(0);
        assertEquals("E_TELEGRAM", row.result());
    }

    @Test
    public void phoneLikeActionFallsBack() {
        PluginAuditPresentation.Row row = PluginAuditPresentation.recent(
                java.util.Collections.singletonList(entry("79991234567", "ok", 1))
        ).get(0);
        assertEquals("event", row.action());
    }

    @Test
    public void chatAndMessageIdentifiersAreNotExposed() {
        PluginAuditLog.Entry entry = new PluginAuditLog.Entry(
                "send_text",
                0,
                123456789L,
                987654321L,
                new int[]{42, 43},
                "ok",
                1000L
        );
        PluginAuditPresentation.Row row = PluginAuditPresentation.recent(
                java.util.Collections.singletonList(entry)
        ).get(0);
        assertTrue(row.action().equals("send_text"));
        assertTrue(row.result().equals("ok"));
        assertEquals(1000L, row.timestamp());
        Set<String> fields = new java.util.HashSet<>();
        for (java.lang.reflect.Field field : PluginAuditPresentation.Row.class.getDeclaredFields()) {
            fields.add(field.getName());
        }
        assertEquals(
                new java.util.HashSet<>(java.util.Arrays.asList("action", "result", "account", "timestamp")),
                fields
        );
    }

    private static PluginAuditLog.Entry entry(String action, String result, long timestamp) {
        return new PluginAuditLog.Entry(action, 0, 0, 0, new int[0], result, timestamp);
    }
}
