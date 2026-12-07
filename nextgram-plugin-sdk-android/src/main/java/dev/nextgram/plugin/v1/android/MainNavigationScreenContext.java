/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Screen context for {@link ScreenKey#MAIN_NAVIGATION}.
 */
public interface MainNavigationScreenContext extends ScreenContext {

    MainTab currentTab();

    void selectTab(MainTab tab);

    void openChatList();

    void openSettings();

    void openProfile();
}
