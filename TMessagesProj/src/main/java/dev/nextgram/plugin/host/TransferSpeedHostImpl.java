package dev.nextgram.plugin.host;

import org.telegram.messenger.TransferSpeedPolicy;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;

final class TransferSpeedHostImpl implements TransferSpeedHost {

    private final PluginRuntime runtime;
    private final String pluginId;
    private final PluginPermissions permissions;
    private final Object owner = new Object();

    private boolean downloadEnabled;
    private int downloadLevel = MIN_LEVEL;
    private boolean uploadEnabled;
    private int uploadLevel = MIN_LEVEL;

    TransferSpeedHostImpl(PluginRuntime runtime, String pluginId, PluginPermissions permissions) {
        this.runtime = runtime;
        this.pluginId = pluginId;
        this.permissions = permissions;
    }

    @Override
    public boolean downloadBoostEnabled() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return downloadEnabled;
    }

    @Override
    public void setDownloadBoostEnabled(boolean enabled) {
        permissions.require(Permissions.TRANSFER_SPEED);
        downloadEnabled = enabled;
        TransferSpeedPolicy.setDownload(owner, enabled ? downloadLevel : 0);
        record("set_download_boost_enabled", String.valueOf(enabled));
    }

    @Override
    public int downloadBoostLevel() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return downloadLevel;
    }

    @Override
    public void setDownloadBoostLevel(int level) {
        permissions.require(Permissions.TRANSFER_SPEED);
        downloadLevel = TransferSpeedPolicy.clampLevel(level);
        if (downloadEnabled) {
            TransferSpeedPolicy.setDownload(owner, downloadLevel);
        }
        record("set_download_boost_level", String.valueOf(downloadLevel));
    }

    @Override
    public boolean uploadBoostEnabled() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return uploadEnabled;
    }

    @Override
    public void setUploadBoostEnabled(boolean enabled) {
        permissions.require(Permissions.TRANSFER_SPEED);
        uploadEnabled = enabled;
        TransferSpeedPolicy.setUpload(owner, enabled ? uploadLevel : 0);
        record("set_upload_boost_enabled", String.valueOf(enabled));
    }

    @Override
    public int uploadBoostLevel() {
        permissions.require(Permissions.TRANSFER_SPEED);
        return uploadLevel;
    }

    @Override
    public void setUploadBoostLevel(int level) {
        permissions.require(Permissions.TRANSFER_SPEED);
        uploadLevel = TransferSpeedPolicy.clampLevel(level);
        if (uploadEnabled) {
            TransferSpeedPolicy.setUpload(owner, uploadLevel);
        }
        record("set_upload_boost_level", String.valueOf(uploadLevel));
    }

    void onPermissionRevoked(String permission) {
        if (Permissions.TRANSFER_SPEED.equals(permission)) {
            downloadEnabled = false;
            uploadEnabled = false;
            TransferSpeedPolicy.clear(owner);
        }
    }

    void close() {
        downloadEnabled = false;
        uploadEnabled = false;
        TransferSpeedPolicy.clear(owner);
    }

    private void record(String action, String result) {
        runtime.auditLog().record(pluginId, action, -1, 0, 0, null, result,
                System.currentTimeMillis());
    }
}
