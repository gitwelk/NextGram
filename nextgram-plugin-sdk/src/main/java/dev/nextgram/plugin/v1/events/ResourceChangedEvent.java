/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.host.ResourceKind;

public final class ResourceChangedEvent implements Event {

    private static final int PROVIDER_MAX = 128;
    private static final int KINDS_MAX = ResourceKind.values().length;

    private final String providerPluginId;
    private final List<ResourceKind> kinds;
    private final long timestamp;

    public ResourceChangedEvent(String providerPluginId, Set<ResourceKind> kinds, long timestamp) {
        this.providerPluginId = EventStrings.bounded(providerPluginId, PROVIDER_MAX);
        this.kinds = bounded(kinds);
        this.timestamp = timestamp;
    }

    public String providerPluginId() {
        return providerPluginId;
    }

    public List<ResourceKind> kinds() {
        return kinds;
    }

    @Override
    public int account() {
        return -1;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }

    private static List<ResourceKind> bounded(Set<ResourceKind> kinds) {
        if (kinds == null || kinds.isEmpty()) {
            return Collections.emptyList();
        }
        EnumSet<ResourceKind> copy = EnumSet.noneOf(ResourceKind.class);
        int count = 0;
        for (ResourceKind kind : kinds) {
            if (kind != null && count < KINDS_MAX) {
                copy.add(kind);
                count++;
            }
        }
        return Collections.unmodifiableList(new ArrayList<>(copy));
    }
}
