package dev.nextgram.plugin.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import dev.nextgram.plugin.host.PluginRevocation;
import dev.nextgram.plugin.host.PluginRevocationFeed;

public class RepositoryRevocationParserTest {

    private static final String FINGERPRINT =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private static final String ENTRY = "{"
            + "\"id\":\"dev.example.bad\","
            + "\"fingerprint\":\"" + FINGERPRINT + "\","
            + "\"maxVersionCode\":12,"
            + "\"reason\":\"malware\","
            + "\"severity\":\"critical\""
            + "}";

    private static final String VALID = "{"
            + "\"format\":\"ngp-revocations\","
            + "\"formatVersion\":1,"
            + "\"issuedAt\":\"2026-12-02T00:00:00Z\","
            + "\"entries\":[" + ENTRY + "]"
            + "}";

    @Test
    public void parsesValidRevocations() throws Exception {
        PluginRevocationFeed feed = RepositoryRevocationParser.parse(VALID);
        assertEquals("2026-12-02T00:00:00Z", feed.issuedAt());
        assertEquals(1, feed.entries().size());
        PluginRevocation entry = feed.entries().get(0);
        assertEquals("dev.example.bad", entry.id());
        assertEquals(FINGERPRINT, entry.fingerprint());
        assertEquals(12, entry.maxVersionCode());
        assertEquals("malware", entry.reason());
        assertEquals(PluginRevocation.Severity.CRITICAL, entry.severity());
        assertTrue(entry.critical());
    }

    @Test
    public void matchesByFingerprintAndVersion() throws Exception {
        PluginRevocationFeed feed = RepositoryRevocationParser.parse(VALID);
        assertEquals("dev.example.bad", feed.match("dev.example.bad", FINGERPRINT, 12).id());
        assertNull(feed.match("dev.example.bad", FINGERPRINT, 13));
        assertNull(feed.match("dev.example.other", FINGERPRINT, 1));
        assertNull(feed.match("dev.example.bad", FINGERPRINT.replace('0', '1'), 1));
    }

    @Test
    public void acceptsWarningSeverity() throws Exception {
        PluginRevocationFeed feed = RepositoryRevocationParser.parse(
                VALID.replace("\"critical\"", "\"warning\"")
        );
        assertEquals(PluginRevocation.Severity.WARNING, feed.entries().get(0).severity());
    }

    @Test
    public void rejectsUnknownRootField() {
        assertCode(VALID.replace("\"entries\":[", "\"extra\":1,\"entries\":["));
    }

    @Test
    public void rejectsUnknownEntryField() {
        assertCode(VALID.replace("\"severity\":\"critical\"", "\"severity\":\"critical\",\"extra\":1"));
    }

    @Test
    public void rejectsDuplicateId() {
        assertCode(VALID.replace(
                "\"entries\":[" + ENTRY + "]",
                "\"entries\":[" + ENTRY + "," + ENTRY + "]"
        ));
    }

    @Test
    public void rejectsDuplicateKeys() {
        assertCode(VALID.replace(
                "\"format\":\"ngp-revocations\",",
                "\"format\":\"ngp-revocations\",\"format\":\"ngp-revocations\","
        ));
    }

    @Test
    public void rejectsInvalidSeverity() {
        assertCode(VALID.replace("\"critical\"", "\"info\""));
    }

    @Test
    public void rejectsInvalidFingerprint() {
        assertCode(VALID.replace(FINGERPRINT, FINGERPRINT.toUpperCase(java.util.Locale.US)));
        assertCode(VALID.replace(FINGERPRINT, FINGERPRINT.substring(0, 32)));
        assertCode(VALID.replace(FINGERPRINT, FINGERPRINT.replace("0", ":")));
    }

    @Test
    public void rejectsInvalidVersionCode() {
        assertCode(VALID.replace("\"maxVersionCode\":12", "\"maxVersionCode\":0"));
        assertCode(VALID.replace("\"maxVersionCode\":12", "\"maxVersionCode\":2.5"));
        assertCode(VALID.replace("\"maxVersionCode\":12", "\"maxVersionCode\":true"));
    }

    @Test
    public void rejectsEmptyReason() {
        assertCode(VALID.replace("\"reason\":\"malware\"", "\"reason\":\"\""));
    }

    @Test
    public void rejectsWrongFormat() {
        assertCode(VALID.replace("ngp-revocations", "ngp-index"));
    }

    @Test
    public void rejectsWrongFormatVersion() {
        assertCode(VALID.replace("\"formatVersion\":1", "\"formatVersion\":2"));
    }

    @Test
    public void rejectsInvalidIssuedAt() {
        assertCode(VALID.replace("2026-12-02T00:00:00Z", "yesterday"));
        assertCode(VALID.replace("2026-12-02T00:00:00Z", "2026-12-02"));
        assertCode(VALID.replace("2026-12-02T00:00:00Z", repeat('1', 65)));
    }

    @Test
    public void rejectsTrailingData() {
        assertCode(VALID + "{}");
    }

    @Test
    public void rejectsTooManyEntries() {
        StringBuilder entries = new StringBuilder();
        for (int index = 0; index <= RepositoryRevocationParser.MAX_ENTRIES; index++) {
            if (index > 0) {
                entries.append(',');
            }
            entries.append(entry("dev.example.bad" + index));
        }
        assertCode(VALID.replace("\"entries\":[" + ENTRY + "]", "\"entries\":[" + entries + "]"));
    }

    @Test
    public void rejectsDeeplyNestedJson() {
        StringBuilder nested = new StringBuilder("{\"format\":\"ngp-revocations\",\"deep\":");
        for (int index = 0; index < 40; index++) {
            nested.append('[');
        }
        for (int index = 0; index < 40; index++) {
            nested.append(']');
        }
        nested.append('}');
        assertCode(nested.toString());
    }

    @Test
    public void rejectsOversizedString() {
        assertCode(VALID.replace(
                "\"reason\":\"malware\"",
                "\"reason\":\"" + repeat('a', 70 * 1024) + "\""
        ));
    }

    @Test
    public void rejectsOversizedReason() {
        assertCode(VALID.replace(
                "\"reason\":\"malware\"",
                "\"reason\":\"" + repeat('a', 513) + "\""
        ));
    }

    @Test
    public void rejectsOversizedFingerprint() {
        assertCode(VALID.replace(FINGERPRINT, FINGERPRINT + "ab"));
    }

    private static String entry(String id) {
        return "{"
                + "\"id\":\"" + id + "\","
                + "\"fingerprint\":\"" + FINGERPRINT + "\","
                + "\"maxVersionCode\":12,"
                + "\"reason\":\"malware\","
                + "\"severity\":\"critical\""
                + "}";
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }

    private void assertCode(String json) {
        try {
            RepositoryRevocationParser.parse(json);
            fail("Expected RepositoryException");
        } catch (RepositoryException exception) {
            assertEquals(RepositoryException.E_FORMAT, exception.code());
        }
    }
}
