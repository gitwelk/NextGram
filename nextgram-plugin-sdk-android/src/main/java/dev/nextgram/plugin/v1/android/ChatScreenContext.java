/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.android;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Chats;
import dev.nextgram.plugin.v1.Messages;

/**
 * Screen context for {@link ScreenKey#CHAT}.
 */
public interface ChatScreenContext extends ScreenContext {

    long dialogId();

    Chats chats();

    Messages messages();

    void openProfile();

    CompletableFuture<Void> sendText(String text);

    void close();
}
