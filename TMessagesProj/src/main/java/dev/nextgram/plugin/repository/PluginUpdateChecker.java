package dev.nextgram.plugin.repository;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.host.PluginManifest;
import dev.nextgram.plugin.host.Semver;

public final class PluginUpdateChecker {

    public static final String REASON_ID = "id";
    public static final String REASON_MISSING = "missing";
    public static final String REASON_BUILT_IN = "builtin";
    public static final String REASON_VERSION = "version";
    public static final String REASON_API = "api";
    public static final String REASON_HOST = "host";
    public static final String REASON_UNSIGNED = "unsigned";
    public static final String REASON_FINGERPRINT = "fingerprint";

    private PluginUpdateChecker() {
    }

    public static Decision check(
            RepositoryEntry entry,
            InstalledPlugin installed,
            String hostVersion
    ) {
        if (entry == null || installed == null) {
            return Decision.unavailable(REASON_MISSING);
        }
        if (!entry.id().equals(installed.id())) {
            return Decision.unavailable(REASON_ID);
        }
        if (installed.builtIn()) {
            return Decision.unavailable(REASON_BUILT_IN);
        }
        RepositoryRelease release = entry.latest();
        if (!isWellFormed(release)) {
            return Decision.unavailable(REASON_MISSING);
        }
        if (release.versionCode() <= installed.versionCode()) {
            return Decision.unavailable(REASON_VERSION);
        }
        if (release.api() != PluginManifest.API_VERSION) {
            return Decision.unavailable(REASON_API);
        }
        if (!hostSatisfies(release, hostVersion)) {
            return Decision.unavailable(REASON_HOST);
        }
        if (installed.unsigned() || release.signatureFingerprint() == null) {
            return Decision.unavailable(REASON_UNSIGNED);
        }
        String installedKey = RepositoryHashes.normalizeFingerprint(installed.fingerprint());
        String releaseKey = RepositoryHashes.normalizeFingerprint(release.signatureFingerprint());
        if (installedKey == null || !installedKey.equals(releaseKey)) {
            return Decision.unavailable(REASON_FINGERPRINT);
        }
        return Decision.available(release);
    }

    private static boolean isWellFormed(RepositoryRelease release) {
        return release != null
                && release.version() != null
                && release.versionCode() > 0
                && release.api() > 0
                && release.downloadUrl() != null
                && RepositoryHashes.isSha256(release.sha256())
                && release.size() > 0
                && RepositoryHashes.normalizeFingerprint(release.signatureFingerprint()) != null
                && release.publishedAt() != null;
    }

    private static boolean hostSatisfies(RepositoryRelease release, String hostVersion) {
        String minHost = release.minHost();
        if (minHost == null || minHost.isEmpty()) {
            return true;
        }
        return hostVersion != null && Semver.matchesRange(hostVersion, minHost);
    }

    public static final class Decision {

        private final boolean available;
        private final String reason;
        private final RepositoryRelease release;

        private Decision(boolean available, String reason, RepositoryRelease release) {
            this.available = available;
            this.reason = reason;
            this.release = release;
        }

        static Decision available(RepositoryRelease release) {
            return new Decision(true, null, release);
        }

        static Decision unavailable(String reason) {
            return new Decision(false, reason, null);
        }

        public boolean available() {
            return available;
        }

        public String reason() {
            return reason;
        }

        public RepositoryRelease release() {
            return release;
        }
    }
}
