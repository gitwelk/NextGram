/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.PrivacyHost;

public final class FakePrivacyHost implements PrivacyHost {

    private final PluginPermissions permissions;
    private int presenceMode = PRESENCE_NORMAL;
    private boolean hideTyping;
    private boolean hideReadReceipts;
    private boolean hideStoryViews;
    private int sendDelaySeconds;
    private boolean offlineNow;

    public FakePrivacyHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public boolean isOfflineNow() {
        return offlineNow;
    }

    @Override
    public int presenceMode() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return presenceMode;
    }

    @Override
    public void setPresenceMode(int mode) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        this.presenceMode = mode;
    }

    @Override
    public boolean hideTyping() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return hideTyping;
    }

    @Override
    public void setHideTyping(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        this.hideTyping = hide;
    }

    @Override
    public boolean hideReadReceipts() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return hideReadReceipts;
    }

    @Override
    public void setHideReadReceipts(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        this.hideReadReceipts = hide;
    }

    @Override
    public boolean hideStoryViews() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return hideStoryViews;
    }

    @Override
    public void setHideStoryViews(boolean hide) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        this.hideStoryViews = hide;
    }

    @Override
    public int sendDelaySeconds() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        return sendDelaySeconds;
    }

    @Override
    public void setSendDelaySeconds(int seconds) {
        permissions.require(Permissions.PRIVACY_CONTROL);
        this.sendDelaySeconds = Math.max(0, Math.min(MAX_SEND_DELAY_SECONDS, seconds));
    }

    @Override
    public void goOfflineNow() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        offlineNow = true;
    }

    @Override
    public void goOnlineNow() {
        permissions.require(Permissions.PRIVACY_CONTROL);
        offlineNow = false;
    }
}
