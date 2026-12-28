/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;

public final class FakeTransferSpeedHost implements TransferSpeedHost {

    private final PluginPermissions permissions;
    private boolean downloadBoostEnabled;
    private int downloadBoostLevel = MIN_LEVEL;
    private boolean uploadBoostEnabled;
    private int uploadBoostLevel = MIN_LEVEL;

    public FakeTransferSpeedHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public boolean downloadBoostEnabled() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return downloadBoostEnabled;
    }

    @Override
    public void setDownloadBoostEnabled(boolean enabled) {
        permissions.require(Permissions.TRANSFER_SPEED);
        this.downloadBoostEnabled = enabled;
    }

    @Override
    public int downloadBoostLevel() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return downloadBoostLevel;
    }

    @Override
    public void setDownloadBoostLevel(int level) {
        permissions.require(Permissions.TRANSFER_SPEED);
        this.downloadBoostLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }

    @Override
    public boolean uploadBoostEnabled() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return uploadBoostEnabled;
    }

    @Override
    public void setUploadBoostEnabled(boolean enabled) {
        permissions.require(Permissions.TRANSFER_SPEED);
        this.uploadBoostEnabled = enabled;
    }

    @Override
    public int uploadBoostLevel() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return uploadBoostLevel;
    }

    @Override
    public void setUploadBoostLevel(int level) {
        permissions.require(Permissions.TRANSFER_SPEED);
        this.uploadBoostLevel = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }
}
