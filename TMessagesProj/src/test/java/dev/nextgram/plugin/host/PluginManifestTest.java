package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.PluginKind;

public class PluginManifestTest {

    private static final String VALID = "{"
            + "\"format\":\"ngp\","
            + "\"formatVersion\":1,"
            + "\"id\":\"dev.example.hello\","
            + "\"name\":\"Hello NextGram\","
            + "\"version\":\"1.2.3\","
            + "\"versionCode\":12,"
            + "\"kind\":\"code\","
            + "\"api\":1,"
            + "\"platforms\":[\"android\"],"
            + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},"
            + "\"description\":\"A test plugin\","
            + "\"author\":{\"name\":\"Example\"},"
            + "\"license\":\"MIT\","
            + "\"icon\":\"assets/icon.png\","
            + "\"permissions\":[\"ui.settings\",\"messages.read\"]"
            + "}";

    private static Set<String> entries() {
        Set<String> entries = new LinkedHashSet<>();
        entries.add("plugin.json");
        entries.add("android/dex/classes.dex");
        entries.add("assets/icon.png");
        return entries;
    }

    @Test
    public void parsesValidManifest() throws Exception {
        PluginManifest manifest = PluginManifest.parse(VALID, entries(), "13.4.0");
        assertEquals("dev.example.hello", manifest.id());
        assertEquals("Hello NextGram", manifest.name());
        assertEquals("1.2.3", manifest.version());
        assertEquals(12, manifest.versionCode());
        assertEquals(PluginKind.CODE, manifest.kind());
        assertEquals("dev.example.hello.HelloPlugin", manifest.entryPoint());
        assertTrue(manifest.permissions().contains("ui.settings"));
        assertEquals(2, manifest.permissions().size());
        assertFalse(manifest.experimental());
    }

    @Test
    public void rejectsUnknownPermission() {
        String json = VALID.replace("\"ui.settings\"", "\"ui.unknown\"");
        assertCode("E_PERMISSION", json);
    }

    @Test
    public void rejectsReservedNamespace() {
        String json = VALID.replace("dev.example.hello", "app.nextgram.hello");
        assertCode("E_MANIFEST", json);
    }

    @Test
    public void rejectsUnsupportedHostVersion() {
        String json = VALID.replace("\"license\"", "\"minHost\":\">=99.0.0\",\"license\"");
        assertCode("E_UNSUPPORTED_API", json);
    }

    @Test
    public void rejectsMissingIconEntry() {
        Set<String> entries = entries();
        entries.remove("assets/icon.png");
        try {
            PluginManifest.parse(VALID, entries, null);
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PAYLOAD", exception.code());
        }
    }

    @Test
    public void rejectsMissingCodePayload() {
        Set<String> entries = entries();
        entries.remove("android/dex/classes.dex");
        try {
            PluginManifest.parse(VALID, entries, null);
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PAYLOAD", exception.code());
        }
    }

    @Test
    public void rejectsReservedEntryClass() {
        String json = VALID.replace("dev.example.hello.HelloPlugin", "org.telegram.messenger.HelloPlugin");
        assertCode("E_MANIFEST", json);
    }

    private void assertCode(String code, String json) {
        try {
            PluginManifest.parse(json, entries(), "13.4.0");
            fail("Expected PluginFormatException " + code);
        } catch (PluginFormatException exception) {
            assertEquals(code, exception.code());
        }
    }
}
