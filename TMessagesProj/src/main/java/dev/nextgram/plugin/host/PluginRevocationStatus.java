package dev.nextgram.plugin.host;

public final class PluginRevocationStatus {

    private final PluginRevocation revocation;
    private final boolean overridden;

    PluginRevocationStatus(PluginRevocation revocation, boolean overridden) {
        this.revocation = revocation;
        this.overridden = overridden;
    }

    public PluginRevocation revocation() {
        return revocation;
    }

    public boolean critical() {
        return revocation.critical();
    }

    public boolean overridden() {
        return overridden;
    }

    public boolean canOverride() {
        return !critical() && !overridden;
    }
}
