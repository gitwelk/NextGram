/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.CopyRequest;
import dev.nextgram.plugin.v1.host.ProtectedContentHost;
import dev.nextgram.plugin.v1.host.SavedMedia;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public final class FakeProtectedContentHost implements ProtectedContentHost {

    private final PluginPermissions permissions;

    public FakeProtectedContentHost(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public boolean isProtected(int account, long dialogId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        return false;
    }

    @Override
    public boolean isProtectedMessage(int account, long dialogId, int messageId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        return false;
    }

    @Override
    public CompletableFuture<SavedMedia> saveMedia(int account, long dialogId, int messageId) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        return CompletableFuture.completedFuture(
                new SavedMedia("content://fake/" + messageId, "saved.bin", "application/octet-stream", 0, MessageKind.FILE));
    }

    @Override
    public CompletableFuture<List<MessageSnapshot>> copyMessages(CopyRequest request) {
        permissions.require(Permissions.PROTECTED_CONTENT);
        return CompletableFuture.completedFuture(Collections.emptyList());
    }
}
