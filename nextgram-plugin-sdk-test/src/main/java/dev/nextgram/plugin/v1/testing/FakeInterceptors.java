/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.Interceptors;
import dev.nextgram.plugin.v1.NotificationInterceptor;
import dev.nextgram.plugin.v1.OutgoingMessageInterceptor;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;

public final class FakeInterceptors implements Interceptors {

    private final PluginPermissions permissions;
    private final List<OutgoingMessageInterceptor> outgoing = new ArrayList<>();
    private final List<NotificationInterceptor> notifications = new ArrayList<>();

    public FakeInterceptors(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public List<OutgoingMessageInterceptor> outgoing() {
        return Collections.unmodifiableList(outgoing);
    }

    public List<NotificationInterceptor> notifications() {
        return Collections.unmodifiableList(notifications);
    }

    @Override
    public Registration addOutgoingMessageInterceptor(OutgoingMessageInterceptor interceptor) {
        permissions.require(Permissions.MESSAGES_SEND);
        outgoing.add(interceptor);
        return registration(outgoing, interceptor, "outgoing");
    }

    @Override
    public Registration addNotificationInterceptor(NotificationInterceptor interceptor) {
        permissions.require(Permissions.NOTIFICATIONS_MANAGE);
        notifications.add(interceptor);
        return registration(notifications, interceptor, "notification");
    }

    private static <T> Registration registration(List<T> target, T item, String id) {
        return new Registration() {
            private boolean active = true;

            @Override
            public void close() {
                active = false;
                target.remove(item);
            }

            @Override
            public boolean isActive() {
                return active;
            }

            @Override
            public String contributionId() {
                return id;
            }
        };
    }
}
