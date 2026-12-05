package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginKind;

public class PluginInstallerTest {

    private static final byte[] DEX = "dex\n035\0".getBytes(StandardCharsets.US_ASCII);

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private File pluginsRoot;
    private PluginInstaller installer;
    private PluginRegistry registry;

    @Before
    public void setUp() throws Exception {
        pluginsRoot = temporaryFolder.newFolder("plugins");
        File data = temporaryFolder.newFolder("data");
        registry = new PluginRegistry(new File(pluginsRoot, "index.json"));
        installer = new PluginInstaller(pluginsRoot, data, registry, new NgpVerifier(), 36);
    }

    @Test
    public void installsAndUninstallsSignedPackage() throws Exception {
        VerifiedPackage verified = previewSigned();
        InstalledPlugin installed = installer.install(verified, new InstallRequest(grants(), "test", false));

        assertEquals("dev.example.hello", installed.id());
        assertTrue(installed.enabled());
        assertFalse(installed.unsigned());
        assertTrue(installed.pendingRestart());
        assertNotNull(registry.get("dev.example.hello"));
        assertTrue(new File(installed.payloadPath(), "android/dex/classes.dex").exists());
        assertFalse(new File(installed.payloadPath(), "android/dex/classes.dex").canWrite());

        installer.uninstall("dev.example.hello", false);
        assertFalse(registry.contains("dev.example.hello"));
        assertFalse(new File(installed.payloadPath()).exists());
    }

    @Test
    public void keepsDataWhenRequested() throws Exception {
        VerifiedPackage verified = previewSigned();
        InstalledPlugin installed = installer.install(verified, new InstallRequest(grants(), "test", false));
        File dataDir = new File(temporaryFolder.getRoot(), "data/dev.example.hello");
        assertTrue(dataDir.mkdirs() || dataDir.exists());

        installer.uninstall("dev.example.hello", true);
        assertFalse(new File(installed.payloadPath()).exists());
        assertTrue(dataDir.exists());
    }

    @Test
    public void rejectsPackageChangedAfterPreview() throws Exception {
        File packageFile = copyResource("/ngp/hello.ngp");
        VerifiedPackage verified = installer.preview(
                packageFile, new NgpVerifier.VerifyOptions(false, "13.4.0"));
        try (FileOutputStream output = new FileOutputStream(packageFile)) {
            output.write(DEX);
        }
        try {
            installer.install(verified, new InstallRequest(grants(), "test", false));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_SIGNATURE", exception.code());
        }
        assertFalse(registry.contains("dev.example.hello"));
    }

    @Test
    public void rejectsSameVersionCode() throws Exception {
        VerifiedPackage verified = previewSigned();
        installer.install(verified, new InstallRequest(grants(), "test", false));
        try {
            installer.install(previewSigned(), new InstallRequest(grants(), "test", false));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_DOWNGRADE", exception.code());
        }
    }

