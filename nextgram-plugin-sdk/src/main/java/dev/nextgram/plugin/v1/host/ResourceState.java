/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ResourceState {

    private final boolean active;
    private final String providerPluginId;
    private final Set<ResourceKind> kinds;
    private final long appliedAt;

    public ResourceState(boolean active, String providerPluginId, Set<ResourceKind> kinds, long appliedAt) {
        this.active = active;
        this.providerPluginId = providerPluginId != null ? providerPluginId : "";
        this.kinds = kinds != null && !kinds.isEmpty()
                ? Collections.unmodifiableSet(new LinkedHashSet<>(kinds))
                : Collections.emptySet();
        this.appliedAt = appliedAt;
    }

    public boolean active() {
        return active;
    }

    public String providerPluginId() {
        return providerPluginId;
    }

    public Set<ResourceKind> kinds() {
        return kinds;
    }

    public long appliedAt() {
        return appliedAt;
    }
}
