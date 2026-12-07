/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PlatformHost;

/**
 * Host-owned vault for messages removed from a dialog.
 *
 * <p>While the vault is enabled the host keeps a local copy of deleted message metadata and
 * available media, renders retained messages in the chat with the configured style, and
 * prunes them according to the retention policy.
 */
public interface DeletedMessagesHost extends PlatformHost {

    GhostConfig config();

    void configure(GhostConfig config);

    GhostStats stats();

    List<GhostMessage> list(int account, long dialogId, int offset, int limit);

    List<GhostMessage> search(int account, String query, int offset, int limit);

    CompletableFuture<Void> delete(int account, long dialogId, int messageId);

    CompletableFuture<Void> clear();
}
