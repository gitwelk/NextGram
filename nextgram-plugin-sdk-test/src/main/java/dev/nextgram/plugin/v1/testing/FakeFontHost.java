/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.FontHost;

public final class FakeFontHost implements FontHost {

    private final PluginPermissions permissions;
    private String storedUri;

    public FakeFontHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public String storedUri() {
        return storedUri;
    }

    @Override
    public CompletableFuture<Void> applyFromUri(String contentUri) {
        permissions.require(Permissions.UI_RESOURCES);
        this.storedUri = contentUri;
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> restore() {
        permissions.require(Permissions.UI_RESOURCES);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void clear() {
        permissions.require(Permissions.UI_RESOURCES);
        this.storedUri = null;
    }

    @Override
    public boolean hasStoredFont() {
        permissions.require(Permissions.UI_RESOURCES);
        return storedUri != null;
    }
}
