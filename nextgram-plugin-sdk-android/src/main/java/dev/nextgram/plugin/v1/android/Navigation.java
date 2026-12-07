/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

/**
 * Host navigation actions available from a plugin screen.
 */
public interface Navigation {

    void openChat(long dialogId);

    void openProfile(long userId);

    void openChatList();

    void openSettings();

    void openNextGramSettings();

    void openMainNavigation();

    void openLink(String url);

    void close();
}
