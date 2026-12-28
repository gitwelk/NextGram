/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * File download and upload speed boost controls within Telegram's native connection limits.
 *
 * <p>Requires {@code transfer.speed}. The host aggregates active providers using the highest
 * enabled level for each direction and clears a provider's contribution on unload or revocation.
 */
public interface TransferSpeedHost extends PlatformHost {

    int MIN_LEVEL = 1;
    int MAX_LEVEL = 4;

    boolean downloadBoostEnabled();

    void setDownloadBoostEnabled(boolean enabled);

    int downloadBoostLevel();

    void setDownloadBoostLevel(int level);

    boolean uploadBoostEnabled();

    void setUploadBoostEnabled(boolean enabled);

    int uploadBoostLevel();

    void setUploadBoostLevel(int level);
}
