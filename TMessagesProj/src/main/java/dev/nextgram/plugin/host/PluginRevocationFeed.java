package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PluginRevocationFeed {

    private final String issuedAt;
    private final List<PluginRevocation> entries;

    public PluginRevocationFeed(String issuedAt, List<PluginRevocation> entries) {
        this.issuedAt = issuedAt;
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public String issuedAt() {
        return issuedAt;
    }

    public List<PluginRevocation> entries() {
        return entries;
    }

    public PluginRevocation match(String pluginId, String fingerprint, int versionCode) {
        for (PluginRevocation entry : entries) {
            if (entry.matches(pluginId, fingerprint, versionCode)) {
                return entry;
            }
        }
        return null;
    }
}
