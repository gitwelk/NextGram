package dev.nextgram.plugin.host;

public final class PluginRevocation {

    public enum Severity {
        CRITICAL("critical"),
        WARNING("warning");

        private final String manifestValue;

        Severity(String manifestValue) {
            this.manifestValue = manifestValue;
        }

        public String manifestValue() {
            return manifestValue;
        }

        public static Severity fromManifest(String value) {
            for (Severity severity : values()) {
                if (severity.manifestValue.equals(value)) {
                    return severity;
                }
            }
            return null;
        }
    }

    private final String id;
    private final String fingerprint;
    private final int maxVersionCode;
    private final String reason;
    private final Severity severity;

    public PluginRevocation(
            String id,
            String fingerprint,
            int maxVersionCode,
            String reason,
            Severity severity
    ) {
        this.id = id;
        this.fingerprint = fingerprint;
        this.maxVersionCode = maxVersionCode;
        this.reason = reason;
        this.severity = severity;
    }

    public String id() {
        return id;
    }

    public String fingerprint() {
        return fingerprint;
    }

    public int maxVersionCode() {
        return maxVersionCode;
    }

    public String reason() {
        return reason;
    }

    public Severity severity() {
        return severity;
    }

    public boolean critical() {
        return severity == Severity.CRITICAL;
    }

    public boolean matches(String pluginId, String pluginFingerprint, int versionCode) {
        if (!id.equals(pluginId) || versionCode > maxVersionCode) {
            return false;
        }
        String normalized = PluginFingerprints.normalize(pluginFingerprint);
        return normalized != null && normalized.equals(fingerprint);
    }
}
