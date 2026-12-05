package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginReloadResultTest {

    @Test
    public void unknownPluginIsRejected() {
        assertEquals(
                PluginReloadResult.Status.UNKNOWN,
                PluginReloadResult.rejection(null, false, true, false)
        );
    }

    @Test
    public void builtInPluginIsRejected() {
        InstalledPlugin plugin = plugin();
        plugin.builtIn = true;

        assertEquals(
                PluginReloadResult.Status.BUILT_IN,
                PluginReloadResult.rejection(plugin, false, true, false)
        );
    }

    @Test
    public void disabledPluginIsRejected() {
        InstalledPlugin plugin = plugin();
        plugin.enabled = false;

        assertEquals(
                PluginReloadResult.Status.DISABLED,
                PluginReloadResult.rejection(plugin, false, true, false)
        );
    }

    @Test
    public void safeModeIsRejected() {
        assertEquals(
                PluginReloadResult.Status.SAFE_MODE,
                PluginReloadResult.rejection(plugin(), true, true, false)
        );
    }

    @Test
    public void disabledExternalCodeIsRejected() {
        assertEquals(
                PluginReloadResult.Status.EXTERNAL_CODE_DISABLED,
                PluginReloadResult.rejection(plugin(), false, false, false)
        );
    }

    @Test
    public void revokedPluginIsRejected() {
        assertEquals(
                PluginReloadResult.Status.REVOKED,
                PluginReloadResult.rejection(plugin(), false, true, true)
        );
    }

    @Test
    public void enabledExternalPluginIsAllowed() {
        assertNull(PluginReloadResult.rejection(plugin(), false, true, false));
    }

    @Test
    public void resultCarriesStatusAndDetail() {
        PluginReloadResult reloaded = PluginReloadResult.reloaded();
        assertTrue(reloaded.isReloaded());
        assertEquals(PluginReloadResult.Status.RELOADED, reloaded.status());
        assertNull(reloaded.detail());

        PluginReloadResult failed = PluginReloadResult.failed("boom");
        assertEquals(PluginReloadResult.Status.FAILED, failed.status());
        assertEquals("boom", failed.detail());
    }

    private static InstalledPlugin plugin() {
        InstalledPlugin plugin = new InstalledPlugin();
        plugin.id = "dev.test";
        plugin.enabled = true;
        return plugin;
    }
}
