package dev.nextgram.plugin.host;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginPermissions;

public final class PluginPermissionsImpl implements PluginPermissions {

    private final PluginRuntime runtime;
    private final String pluginId;
    private final Set<String> granted;

    public PluginPermissionsImpl(PluginRuntime runtime, String pluginId, Set<String> granted) {
        this.runtime = runtime;
        this.pluginId = pluginId;
        this.granted = new LinkedHashSet<>(granted);
    }

    @Override
    public boolean isGranted(String permission) {
        return granted.contains(permission);
    }

    @Override
    public void require(String permission) throws PermissionDeniedException {
        if (!granted.contains(permission)) {
            runtime.recordPermissionDenial(pluginId, permission);
            throw new PermissionDeniedException(permission);
        }
    }

    @Override
    public Set<String> granted() {
        return Collections.unmodifiableSet(granted);
    }

    public void revoke(String permission) {
        granted.remove(permission);
    }

    public Set<String> raw() {
        return granted;
    }
}
