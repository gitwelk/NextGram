/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PlatformHost;
import dev.nextgram.plugin.v1.capabilities.CopyRequest;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

/**
 * Explicit escape hatch for chats that restrict saving and forwarding.
 *
 * <p>The host normally mirrors the Telegram restriction. This host is available only
 * with the critical {@code protected.content} grant, never for secret chats, and
 * applies only to media the signed-in account can already view. Saving copies the
 * media to the device gallery or Downloads; copying re-sends text and media as new
 * messages without a forward header.
 */
public interface ProtectedContentHost extends PlatformHost {

    boolean isProtected(int account, long dialogId);

    boolean isProtectedMessage(int account, long dialogId, int messageId);

    /**
     * Enables or disables the client-side unlock for this plugin. Secret chats stay locked.
     */
    void setUnlockEnabled(boolean enabled);

    CompletableFuture<SavedMedia> saveMedia(int account, long dialogId, int messageId);

    CompletableFuture<List<MessageSnapshot>> copyMessages(CopyRequest request);
}
