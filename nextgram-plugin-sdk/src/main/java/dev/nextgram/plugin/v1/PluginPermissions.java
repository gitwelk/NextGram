package dev.nextgram.plugin.v1;

import java.util.Set;

public interface PluginPermissions {

    boolean isGranted(String permission);

    void require(String permission) throws PermissionDeniedException;

    Set<String> granted();
}
