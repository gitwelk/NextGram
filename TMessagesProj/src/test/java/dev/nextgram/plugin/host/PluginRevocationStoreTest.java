package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;

public class PluginRevocationStoreTest {

    private static final String ID = "dev.example.bad";
    private static final String FINGERPRINT =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String OTHER_FINGERPRINT =
            "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789";

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private File file;
    private PluginRevocationStore store;

    @Before
    public void setUp() throws Exception {
        file = new File(temporaryFolder.newFolder("plugins"), "revocations.json");
        store = new PluginRevocationStore(file);
    }

    @Test
    public void reportsCriticalRevocationWithinVersionRange() {
        store.apply(feed(12, PluginRevocation.Severity.CRITICAL, FINGERPRINT));

        PluginRevocationStatus status = store.status(plugin(12, FINGERPRINT));

        assertTrue(status.critical());
        assertFalse(status.canOverride());
        assertEquals("malware", status.revocation().reason());
        assertNull(store.status(plugin(13, FINGERPRINT)));
        assertNull(store.status(plugin(1, OTHER_FINGERPRINT)));
    }

    @Test
    public void persistsFeedAcrossReload() {
        store.apply(feed(12, PluginRevocation.Severity.CRITICAL, FINGERPRINT));

        PluginRevocationStore reloaded = new PluginRevocationStore(file);

        assertEquals(1, reloaded.feed().entries().size());
        assertTrue(reloaded.status(plugin(1, FINGERPRINT)).critical());
    }

    @Test
    public void warningCanBeOverriddenAndPersists() {
        store.apply(feed(12, PluginRevocation.Severity.WARNING, FINGERPRINT));
        PluginRevocationStatus status = store.status(plugin(1, FINGERPRINT));

        assertTrue(status.canOverride());
        assertTrue(store.override(plugin(1, FINGERPRINT)));

        PluginRevocationStore reloaded = new PluginRevocationStore(file);
        PluginRevocationStatus overridden = reloaded.status(plugin(1, FINGERPRINT));
        assertTrue(overridden.overridden());
        assertFalse(overridden.canOverride());
    }

    @Test
    public void criticalRevocationCannotBeOverridden() {
        store.apply(feed(12, PluginRevocation.Severity.CRITICAL, FINGERPRINT));
        assertFalse(store.override(plugin(1, FINGERPRINT)));
        assertFalse(store.status(plugin(1, FINGERPRINT)).canOverride());
    }

    @Test
    public void higherMaxVersionCodeInvalidatesOverride() {
        store.apply(feed(12, PluginRevocation.Severity.WARNING, FINGERPRINT));
        assertTrue(store.override(plugin(1, FINGERPRINT)));

        store.apply(feed(13, PluginRevocation.Severity.WARNING, FINGERPRINT));
        PluginRevocationStatus status = store.status(plugin(1, FINGERPRINT));

        assertTrue(status.canOverride());
        assertFalse(status.overridden());
    }

    @Test
    public void criticalRevocationWinsOverWarning() {
        store.apply(new PluginRevocationFeed(
                "2026-12-02T00:00:00Z",
                Arrays.asList(
                        new PluginRevocation(ID, FINGERPRINT, 12, "warning", PluginRevocation.Severity.WARNING),
                        new PluginRevocation(ID, FINGERPRINT, 12, "malware", PluginRevocation.Severity.CRITICAL)
                )
        ));

        PluginRevocationStatus status = store.status(plugin(1, FINGERPRINT));

        assertTrue(status.critical());
        assertEquals("malware", status.revocation().reason());
    }

    @Test
    public void builtInPluginsAreNotRevoked() {
        store.apply(feed(12, PluginRevocation.Severity.CRITICAL, FINGERPRINT));
        InstalledPlugin plugin = plugin(1, FINGERPRINT);
        plugin.builtIn = true;
        assertNull(store.status(plugin));
    }

    private static PluginRevocationFeed feed(
            int maxVersionCode,
            PluginRevocation.Severity severity,
            String fingerprint
    ) {
        return new PluginRevocationFeed(
                "2026-12-02T00:00:00Z",
                Arrays.asList(new PluginRevocation(ID, fingerprint, maxVersionCode, "malware", severity))
        );
    }

    private static InstalledPlugin plugin(int versionCode, String fingerprint) {
        InstalledPlugin plugin = new InstalledPlugin();
        plugin.id = ID;
        plugin.versionCode = versionCode;
        plugin.fingerprint = fingerprint;
        plugin.unsigned = false;
        plugin.permissions = new java.util.LinkedHashSet<>();
        plugin.granted = new java.util.LinkedHashSet<>();
        plugin.conflicts = new java.util.ArrayList<>();
        return plugin;
    }
}
