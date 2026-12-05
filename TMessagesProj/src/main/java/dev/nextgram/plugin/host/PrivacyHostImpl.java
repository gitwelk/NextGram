package dev.nextgram.plugin.host;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;

import java.util.List;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.PrivacyHost;

final class PrivacyHostImpl implements PrivacyHost {

    private final PluginRuntime runtime;
    private final String pluginId;
    private final PluginPermissions permissions;

    PrivacyHostImpl(PluginRuntime runtime, String pluginId, PluginPermissions permissions) {
        this.runtime = runtime;
        this.pluginId = pluginId;
        this.permissions = permissions;
    }

    @Override
    public int presenceMode() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return PluginPrivacyGate.presenceMode(pluginId);
    }

    @Override
    public void setPresenceMode(int mode) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        if (mode != PRESENCE_NORMAL && mode != PRESENCE_INVISIBLE && mode != PRESENCE_ALWAYS_ONLINE) {
            throw new IllegalArgumentException("Unknown presence mode");
        }
        PluginPrivacyGate.setPresenceMode(pluginId, mode);
        record("set_presence", String.valueOf(mode));
        applyPresence(mode);
    }

    @Override
    public boolean hideTyping() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return PluginPrivacyGate.hideTyping(pluginId);
    }

    @Override
    public void setHideTyping(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        PluginPrivacyGate.setHideTyping(pluginId, hide);
        record("set_hide_typing", String.valueOf(hide));
    }

    @Override
    public boolean hideReadReceipts() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return PluginPrivacyGate.hideReadReceipts(pluginId);
    }

    @Override
    public void setHideReadReceipts(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        PluginPrivacyGate.setHideReadReceipts(pluginId, hide);
        record("set_hide_read_receipts", String.valueOf(hide));
    }

    @Override
    public boolean hideStoryViews() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return PluginPrivacyGate.hideStoryViews(pluginId);
    }

    @Override
    public void setHideStoryViews(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        PluginPrivacyGate.setHideStoryViews(pluginId, hide);
        record("set_hide_story_views", String.valueOf(hide));
    }

    @Override
    public int sendDelaySeconds() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return PluginPrivacyGate.sendDelaySeconds(pluginId);
    }

    @Override
    public void setSendDelaySeconds(int seconds) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        int safe = Math.max(0, Math.min(MAX_SEND_DELAY_SECONDS, seconds));
        PluginPrivacyGate.setSendDelaySeconds(pluginId, safe);
        record("set_send_delay", String.valueOf(safe));
    }

    @Override
    public void goOfflineNow() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        record("go_offline_now", "requested");
        applyStatus(true);
    }

    @Override
    public void goOnlineNow() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        record("go_online_now", "requested");
        applyStatus(false);
    }

    private void applyPresence(int mode) {
        if (mode == PRESENCE_INVISIBLE) {
            applyStatus(true);
            return;
        }
        if (mode == PRESENCE_ALWAYS_ONLINE) {
            applyStatus(false);
            return;
        }
        if (ApplicationLoader.isScreenOn && !ApplicationLoader.mainInterfacePaused) {
            applyStatus(false);
        }
    }

    private void applyStatus(boolean offline) {
        AndroidUtilities.runOnUIThread(() -> {
            List<Integer> accounts = PluginAccountEvents.activeAccounts();
            for (Integer account : accounts) {
                if (account != null) {
                    MessagesController.getInstance(account).updateStatusNow(offline);
                }
            }
        });
    }

    private void record(String action, String result) {
        runtime.auditLog().record(pluginId, action, -1, 0, 0, null, result,
                System.currentTimeMillis());
    }
}
