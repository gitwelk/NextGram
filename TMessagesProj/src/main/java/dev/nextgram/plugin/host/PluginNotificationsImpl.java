package dev.nextgram.plugin.host;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.Notifications;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.NotificationSnapshot;
import dev.nextgram.plugin.v1.capabilities.NotificationUpdate;

public final class PluginNotificationsImpl implements Notifications {

    public interface NotificationStore {

        List<NotificationSnapshot> list(int account);

        void cancel(int account, int id);

        void update(int account, int id, NotificationUpdate update);

        static NotificationStore empty() {
            return new NotificationStore() {
                @Override
                public List<NotificationSnapshot> list(int account) {
                    return List.of();
                }

                @Override
                public void cancel(int account, int id) {
                }

                @Override
                public void update(int account, int id, NotificationUpdate update) {
                }
            };
        }
    }

    private final PluginPermissions permissions;
    private final NotificationStore store;

    public PluginNotificationsImpl(PluginPermissions permissions, NotificationStore store) {
        this.permissions = permissions;
        this.store = store;
    }

    @Override
    public CompletableFuture<List<NotificationSnapshot>> list(int account) {
        if (!permissions.isGranted(Permissions.NOTIFICATIONS_READ)) {
            return failed("E_PERMISSION", "Permission is required: notifications.read");
        }
        if (account < 0) {
            return failed("E_INVALID_ARGUMENT", "Account is invalid");
        }
        if (store == null) {
            return failed("E_UNSUPPORTED", "Notifications are not available in this build");
        }
        try {
            return CompletableFuture.completedFuture(store.list(account));
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Notification store is not available");
        }
    }

    @Override
    public CompletableFuture<Void> cancel(int account, int notificationId) {
        if (!permissions.isGranted(Permissions.NOTIFICATIONS_MANAGE)) {
            return failed("E_PERMISSION", "Permission is required: notifications.manage");
        }
        if (account < 0 || notificationId <= 0) {
            return failed("E_INVALID_ARGUMENT", "Account or notification id is invalid");
        }
        if (store == null) {
            return failed("E_UNSUPPORTED", "Notifications are not available in this build");
        }
        try {
            store.cancel(account, notificationId);
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Notification store is not available");
        }
    }

    @Override
    public CompletableFuture<Void> update(int account, int notificationId, NotificationUpdate update) {
        if (!permissions.isGranted(Permissions.NOTIFICATIONS_MANAGE)) {
            return failed("E_PERMISSION", "Permission is required: notifications.manage");
        }
        if (account < 0 || notificationId <= 0 || update == null) {
            return failed("E_INVALID_ARGUMENT", "Account, notification id or update is invalid");
        }
        if (store == null) {
            return failed("E_UNSUPPORTED", "Notifications are not available in this build");
        }
        try {
            store.update(account, notificationId, update);
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Notification store is not available");
        }
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }
}
