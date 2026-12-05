package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;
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
    public void rejectsThemeKindWithMigrationHint() {
        String json = VALID.replace("\"kind\":\"code\"", "\"kind\":\"theme\"");
        try {
            PluginManifest.parse(json, entries(), "13.4.0");
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSUPPORTED_KIND", exception.code());
            assertEquals(
                    "Theme packages are no longer supported. Ship a code plugin with the ui.appearance permission.",
                    exception.getMessage()
            );
        }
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

    @Test
    public void rejectsDeeplyNestedJson() {
        StringBuilder nested = new StringBuilder("{\"format\":\"ngp\",\"deep\":");
        for (int index = 0; index < 40; index++) {
            nested.append('[');
        }
        for (int index = 0; index < 40; index++) {
            nested.append(']');
        }
        nested.append('}');
        assertCode("E_MANIFEST", nested.toString());
    }

    @Test
    public void rejectsOversizedUrl() {
        String oversized = "https://example.com/" + repeat('a', 4096);
        assertCode("E_MANIFEST", VALID.replace(
                "\"license\"",
                "\"homepage\":\"" + oversized + "\",\"license\""
        ));
    }

    @Test
    public void rejectsOversizedString() {
        String oversized = repeat('a', 70 * 1024);
        assertCode("E_MANIFEST", VALID.replace(
                "\"license\":\"MIT\"",
                "\"license\":\"" + oversized + "\""
        ));
    }

    @Test
    public void rejectsOversizedVersion() {
        assertCode("E_MANIFEST", VALID.replace("\"1.2.3\"", "\"1.2.3-" + repeat('a', 130) + "\""));
    }

    @Test
    public void rejectsOversizedArray() {
        StringBuilder conflicts = new StringBuilder();
        for (int index = 0; index <= 10000; index++) {
            if (index > 0) {
                conflicts.append(',');
            }
            conflicts.append("\"dev.example.other\"");
        }
        assertCode("E_MANIFEST", VALID.replace(
                "\"license\":\"MIT\"",
                "\"conflicts\":[" + conflicts + "],\"license\":\"MIT\""
        ));
    }

    @Test
    public void acceptsJavaAliasAsCodeKind() throws Exception {
        String json = VALID.replace("\"kind\":\"code\"", "\"kind\":\"java\"");
        PluginManifest manifest = PluginManifest.parse(json, entries(), "13.4.0");
        assertEquals(PluginKind.CODE, manifest.kind());
    }

    @Test
    public void acceptsTypeScriptPackage() throws Exception {
        Set<String> entries = entries();
        entries.add("script/main.js");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"ts\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\","
                                + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},");
        entries.remove("android/dex/classes.dex");
        PluginManifest manifest = PluginManifest.parse(json, entries, "13.4.0");
        assertEquals(PluginKind.SCRIPT, manifest.kind());
        assertEquals("script/main.js", manifest.scriptPath());
    }

    @Test
    public void rejectsScriptPackageWithoutMinHost() throws Exception {
        Set<String> entries = entries();
        entries.add("script/main.js");
        entries.remove("android/dex/classes.dex");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"script\"")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\",");
        assertCode("E_UNSUPPORTED_API", json, entries);
    }

    @Test
    public void acceptsHybridPackage() throws Exception {
        Set<String> entries = entries();
        entries.add("script/main.js");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"hybrid\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace("\"license\"", "\"nativeMethods\":[\"applyPatch\"],\"license\"")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\","
                                + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},");
        PluginManifest manifest = PluginManifest.parse(json, entries, "13.4.0");
        assertEquals(PluginKind.HYBRID, manifest.kind());
        assertEquals("script/main.js", manifest.scriptPath());
        assertEquals("dev.example.hello.HelloPlugin", manifest.entryPoint());
        assertEquals(1, manifest.nativeMethods().size());
    }

    @Test
    public void rejectsHybridWithoutScriptPayload() throws Exception {
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"hybrid\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\","
                                + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},");
        assertCode("E_PAYLOAD", json);
    }

    @Test
    public void rejectsInvalidNativeMethodName() throws Exception {
        Set<String> entries = entries();
        entries.add("script/main.js");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"hybrid\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace("\"license\"", "\"nativeMethods\":[\"9bad\"],\"license\"")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\","
                                + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},");
        assertCode("E_MANIFEST", json, entries);
    }

    @Test
    public void rejectsNewPermissionWithoutMinHost() throws Exception {
        String json = VALID.replace(
                "\"permissions\":[\"ui.settings\",\"messages.read\"]",
                "\"permissions\":[\"ui.settings\",\"messages.read\",\"chats.admin\"]");
        assertCode("E_UNSUPPORTED_API", json);
    }

    @Test
    public void acceptsDeclaredResourceKinds() throws Exception {
        String json = VALID.replace(
                "\"license\"",
                "\"resources\":[\"font\",\"sound\",\"wallpaper\"],\"minHost\":\"13.4.0\",\"license\"");
        PluginManifest manifest = PluginManifest.parse(json, entries(), "13.4.0");
        assertEquals(3, manifest.resources().size());
    }

    @Test
    public void rejectsUnknownResourceKind() throws Exception {
        String json = VALID.replace("\"license\"", "\"resources\":[\"shaders\"],\"license\"");
        assertCode("E_MANIFEST", json);
    }

    @Test
    public void rejectsScriptInternalAccess() {
        Set<String> entries = entries();
        entries.add("script/main.js");
        entries.remove("android/dex/classes.dex");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"script\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\",")
                .replace(
                        "\"permissions\":[\"ui.settings\",\"messages.read\"]",
                        "\"permissions\":[\"ui.settings\",\"internal.access\"]");

        assertCode("E_PERMISSION", json, entries);
    }

    @Test
    public void acceptsHybridInternalAccess() throws Exception {
        Set<String> entries = entries();
        entries.add("script/main.js");
        String json = VALID
                .replace("\"kind\":\"code\"", "\"kind\":\"hybrid\"")
                .replace("\"platforms\":[\"android\"],", "\"platforms\":[\"android\"],\"minHost\":\">=13.4.0\",")
                .replace(
                        "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},",
                        "\"script\":\"script/main.js\","
                                + "\"entrypoints\":{\"android\":\"dev.example.hello.HelloPlugin\"},")
                .replace(
                        "\"permissions\":[\"ui.settings\",\"messages.read\"]",
                        "\"permissions\":[\"ui.settings\",\"internal.access\"]");

        PluginManifest manifest = PluginManifest.parse(json, entries, "13.4.0");
        assertTrue(manifest.permissions().contains(Permissions.INTERNAL_ACCESS));
    }

    @Test
    public void rejectsBlockedPermission() {
        String json = VALID.replace("\"ui.settings\"", "\"secret_chats\"");
        assertCode("E_PERMISSION", json);
    }

    @Test
    public void rejectsDuplicatePermission() {
        String json = VALID.replace(
                "\"permissions\":[\"ui.settings\",\"messages.read\"]",
                "\"permissions\":[\"ui.settings\",\"ui.settings\"]");
        assertCode("E_MANIFEST", json);
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }

    private void assertCode(String code, String json) {
        assertCode(code, json, entries());
    }

    private void assertCode(String code, String json, Set<String> entries) {
        try {
            PluginManifest.parse(json, entries, "13.4.0");
            fail("Expected PluginFormatException " + code);
        } catch (PluginFormatException exception) {
            assertEquals(code, exception.code());
        }
    }
}
