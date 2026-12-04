package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class NgpVerifierTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private final NgpVerifier verifier = new NgpVerifier();

    @Test
    public void verifiesSignedPackage() throws Exception {
        File packageFile = copyResource("/ngp/hello.ngp");
        VerifiedPackage verified = verifier.verify(packageFile, new NgpVerifier.VerifyOptions(false, "13.4.0"));
        assertFalse(verified.unsigned());
        assertEquals("dev.example.hello", verified.manifest().id());
        assertNotNull(verified.fingerprint());
        assertEquals(64, verified.fingerprint().length());
        assertNotNull(verified.icon());
        assertTrue(verified.icon().length > 0);
    }

    @Test
    public void rejectsUnsignedPackageOutsideDeveloperMode() throws Exception {
        File packageFile = copyResource("/ngp/hello-unsigned.ngp");
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(false, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSIGNED", exception.code());
        }
    }

    @Test
    public void acceptsUnsignedPackageInDeveloperMode() throws Exception {
        File packageFile = copyResource("/ngp/hello-unsigned.ngp");
        VerifiedPackage verified = verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
        assertTrue(verified.unsigned());
    }

    @Test
    public void rejectsUnsafeEntryPath() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "unsafe.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            write(output, "../escape.txt", "nope");
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSAFE_PATH", exception.code());
        }
    }

    @Test
    public void rejectsDirectoryEntries() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "directory.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            output.putNextEntry(new ZipEntry("android/"));
            output.closeEntry();
            write(output, "plugin.json", minimalManifest());
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSAFE_PATH", exception.code());
        }
    }

    @Test
    public void rejectsUnknownRootEntry() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "unknown.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            write(output, "lib/native.so", "nope");
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_FORMAT", exception.code());
        }
    }

    @Test
    public void rejectsThemeKindPackage() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "theme.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", themeManifest());
            write(output, "theme/theme.json", "{}");
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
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
    public void rejectsThemePayloadInCodePackage() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "theme-payload.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            write(output, "android/dex/classes.dex", "dex\n035\0");
            write(output, "assets/icon.png", pngIcon());
            write(output, "theme/theme.json", "{}");
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_FORMAT", exception.code());
        }
    }

    @Test
    public void verifiesTypeScriptPackage() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "script.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", scriptManifest("ts"));
            write(output, "script/main.js", "globalThis.__ngp_plugin__ = { onLoad() {} };");
            write(output, "assets/icon.png", pngIcon());
        }
        VerifiedPackage verified = verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
        assertEquals(dev.nextgram.plugin.v1.PluginKind.SCRIPT, verified.manifest().kind());
        assertEquals("script/main.js", verified.manifest().scriptPath());
    }

    @Test
    public void rejectsTypeScriptBundleWithUnbalancedSource() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "broken-script.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", scriptManifest("ts"));
            write(output, "script/main.js", "function broken( {");
            write(output, "assets/icon.png", pngIcon());
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_SCRIPT", exception.code());
        }
    }

    @Test
    public void usesInjectedScriptSyntaxChecker() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "checked-script.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", scriptManifest("ts"));
            write(output, "script/main.js", "globalThis.__ngp_plugin__ = {};");
            write(output, "assets/icon.png", pngIcon());
        }
        boolean[] called = {false};
        verifier.setScriptSyntaxChecker(source -> called[0] = true);
        verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
        assertTrue(called[0]);
    }

    @Test
    public void verifiesHybridPackageWithBothPayloads() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "hybrid.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", scriptManifest("hybrid"));
            write(output, "script/main.js", "globalThis.__ngp_plugin__ = {};");
            write(output, "android/dex/classes.dex", "dex\n035\0");
            write(output, "assets/icon.png", pngIcon());
        }
        VerifiedPackage verified = verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
        assertEquals(dev.nextgram.plugin.v1.PluginKind.HYBRID, verified.manifest().kind());
    }

    @Test
    public void rejectsCodePackageWithScriptPayload() throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), "code-script.ngp");
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            write(output, "plugin.json", minimalManifest());
            write(output, "android/dex/classes.dex", "dex\n035\0");
            write(output, "script/main.js", "globalThis.__ngp_plugin__ = {};");
            write(output, "assets/icon.png", pngIcon());
        }
        try {
            verifier.verify(packageFile, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PAYLOAD", exception.code());
        }
    }

    private static String scriptManifest(String kind) {
        return "{"
                + "\"format\":\"ngp\","
                + "\"formatVersion\":1,"
                + "\"id\":\"dev.example.script\","
                + "\"name\":\"Script\","
                + "\"version\":\"1.0.0\","
                + "\"versionCode\":1,"
                + "\"kind\":\"" + kind + "\","
                + "\"api\":1,"
                + "\"minHost\":\">=13.4.0\","
                + "\"platforms\":[\"android\"],"
                + "\"script\":\"script/main.js\","
                + "\"entrypoints\":{\"android\":\"dev.example.script.Native\"},"
                + "\"description\":\"Script plugin\","
                + "\"author\":{\"name\":\"Example\"},"
                + "\"license\":\"MIT\","
                + "\"icon\":\"assets/icon.png\","
                + "\"permissions\":[]"
                + "}";
    }

    private static void write(ZipOutputStream output, String name, String content) throws Exception {
        write(output, name, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(ZipOutputStream output, String name, byte[] content) throws Exception {
        output.putNextEntry(new ZipEntry(name));
        output.write(content);
        output.closeEntry();
    }

    private static byte[] pngIcon() {
        return new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a,
                0, 0, 0, 13, 'I', 'H', 'D', 'R',
                0, 0, 0, 1,
                0, 0, 0, 1
        };
    }

    private static String themeManifest() {
        return "{"
                + "\"format\":\"ngp\","
                + "\"formatVersion\":1,"
                + "\"id\":\"dev.example.theme\","
                + "\"name\":\"Theme\","
                + "\"version\":\"1.0.0\","
                + "\"versionCode\":1,"
                + "\"kind\":\"theme\","
                + "\"api\":1,"
                + "\"platforms\":[\"android\"],"
                + "\"description\":\"Theme package\","
                + "\"author\":{\"name\":\"Example\"},"
                + "\"license\":\"MIT\","
                + "\"icon\":\"assets/icon.png\","
                + "\"permissions\":[]"
                + "}";
    }

    private static String minimalManifest() {
        return "{"
                + "\"format\":\"ngp\","
                + "\"formatVersion\":1,"
                + "\"id\":\"dev.example.minimal\","
                + "\"name\":\"Minimal\","
                + "\"version\":\"1.0.0\","
                + "\"versionCode\":1,"
                + "\"kind\":\"code\","
                + "\"api\":1,"
                + "\"platforms\":[\"android\"],"
                + "\"entrypoints\":{\"android\":\"dev.example.minimal.Plugin\"},"
                + "\"description\":\"Minimal plugin\","
                + "\"author\":{\"name\":\"Example\"},"
                + "\"license\":\"MIT\","
                + "\"icon\":\"assets/icon.png\","
                + "\"permissions\":[]"
                + "}";
    }

    private File copyResource(String name) throws Exception {
        File target = new File(temporaryFolder.getRoot(), name.substring(name.lastIndexOf('/') + 1));
        try (InputStream input = NgpVerifierTest.class.getResourceAsStream(name);
             OutputStream output = new FileOutputStream(target)) {
            if (input == null) {
                throw new IllegalStateException("Missing test resource " + name);
            }
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return target;
    }
}
