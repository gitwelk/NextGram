package dev.nextgram.plugin.host;

public final class PluginReloadResult {

    public enum Status {
        RELOADED,
        UNKNOWN,
        BUILT_IN,
        DISABLED,
        SAFE_MODE,
        EXTERNAL_CODE_DISABLED,
        REVOKED,
        FAILED
    }

    private final Status status;
    private final String detail;

    private PluginReloadResult(Status status, String detail) {
        this.status = status;
        this.detail = detail;
    }

    static PluginReloadResult reloaded() {
        return new PluginReloadResult(Status.RELOADED, null);
    }

    static PluginReloadResult rejected(Status status) {
        return new PluginReloadResult(status, null);
    }

    static PluginReloadResult failed(String detail) {
        return new PluginReloadResult(Status.FAILED, detail);
    }

    static Status rejection(
            InstalledPlugin plugin,
            boolean safeMode,
            boolean externalCodeEnabled,
            boolean revoked
    ) {
        if (plugin == null) {
            return Status.UNKNOWN;
        }
        if (plugin.builtIn()) {
            return Status.BUILT_IN;
        }
        if (!plugin.enabled()) {
            return Status.DISABLED;
        }
        if (safeMode) {
            return Status.SAFE_MODE;
        }
        if (!externalCodeEnabled) {
            return Status.EXTERNAL_CODE_DISABLED;
        }
        if (revoked) {
            return Status.REVOKED;
        }
        return null;
    }

    public Status status() {
        return status;
    }

    public String detail() {
        return detail;
    }

    public boolean isReloaded() {
        return status == Status.RELOADED;
    }
}
