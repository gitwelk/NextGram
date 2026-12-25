/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.Collections;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.ResourceState;
import dev.nextgram.plugin.v1.host.ResourcesHost;

public final class FakeResourcesHost implements ResourcesHost {

    private final PluginPermissions permissions;
    private final String pluginId;
    private AppResources active;
    private long appliedAt;

    public FakeResourcesHost(PluginPermissions permissions, String pluginId) {
        this.permissions = permissions;
        this.pluginId = pluginId;
    }

    public AppResources active() {
        return active;
    }

    @Override
    public CompletableFuture<Void> apply(AppResources resources) {
        permissions.require(Permissions.UI_RESOURCES);
        this.active = resources;
        this.appliedAt = System.currentTimeMillis();
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void reset() {
        permissions.require(Permissions.UI_RESOURCES);
        this.active = null;
        this.appliedAt = 0;
    }

    @Override
    public boolean isActive() {
        permissions.require(Permissions.UI_RESOURCES);
        return active != null;
    }

    @Override
    public ResourceState state() {
        permissions.require(Permissions.UI_RESOURCES);
        return new ResourceState(active != null, active != null ? pluginId : null, Collections.emptySet(), appliedAt);
    }
}
