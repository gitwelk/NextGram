package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PluginPermissionDiff {

    private final List<String> added;
    private final List<String> removed;
    private final List<String> unchanged;

    private PluginPermissionDiff(List<String> added, List<String> removed, List<String> unchanged) {
        this.added = Collections.unmodifiableList(added);
        this.removed = Collections.unmodifiableList(removed);
        this.unchanged = Collections.unmodifiableList(unchanged);
    }

    public static PluginPermissionDiff between(InstalledPlugin installed, PluginManifest manifest) {
        return between(installed.permissions(), manifest.permissions());
    }

    public static PluginPermissionDiff between(Set<String> previous, List<String> next) {
        LinkedHashSet<String> before = new LinkedHashSet<>(previous);
        LinkedHashSet<String> after = new LinkedHashSet<>(next);
        List<String> added = new ArrayList<>();
        List<String> unchanged = new ArrayList<>();
        for (String permission : after) {
            if (before.contains(permission)) {
                unchanged.add(permission);
            } else {
                added.add(permission);
            }
        }
        List<String> removed = new ArrayList<>();
        for (String permission : before) {
            if (!after.contains(permission)) {
                removed.add(permission);
            }
        }
        return new PluginPermissionDiff(added, removed, unchanged);
    }

    public List<String> added() {
        return added;
    }

    public List<String> removed() {
        return removed;
    }

    public List<String> unchanged() {
        return unchanged;
    }

    public boolean hasChanges() {
        return !added.isEmpty() || !removed.isEmpty();
    }
}
