/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Account privacy controls for the signed-in Telegram accounts.
 *
 * <p>Requires {@code privacy.control}. The host aggregates active providers: any provider
 * that hides a signal hides it for every provider, and the strongest presence mode wins.
 */
public interface PrivacyHost extends PlatformHost {

    int PRESENCE_NORMAL = 0;
    int PRESENCE_INVISIBLE = 1;
    int PRESENCE_ALWAYS_ONLINE = 2;

    int MAX_SEND_DELAY_SECONDS = 120;

    int presenceMode();

    void setPresenceMode(int mode);

    boolean hideTyping();

    void setHideTyping(boolean hide);

    boolean hideReadReceipts();

    void setHideReadReceipts(boolean hide);

    boolean hideStoryViews();

    void setHideStoryViews(boolean hide);

    int sendDelaySeconds();

    void setSendDelaySeconds(int seconds);

    void goOfflineNow();

    void goOnlineNow();
}
