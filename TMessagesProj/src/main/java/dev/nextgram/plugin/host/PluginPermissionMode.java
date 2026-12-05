package dev.nextgram.plugin.host;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public enum PluginPermissionMode {

    ASK,
    AUTO,
    TURBO;

    public static PluginPermissionMode fromStored(String value) {
        if (value != null) {
            for (PluginPermissionMode mode : values()) {
                if (mode.name().equals(value)) {
                    return mode;
                }
            }
        }
        return AUTO;
    }

    public boolean autoGrants(String permission) {
        if (this == ASK || permission == null) {
            return false;
        }
        Permissions.Risk risk = Permissions.risk(permission);
        if (risk == null) {
            return false;
        }
        if (this == TURBO) {
            return risk != Permissions.Risk.CRITICAL;
        }
        return risk == Permissions.Risk.LOW || risk == Permissions.Risk.MEDIUM;
    }

    public boolean requiresExplicitConfirmation(String permission) {
        if (permission == null) {
            return false;
        }
        Permissions.Risk risk = Permissions.risk(permission);
        if (risk == Permissions.Risk.CRITICAL) {
            return true;
        }
        return this == AUTO && risk == Permissions.Risk.HIGH;
    }

    public boolean allowsAutomaticInstall(List<String> permissions, Set<String> alreadyGranted) {
        if (this == ASK || permissions == null) {
            return false;
        }
        Set<String> granted = alreadyGranted != null ? alreadyGranted : Collections.emptySet();
        for (String permission : permissions) {
            if (granted.contains(permission)) {
                continue;
            }
            if (!autoGrants(permission)) {
                return false;
            }
        }
        return true;
    }
}