    @Test
    public void allowsSameVersionCodeFromDevInboxInDeveloperMode() throws Exception {
        String id = "dev.example.devinbox";
        File first = writePackage(id, 1, "1.0.0", "script");
        installer.install(
                installer.preview(first, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                new InstallRequest(new LinkedHashSet<>(), "dev-inbox", true)
        );

        File second = writePackage(id, 1, "1.0.0", "script", "-changed");
        InstalledPlugin installed = installer.install(
                installer.preview(second, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                new InstallRequest(new LinkedHashSet<>(), "dev-inbox", true)
        );

        assertEquals(1, installed.versionCode());
        assertEquals("dev-inbox", installed.source());
    }

    @Test
    public void rejectsDifferentContentAtSameVersionCodeOutsideDevInbox() throws Exception {
        String id = "dev.example.sameversion";
        File first = writePackage(id, 1, "1.0.0", "script");
        installer.install(
                installer.preview(first, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                new InstallRequest(new LinkedHashSet<>(), "test", true)
        );

        File second = writePackage(id, 1, "1.0.0", "script", "-changed");
        try {
            installer.install(
                    installer.preview(second, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                    new InstallRequest(new LinkedHashSet<>(), "test", true)
            );
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_DOWNGRADE", exception.code());
        }
    }

    @Test
    public void rejectsKeyChangeOnUpdate() throws Exception {
        installer.install(previewSigned(), new InstallRequest(grants(), "test", false));
        VerifiedPackage unsigned = installer.preview(
                copyResource("/ngp/hello-unsigned.ngp"),
                new NgpVerifier.VerifyOptions(true, "13.4.0")
        );
        try {
            installer.install(unsigned, new InstallRequest(grants(), "test", true));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_KEY_MISMATCH", exception.code());
        }
    }

    @Test
    public void requiresExplicitDangerousPermissions() throws Exception {
        VerifiedPackage verified = previewSigned();
        Set<String> grants = new LinkedHashSet<>();
        grants.add(Permissions.UI_CHAT);
        try {
            installer.install(verified, new InstallRequest(grants, "test", false));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PERMISSION", exception.code());
        }
    }

    @Test
    public void installsUnsignedPackageInDeveloperMode() throws Exception {
        VerifiedPackage verified = installer.preview(
                copyResource("/ngp/hello-unsigned.ngp"),
                new NgpVerifier.VerifyOptions(true, "13.4.0")
        );
        InstalledPlugin installed = installer.install(verified, new InstallRequest(grants(), "test", true));
        assertTrue(installed.unsigned());
        assertTrue(installed.developer());
    }

    @Test
    public void rejectsReplacingBuiltInPlugin() throws Exception {
        registerBuiltIn("dev.example.hello", false);
        try {
            installer.install(previewSigned(), new InstallRequest(grants(), "test", false));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PERMISSION", exception.code());
        }
    }

    @Test
    public void rejectsUninstallingBuiltInPlugin() throws Exception {
        registerBuiltIn("dev.example.builtin", false);
        try {
            installer.uninstall("dev.example.builtin", false);
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PERMISSION", exception.code());
        }
        assertTrue(registry.contains("dev.example.builtin"));
    }

    @Test
    public void locksCoreBuiltInPlugin() throws Exception {
        registerBuiltIn("dev.example.core", true);
        try {
            installer.setEnabled("dev.example.core", false);
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PERMISSION", exception.code());
        }
        assertTrue(registry.get("dev.example.core").enabled());
    }

    @Test
    public void locksBuiltInPermissions() throws Exception {
        registerBuiltIn("dev.example.builtin", false);
        try {
            installer.updateGrants("dev.example.builtin", new LinkedHashSet<>());
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_PERMISSION", exception.code());
        }
    }

    @Test
    public void builtInToggleDoesNotRequireRestart() throws Exception {
        registerBuiltIn("dev.example.builtin", false);

        InstalledPlugin disabled = installer.setEnabled("dev.example.builtin", false);
        assertFalse(disabled.enabled());
        assertFalse(disabled.pendingRestart());

        InstalledPlugin enabled = installer.setEnabled("dev.example.builtin", true);
        assertTrue(enabled.enabled());
        assertFalse(enabled.pendingRestart());
    }

    @Test
    public void installsScriptPackageWithoutRestart() throws Exception {
        File packageFile = writePackage("dev.example.script", 1, "1.0.0", "script");
        VerifiedPackage verified = installer.preview(
                packageFile,
                new NgpVerifier.VerifyOptions(true, "13.4.0")
        );
        InstalledPlugin installed = installer.install(
                verified, new InstallRequest(new LinkedHashSet<>(), "test", true));
        assertEquals(PluginKind.SCRIPT, installed.kind());
        assertFalse(installed.pendingRestart());
    }

    @Test
    public void installsHybridPackageWithRestart() throws Exception {
        File packageFile = writePackage("dev.example.hybrid", 1, "1.0.0", "hybrid");
        VerifiedPackage verified = installer.preview(
                packageFile,
                new NgpVerifier.VerifyOptions(true, "13.4.0")
        );
        InstalledPlugin installed = installer.install(
                verified, new InstallRequest(new LinkedHashSet<>(), "test", true));
        assertEquals(PluginKind.HYBRID, installed.kind());
        assertTrue(installed.pendingRestart());
        assertTrue(new File(installed.payloadPath(), "script/main.js").exists());
        assertTrue(new File(installed.payloadPath(), "android/dex/classes.dex").exists());
        assertEquals(java.util.Collections.singletonList("applyPatch"), installed.nativeMethods());
    }

    @Test
    public void enableMarksCodePluginPendingUntilLoadedAndDisableClearsIt() throws Exception {
        File packageFile = writePackage("dev.example.code", 1, "1.0.0", "code");
        VerifiedPackage verified = installer.preview(
                packageFile,
                new NgpVerifier.VerifyOptions(true, "13.4.0")
        );
        InstalledPlugin installed = installer.install(
                verified, new InstallRequest(new LinkedHashSet<>(), "test", true));
        assertTrue(installed.pendingRestart());

        InstalledPlugin disabled = installer.setEnabled(installed.id(), false);
        assertFalse(disabled.pendingRestart());

        InstalledPlugin enabled = installer.setEnabled(installed.id(), true);
        assertTrue(enabled.pendingRestart());
    }

    @Test
    public void rejectsScriptAndHybridInstallOnApi25() throws Exception {
        File data = new File(temporaryFolder.getRoot(), "legacy-data");
        PluginInstaller legacy = new PluginInstaller(
                pluginsRoot, data, registry, new NgpVerifier(), 25);
        File script = writePackage("dev.example.legacy.script", 1, "1.0.0", "script");
        try {
            legacy.preview(script, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSUPPORTED_API", exception.code());
        }
        File hybrid = writePackage("dev.example.legacy.hybrid", 1, "1.0.0", "hybrid");
        try {
            legacy.preview(hybrid, new NgpVerifier.VerifyOptions(true, "13.4.0"));
            fail("Expected PluginFormatException");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSUPPORTED_API", exception.code());
        }
    }

    @Test
    public void acceptsCodeInstallOnApi25() throws Exception {
        File data = new File(temporaryFolder.getRoot(), "legacy-code-data");
        PluginInstaller legacy = new PluginInstaller(
                pluginsRoot, data, registry, new NgpVerifier(), 25);
        File code = writePackage("dev.example.legacy.code", 1, "1.0.0", "code");
        VerifiedPackage verified = legacy.preview(
                code, new NgpVerifier.VerifyOptions(true, "13.4.0"));
        InstalledPlugin installed = legacy.install(
                verified, new InstallRequest(new LinkedHashSet<>(), "test", true));
        assertEquals(PluginKind.CODE, installed.kind());
    }

    @Test
    public void failedUpdateKeepsPreviousVersionInstalledAndEnabled() throws Exception {
        File first = writePackage("dev.example.update", 1, "1.0.0", "code");
        installer.install(
                installer.preview(first, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                new InstallRequest(new LinkedHashSet<>(), "test", true)
        );
        File second = writePackage("dev.example.update", 2, "1.1.0", "code");

        File index = new File(pluginsRoot, "index.json");
        index.delete();
        index.mkdirs();
        new File(index, "block").createNewFile();

        try {
            installer.install(
                    installer.preview(second, new NgpVerifier.VerifyOptions(true, "13.4.0")),
                    new InstallRequest(new LinkedHashSet<>(), "test", true)
            );
            fail("Expected IOException");
        } catch (java.io.IOException expected) {
        }

        InstalledPlugin installed = registry.get("dev.example.update");
        assertNotNull(installed);
        assertEquals(1, installed.versionCode());
        assertTrue(installed.enabled());
        assertTrue(new File(installed.payloadPath(), "android/dex/classes.dex").exists());
        assertFalse(new File(pluginsRoot, "dev.example.update/2").exists());
    }

    @Test
    public void recordsFailureKindAndResetsItOnEnable() throws Exception {
        InstalledPlugin installed = installer.install(
                previewSigned(), new InstallRequest(grants(), "test", false));

        installer.recordCrash(installed.id(), "boom", PluginFailure.Kind.FATAL);

        InstalledPlugin crashed = registry.get(installed.id());
        assertEquals(1, crashed.crashCount());
        assertEquals("fatal", crashed.lastFailureKind());
        assertEquals("boom", crashed.lastError());

        installer.setEnabled(installed.id(), false);
        installer.setEnabled(installed.id(), true);

        InstalledPlugin enabled = registry.get(installed.id());
        assertEquals(0, enabled.crashCount());
        assertNull(enabled.lastFailureKind());
        assertNull(enabled.lastError());
    }

    private InstalledPlugin registerBuiltIn(String id, boolean core) {
        InstalledPlugin plugin = new InstalledPlugin();
        plugin.id = id;
        plugin.name = "Built-in";
        plugin.version = "1.0.0";
        plugin.versionCode = 1;
        plugin.kind = "code";
        plugin.api = 1;
        plugin.enabled = true;
        plugin.builtIn = true;
        plugin.core = core;
        plugin.permissions = new LinkedHashSet<>();
        plugin.granted = new LinkedHashSet<>();
        registry.put(plugin);
        return plugin;
    }

    private VerifiedPackage previewSigned() throws Exception {
        return installer.preview(copyResource("/ngp/hello.ngp"),
                new NgpVerifier.VerifyOptions(false, "13.4.0"));
    }

    private static Set<String> grants() {
        Set<String> grants = new LinkedHashSet<>();
        grants.add(Permissions.UI_SETTINGS);
        grants.add(Permissions.UI_CHAT);
        grants.add(Permissions.MESSAGES_READ);
        return grants;
    }

    private File writePackage(String id, int versionCode, String version, String kind) throws Exception {
        return writePackage(id, versionCode, version, kind, "");
    }

    private File writePackage(
            String id,
            int versionCode,
            String version,
            String kind,
            String descriptionSuffix
    ) throws Exception {
        File packageFile = new File(temporaryFolder.getRoot(), id + "-" + versionCode + ".ngp");
        String manifest = "{"
                + "\"format\":\"ngp\","
                + "\"formatVersion\":1,"
                + "\"id\":\"" + id + "\","
                + "\"name\":\"Test\","
                + "\"version\":\"" + version + "\","
                + "\"versionCode\":" + versionCode + ","
                + "\"kind\":\"" + kind + "\","
                + "\"api\":1,"
                + "\"minHost\":\">=13.4.0\","
                + "\"platforms\":[\"android\"],"
                + (kind.equals("code") || kind.equals("hybrid")
                        ? "\"entrypoints\":{\"android\":\"" + id + ".Plugin\"}," : "")
                + (kind.equals("script") || kind.equals("hybrid")
                        ? "\"script\":\"script/main.js\"," : "")
                + (kind.equals("hybrid")
                        ? "\"nativeMethods\":[\"applyPatch\"]," : "")
                + "\"description\":\"Test plugin" + descriptionSuffix + "\","
                + "\"author\":{\"name\":\"Example\"},"
                + "\"license\":\"MIT\","
                + "\"icon\":\"assets/icon.png\","
                + "\"permissions\":[]"
                + "}";
        try (ZipOutputStream output = new ZipOutputStream(new FileOutputStream(packageFile))) {
            entry(output, "plugin.json", manifest.getBytes(StandardCharsets.UTF_8));
            if (kind.equals("code") || kind.equals("hybrid")) {
                entry(output, "android/dex/classes.dex", DEX);
            }
            if (kind.equals("script") || kind.equals("hybrid")) {
                entry(output, "script/main.js", "globalThis.__ngp_plugin__ = {};".getBytes(StandardCharsets.UTF_8));
            }
            entry(output, "assets/icon.png", pngIcon());
        }
        return packageFile;
    }

    private static void entry(ZipOutputStream output, String name, byte[] content) throws Exception {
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

    private File copyResource(String name) throws Exception {
        File target = new File(temporaryFolder.getRoot(), name.substring(name.lastIndexOf('/') + 1));
        try (InputStream input = PluginInstallerTest.class.getResourceAsStream(name);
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
