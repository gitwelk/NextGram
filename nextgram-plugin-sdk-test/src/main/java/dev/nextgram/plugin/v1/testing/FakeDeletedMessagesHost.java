/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.GhostConfig;
import dev.nextgram.plugin.v1.host.GhostMessage;
import dev.nextgram.plugin.v1.host.GhostStats;

public final class FakeDeletedMessagesHost implements DeletedMessagesHost {

    private final PluginPermissions permissions;
    private GhostConfig config = GhostConfig.builder().enabled(false).build();
    private final List<GhostMessage> messages = new ArrayList<>();

    public FakeDeletedMessagesHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public FakeDeletedMessagesHost add(GhostMessage message) {
        messages.add(message);
        return this;
    }

    @Override
    public GhostConfig config() {
        permissions.require(Permissions.MESSAGES_DELETED);
        return config;
    }

    @Override
    public void configure(GhostConfig config) {
        permissions.require(Permissions.MESSAGES_DELETED);
        this.config = config != null ? config : GhostConfig.builder().enabled(false).build();
    }

    @Override
    public GhostStats stats() {
        permissions.require(Permissions.MESSAGES_DELETED);
        long bytes = 0;
        long oldest = 0;
        long newest = 0;
        for (GhostMessage message : messages) {
            bytes += message.mediaSize();
            if (oldest == 0 || message.deletedAt() < oldest) {
                oldest = message.deletedAt();
            }
            if (message.deletedAt() > newest) {
                newest = message.deletedAt();
            }
        }
        return new GhostStats(messages.size(), bytes, oldest, newest);
    }

    @Override
    public List<GhostMessage> list(int account, long dialogId, int offset, int limit) {
        permissions.require(Permissions.MESSAGES_DELETED);
        List<GhostMessage> matching = new ArrayList<>();
        for (GhostMessage message : messages) {
            if (message.account() == account && (dialogId == 0 || message.dialogId() == dialogId)) {
                matching.add(message);
            }
        }
        int from = Math.max(0, Math.min(offset, matching.size()));
        int to = Math.max(from, Math.min(from + Math.max(0, limit), matching.size()));
        return new ArrayList<>(matching.subList(from, to));
    }

    @Override
    public List<GhostMessage> search(int account, String query, int offset, int limit) {
        permissions.require(Permissions.MESSAGES_DELETED);
        String needle = query != null ? query.toLowerCase(Locale.ROOT) : "";
        List<GhostMessage> matching = new ArrayList<>();
        for (GhostMessage message : messages) {
            String text = message.text() != null ? message.text().toLowerCase(Locale.ROOT) : "";
            if (message.account() == account && text.contains(needle)) {
                matching.add(message);
            }
        }
        int from = Math.max(0, Math.min(offset, matching.size()));
        int to = Math.max(from, Math.min(from + Math.max(0, limit), matching.size()));
        return new ArrayList<>(matching.subList(from, to));
    }

    @Override
    public CompletableFuture<Void> delete(int account, long dialogId, int messageId) {
        permissions.require(Permissions.MESSAGES_DELETED);
        messages.removeIf(item -> item.account() == account
                && item.dialogId() == dialogId && item.messageId() == messageId);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> clear() {
        permissions.require(Permissions.MESSAGES_DELETED);
        messages.clear();
        return CompletableFuture.completedFuture(null);
    }
}
