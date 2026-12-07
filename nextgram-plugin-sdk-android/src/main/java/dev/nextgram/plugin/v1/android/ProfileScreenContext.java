/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import dev.nextgram.plugin.v1.Chats;

/**
 * Screen context for {@link ScreenKey#PROFILE}.
 */
public interface ProfileScreenContext extends ScreenContext {

    long userId();

    String title();

    Chats chats();

    void openChat();
}
