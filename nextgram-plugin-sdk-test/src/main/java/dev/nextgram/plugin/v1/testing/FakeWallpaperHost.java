/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.WallpaperHost;

public final class FakeWallpaperHost implements WallpaperHost {

    private final PluginPermissions permissions;
    private String storedUri;
    private int blur = DEFAULT_BLUR;

    public FakeWallpaperHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public CompletableFuture<Void> applyFromUri(String contentUri, int blur) {
        permissions.require(Permissions.UI_RESOURCES);
        this.storedUri = contentUri;
        this.blur = Math.max(MIN_BLUR, Math.min(MAX_BLUR, blur));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> restore(int blur) {
        permissions.require(Permissions.UI_RESOURCES);
        this.blur = Math.max(MIN_BLUR, Math.min(MAX_BLUR, blur));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> setBlur(int blur) {
        permissions.require(Permissions.UI_RESOURCES);
        this.blur = Math.max(MIN_BLUR, Math.min(MAX_BLUR, blur));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void clear() {
        permissions.require(Permissions.UI_RESOURCES);
        this.storedUri = null;
        this.blur = DEFAULT_BLUR;
    }

    @Override
    public boolean hasStoredWallpaper() {
        permissions.require(Permissions.UI_RESOURCES);
        return storedUri != null;
    }

    @Override
    public int blur() {
        permissions.require(Permissions.UI_RESOURCES);
        return blur;
    }
}
