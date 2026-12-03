package dev.nextgram.plugin.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Locale;

public class RepositoryIndexParserTest {

    private static final String SHA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String COMMIT = "0123456789abcdef0123456789abcdef01234567";

    private static final String VALID = "{"
            + "\"format\":\"ngp-index\","
            + "\"formatVersion\":1,"
            + "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\","
            + "\"generatedAt\":\"2026-12-03T12:00:00Z\","
            + "\"commit\":\"" + COMMIT + "\","
            + "\"plugins\":[{"
            + "\"id\":\"dev.example.hello\","
            + "\"name\":\"Hello NextGram\","
            + "\"summary\":\"A minimal example plugin.\","
            + "\"category\":\"examples\","
            + "\"tags\":[\"sample\",\"settings\"],"
            + "\"license\":\"GPL-3.0\","
            + "\"source\":\"https://github.com/gitwelk/nextgram-plugins/tree/main/plugins/dev.example.hello\","
            + "\"homepage\":\"https://nextgram.dev/plugins/hello\","
            + "\"authors\":[{\"name\":\"NextGram\",\"url\":\"https://github.com/gitwelk\"}],"
            + "\"iconUrl\":\"https://raw.githubusercontent.com/gitwelk/nextgram-plugins/main/plugins/dev.example.hello/icon.png\","
            + "\"coverUrl\":\"https://raw.githubusercontent.com/gitwelk/nextgram-plugins/main/plugins/dev.example.hello/cover.webp\","
            + "\"accent\":\"#9D6BFF\","
            + "\"latest\":{"
            + "\"version\":\"1.1.0\","
            + "\"versionCode\":2,"
            + "\"api\":1,"
            + "\"minHost\":\">=13.4.0\","
            + "\"downloadUrl\":\"https://github.com/gitwelk/nextgram-plugins/releases/download/hello/hello.ngp\","
            + "\"sha256\":\"" + SHA + "\","
            + "\"size\":48213,"
            + "\"signatureFingerprint\":\"" + SHA + "\","
            + "\"publishedAt\":\"2026-12-03T11:00:00Z\","
            + "\"changelog\":\"Initial release\","
            + "\"verified\":true"
            + "},"
            + "\"versions\":[{"
            + "\"version\":\"1.0.0\","
            + "\"versionCode\":1,"
            + "\"api\":1,"
            + "\"downloadUrl\":\"https://github.com/gitwelk/nextgram-plugins/releases/download/hello/hello-1.0.0.ngp\","
            + "\"sha256\":\"" + SHA + "\","
            + "\"size\":48213,"
            + "\"signatureFingerprint\":\"" + SHA + "\","
            + "\"publishedAt\":\"2026-12-02T11:00:00Z\","
            + "\"verified\":false"
            + "}]"
            + "}]"
            + "}";

    @Test
    public void parsesValidIndex() throws Exception {
        RepositoryIndex index = RepositoryIndexParser.parse(VALID);
        assertEquals("ngp-index", index.format());
        assertEquals(1, index.formatVersion());
        assertEquals("https://github.com/gitwelk/nextgram-plugins", index.repository());
        assertEquals("2026-12-03T12:00:00Z", index.generatedAt());
        assertEquals(COMMIT, index.commit());
        assertEquals(1, index.entries().size());

        RepositoryEntry entry = index.entries().get(0);
        assertEquals("dev.example.hello", entry.id());
        assertEquals("Hello NextGram", entry.name());
        assertEquals("examples", entry.category());
        assertEquals(2, entry.tags().size());
        assertEquals("NextGram", entry.authors().get(0).name());
        assertEquals("#9D6BFF", entry.accent());
        assertEquals("1.1.0", entry.latest().version());
        assertEquals(2, entry.latest().versionCode());
        assertTrue(entry.latest().verified());
        assertEquals(1, entry.versions().size());
        assertFalse(entry.versions().get(0).verified());
    }

    @Test
    public void rejectsDuplicateKeys() {
        String json = VALID.replace(
                "\"format\":\"ngp-index\",",
                "\"format\":\"ngp-index\",\"format\":\"ngp-index\","
        );
        assertCode(RepositoryException.E_FORMAT, json);
    }

