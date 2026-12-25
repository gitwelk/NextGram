/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.PluginPermissions;

public final class FakePluginPermissions implements PluginPermissions {

    private final Set<String> granted = new LinkedHashSet<>();

    public FakePluginPermissions(String... initial) {
        if (initial != null) {
            Collections.addAll(granted, initial);
        }
    }

    public void grant(String permission) {
        if (permission != null && !permission.isEmpty()) {
            granted.add(permission);
        }
    }

    public void revoke(String permission) {
        granted.remove(permission);
    }

    @Override
    public boolean isGranted(String permission) {
        return permission != null && granted.contains(permission);
    }

    @Override
    public void require(String permission) throws PermissionDeniedException {
        if (!isGranted(permission)) {
            throw new PermissionDeniedException(permission);
        }
    }

    @Override
    public Set<String> granted() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(granted));
    }
}
