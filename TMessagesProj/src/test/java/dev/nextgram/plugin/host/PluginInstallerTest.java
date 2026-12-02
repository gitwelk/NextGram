package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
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
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public class PluginInstallerTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private PluginInstaller installer;
    private PluginRegistry registry;

    @Before
    public void setUp() throws Exception {
        File plugins = temporaryFolder.newFolder("plugins");
        File data = temporaryFolder.newFolder("data");
        registry = new PluginRegistry(new File(plugins, "index.json"));
        installer = new PluginInstaller(plugins, data, registry);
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