    @Test
    public void rejectsUnknownRootField() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"plugins\":[",
                "\"extra\":true,\"plugins\":["
        ));
    }

    @Test
    public void rejectsUnknownEntryField() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"summary\":\"A minimal example plugin.\",",
                "\"summary\":\"A minimal example plugin.\",\"unknown\":1,"
        ));
    }

    @Test
    public void rejectsTrailingData() {
        assertCode(RepositoryException.E_FORMAT, VALID + "{}");
    }

    @Test
    public void rejectsWrongFormat() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("ngp-index", "other-index"));
    }

    @Test
    public void rejectsWrongFormatVersion() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("\"formatVersion\":1", "\"formatVersion\":2"));
    }

    @Test
    public void rejectsInsecureRepositoryUrl() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\"",
                "\"repository\":\"http://github.com/gitwelk/nextgram-plugins\""
        ));
    }

    @Test
    public void rejectsUppercaseSha256() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"sha256\":\"" + SHA + "\"",
                "\"sha256\":\"" + SHA.toUpperCase(Locale.US) + "\""
        ));
    }

    @Test
    public void rejectsZeroSize() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("\"size\":48213", "\"size\":0"));
    }

    @Test
    public void rejectsOversizedArtifact() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("\"size\":48213", "\"size\":67108865"));
    }

    @Test
    public void rejectsNonIntegerVersionCode() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("\"versionCode\":2", "\"versionCode\":2.5"));
    }

    @Test
    public void rejectsInvalidPluginId() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"id\":\"dev.example.hello\"",
                "\"id\":\"BadID\""
        ));
    }

    @Test
    public void rejectsLatestBelowOlderVersion() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace("\"versionCode\":1", "\"versionCode\":3"));
    }

    @Test
    public void rejectsTooManyPlugins() {
        assertCode(RepositoryException.E_FORMAT, indexWithPlugins(RepositoryIndexParser.MAX_ENTRIES + 1));
    }

    @Test
    public void rejectsDeeplyNestedJson() {
        StringBuilder nested = new StringBuilder("{\"format\":\"ngp-index\",\"deep\":");
        for (int index = 0; index < 40; index++) {
            nested.append('[');
        }
        for (int index = 0; index < 40; index++) {
            nested.append(']');
        }
        nested.append('}');
        assertCode(RepositoryException.E_FORMAT, nested.toString());
    }

    @Test
    public void rejectsOversizedString() {
        String oversized = "https://" + repeat('a', 70 * 1024);
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\"",
                "\"repository\":\"" + oversized + "\""
        ));
    }

    @Test
    public void rejectsOversizedUrl() {
        String oversized = "https://example.com/" + repeat('a', 4096);
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\"",
                "\"repository\":\"" + oversized + "\""
        ));
    }

    @Test
    public void rejectsInvalidGeneratedAt() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"generatedAt\":\"2026-12-03T12:00:00Z\"",
                "\"generatedAt\":\"2026-12-03\""
        ));
    }

    @Test
    public void rejectsInvalidPublishedAt() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"publishedAt\":\"2026-12-03T11:00:00Z\"",
                "\"publishedAt\":\"not-a-date\""
        ));
    }

    @Test
    public void rejectsInvalidSignatureFingerprint() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"signatureFingerprint\":\"" + SHA + "\"",
                "\"signatureFingerprint\":\"" + SHA.replace("0", "g") + "\""
        ));
    }

    @Test
    public void rejectsTooManyVersions() {
        StringBuilder versions = new StringBuilder();
        for (int index = 0; index <= RepositoryIndexParser.MAX_VERSIONS; index++) {
            if (index > 0) {
                versions.append(',');
            }
            versions.append(release(index + 2));
        }
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"versions\":[{"
                        + "\"version\":\"1.0.0\","
                        + "\"versionCode\":1,"
                        + "\"api\":1,"
                        + "\"downloadUrl\":\"https://github.com/gitwelk/nextgram-plugins/releases/download/hello/hello-1.0.0.ngp\","
                        + "\"sha256\":\"" + SHA + "\","
                        + "\"size\":48213,"
                        + "\"signatureFingerprint\":\"" + SHA + "\","
                        + "\"publishedAt\":\"2026-12-02T11:00:00Z\","
                        + "\"verified\":false"
                        + "}]",
                "\"versions\":[" + versions + "]"
        ));
    }

    @Test
    public void rejectsTooManyTags() {
        String tags = "\"tags\":[" + tags(11) + "]";
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"tags\":[\"sample\",\"settings\"]",
                tags
        ));
    }

    @Test
    public void rejectsDuplicateTags() {
        assertCode(RepositoryException.E_FORMAT, VALID.replace(
                "\"tags\":[\"sample\",\"settings\"]",
                "\"tags\":[\"sample\",\"sample\"]"
        ));
    }

    private static String indexWithPlugins(int count) {
        StringBuilder plugins = new StringBuilder();
        for (int index = 0; index < count; index++) {
            if (index > 0) {
                plugins.append(',');
            }
            plugins.append(entry("dev.example.plugin" + index));
        }
        return "{"
                + "\"format\":\"ngp-index\","
                + "\"formatVersion\":1,"
                + "\"repository\":\"https://github.com/gitwelk/nextgram-plugins\","
                + "\"generatedAt\":\"2026-12-03T12:00:00Z\","
                + "\"commit\":\"" + COMMIT + "\","
                + "\"plugins\":[" + plugins + "]"
                + "}";
    }

    private static String entry(String id) {
        return "{"
                + "\"id\":\"" + id + "\","
                + "\"name\":\"Plugin\","
                + "\"summary\":\"Summary\","
                + "\"category\":\"examples\","
                + "\"license\":\"MIT\","
                + "\"source\":\"https://example.com/source\","
                + "\"authors\":[{\"name\":\"Author\"}],"
                + "\"iconUrl\":\"https://example.com/icon.png\","
                + "\"latest\":" + release(1)
                + "}";
    }

    private static String release(int versionCode) {
        return "{"
                + "\"version\":\"1.0.0\","
                + "\"versionCode\":" + versionCode + ","
                + "\"api\":1,"
                + "\"downloadUrl\":\"https://example.com/plugin.ngp\","
                + "\"sha256\":\"" + SHA + "\","
                + "\"size\":48213,"
                + "\"signatureFingerprint\":\"" + SHA + "\","
                + "\"publishedAt\":\"2026-12-02T11:00:00Z\","
                + "\"verified\":false"
                + "}";
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }

    private static String tags(int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append('"').append("tag-").append(i).append('"');
        }
        return builder.toString();
    }

    private void assertCode(String code, String json) {
        try {
            RepositoryIndexParser.parse(json);
            fail("Expected RepositoryException " + code);
        } catch (RepositoryException exception) {
            assertEquals(code, exception.code());
        }
    }
}
