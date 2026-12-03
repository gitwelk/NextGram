package dev.nextgram.plugin.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.util.Collections;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginManifest;

public class PluginUpdateCheckerTest {

    private static final String ID = "dev.example.hello";
    private static final String SHA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    private static final String HOST = "13.4.0";

    @Test
    public void offersHigherVersionWithMatchingKey() {
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry(release(2, PluginManifest.API_VERSION, ">=13.4.0", SHA)),
                installed(1, SHA, false),
                HOST
        );
        assertTrue(decision.available());
        assertEquals(2, decision.release().versionCode());
    }

    @Test
    public void rejectsSameVersion() {
        assertFalse(check(1, SHA, SHA, PluginManifest.API_VERSION, ">=13.4.0", false, HOST).available());
    }

    @Test
    public void rejectsLowerRepositoryVersion() {
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry(release(2, PluginManifest.API_VERSION, null, SHA)),
                installed(3, SHA, false),
                HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_VERSION, decision.reason());
    }

    @Test
    public void rejectsKeyMismatch() {
        String other = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789";
        PluginUpdateChecker.Decision decision = check(
                2, SHA, other, PluginManifest.API_VERSION, ">=13.4.0", false, HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_FINGERPRINT, decision.reason());
    }

    @Test
    public void normalizesFingerprintSeparators() {
        String colonized = "01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef:"
                + "01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef";
        PluginUpdateChecker.Decision decision = check(
                2, colonized, SHA, PluginManifest.API_VERSION, ">=13.4.0", false, HOST
        );
        assertTrue(decision.available());
    }

    @Test
    public void rejectsIncompatibleApi() {
        PluginUpdateChecker.Decision decision = check(
                2, SHA, SHA, PluginManifest.API_VERSION + 1, ">=13.4.0", false, HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_API, decision.reason());
    }

    @Test
    public void rejectsIncompatibleHost() {
        PluginUpdateChecker.Decision decision = check(
                2, SHA, SHA, PluginManifest.API_VERSION, ">=14.0.0", false, HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_HOST, decision.reason());
    }

    @Test
    public void acceptsSatisfiedHostRange() {
        assertTrue(check(2, SHA, SHA, PluginManifest.API_VERSION, ">=13.0.0 <14.0.0", false, HOST)
                .available());
    }

    @Test
    public void rejectsUnsignedInstalledPlugin() {
        PluginUpdateChecker.Decision decision = check(
                2, SHA, SHA, PluginManifest.API_VERSION, ">=13.4.0", true, HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_UNSIGNED, decision.reason());
    }

    @Test
    public void rejectsBuiltInPlugin() {
        InstalledPlugin builtIn = installed(1, SHA, false, true);
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry(release(2, PluginManifest.API_VERSION, null, SHA)),
                builtIn,
                HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_BUILT_IN, decision.reason());
    }

    @Test
    public void rejectsDifferentPluginId() {
        RepositoryEntry entry = new RepositoryEntry(
                "dev.example.other", "Other", "Summary", "examples",
                Collections.emptyList(), "GPL-3.0", "https://example.com/source",
                null, null, Collections.emptyList(), "https://example.com/icon.png",
                null, null, release(2, PluginManifest.API_VERSION, null, SHA),
                Collections.emptyList()
        );
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry, installed(1, SHA, false), HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_ID, decision.reason());
    }

    @Test
    public void rejectsNullRelease() {
        RepositoryEntry entry = new RepositoryEntry(
                ID, "Hello", "Summary", "examples", Collections.emptyList(),
                "GPL-3.0", "https://example.com/source", null, null,
                Collections.emptyList(), "https://example.com/icon.png",
                null, null, null, Collections.emptyList()
        );
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry, installed(1, SHA, false), HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_MISSING, decision.reason());
    }

    @Test
    public void rejectsMalformedRelease() {
        RepositoryRelease malformed = new RepositoryRelease(
                "1.1.0", 2, PluginManifest.API_VERSION, null,
                "https://example.com/plugin.ngp", "not-a-hash", 0, SHA,
                "2026-12-03T11:00:00Z", null, true
        );
        PluginUpdateChecker.Decision decision = PluginUpdateChecker.check(
                entry(malformed), installed(1, SHA, false), HOST
        );
        assertFalse(decision.available());
        assertEquals(PluginUpdateChecker.REASON_MISSING, decision.reason());
    }

    private static PluginUpdateChecker.Decision check(
            int repositoryVersionCode,
            String installedFingerprint,
            String releaseFingerprint,
            int api,
            String minHost,
            boolean unsigned,
            String hostVersion
    ) {
        return PluginUpdateChecker.check(
                entry(release(repositoryVersionCode, api, minHost, releaseFingerprint)),
                installed(1, installedFingerprint, unsigned),
                hostVersion
        );
    }

    private static RepositoryEntry entry(RepositoryRelease release) {
        return new RepositoryEntry(
                ID, "Hello NextGram", "Summary", "examples", Collections.emptyList(),
                "GPL-3.0", "https://example.com/source", null, null,
                Collections.emptyList(), "https://example.com/icon.png",
                null, null, release, Collections.emptyList()
        );
    }

    private static RepositoryRelease release(
            int versionCode,
            int api,
            String minHost,
            String fingerprint
    ) {
        return new RepositoryRelease(
                "1." + versionCode + ".0", versionCode, api, minHost,
                "https://example.com/plugin.ngp", SHA, 48213, fingerprint,
                "2026-12-03T11:00:00Z", null, true
        );
    }

    private static InstalledPlugin installed(int versionCode, String fingerprint, boolean unsigned) {
        return installed(versionCode, fingerprint, unsigned, false);
    }

    private static InstalledPlugin installed(
            int versionCode,
            String fingerprint,
            boolean unsigned,
            boolean builtIn
    ) {
        String json = "{"
                + "\"id\":\"" + ID + "\","
                + "\"versionCode\":" + versionCode + ","
                + "\"fingerprint\":" + quote(fingerprint) + ","
                + "\"unsigned\":" + unsigned + ","
                + "\"builtIn\":" + builtIn
                + "}";
        return new Gson().fromJson(json, InstalledPlugin.class);
    }

    private static String quote(String value) {
        return value != null ? "\"" + value + "\"" : "null";
    }
}
