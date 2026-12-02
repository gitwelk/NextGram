package dev.nextgram.plugin.host;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class InstallRequest {

    private final Set<String> granted;
    private final String source;
    private final boolean developerMode;

    public InstallRequest(Set<String> granted, String source, boolean developerMode) {
        this.granted = granted != null ? new LinkedHashSet<>(granted) : Collections.emptySet();
        this.source = source != null ? source : "file";
        this.developerMode = developerMode;
    }

    public Set<String> granted() {
        return granted;
    }

    public String source() {
        return source;
    }

    public boolean developerMode() {
        return developerMode;
    }
}
