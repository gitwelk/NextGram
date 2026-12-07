/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.NotificationSnapshot;
import dev.nextgram.plugin.v1.capabilities.NotificationUpdate;

public interface Notifications {

    CompletableFuture<List<NotificationSnapshot>> list(int account);

    CompletableFuture<Void> cancel(int account, int notificationId);

    CompletableFuture<Void> update(int account, int notificationId, NotificationUpdate update);
}
