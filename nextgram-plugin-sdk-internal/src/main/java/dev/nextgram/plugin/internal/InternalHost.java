/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.internal;

import android.app.Activity;
import android.content.Context;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Unstable typed facade over host internals. Available only to {@code java} and
 * {@code hybrid} packages with the {@code internal.access} grant and the kernel switch
 * enabled. Host updates may change this contract without a major SDK bump.
 */
public interface InternalHost extends PlatformHost {

    Context applicationContext();

    Activity currentActivity();

    void runOnUiThread(Runnable task);

    void runOnBackground(Runnable task);

    InternalMessages messages(int account);

    InternalSendHelper sendHelper(int account);

    ThemeFacade theme();

    ChatRightsFacade chatRights(long dialogId);

    NavigationFacade navigation();

    ViewFactoryFacade viewFactory();
}
