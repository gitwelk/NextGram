package dev.nextgram.plugin.host;

import org.telegram.messenger.BlurIntensity;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;

final class AppearanceHostImpl implements AppearanceHost {

    private final String pluginId;
    private final PluginPermissions permissions;

    AppearanceHostImpl(String pluginId, PluginPermissions permissions) {
        this.pluginId = pluginId;
        this.permissions = permissions;
    }

    @Override
    public int blurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        return BlurIntensity.strength();
    }

    @Override
    public void setBlurStrength(int strength) {
        permissions.require(Permissions.UI_APPEARANCE);
        BlurIntensity.setStrength(pluginId, strength);
    }

    @Override
    public void resetBlurStrength() {
        permissions.require(Permissions.UI_APPEARANCE);
        BlurIntensity.reset(pluginId);
    }
}
