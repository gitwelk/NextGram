package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.NotificationSnapshot;
import dev.nextgram.plugin.v1.capabilities.NotificationUpdate;

public class PluginNotificationsCapabilityTest {

    @Test
    public void requiresReadPermissionForList() {
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(), new RecordingStore());
        assertEquals("E_PERMISSION", errorCode(notifications.list(0)));
    }

    @Test
    public void requiresManagePermissionForCancelAndUpdate() {
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ), new RecordingStore());
        assertEquals("E_PERMISSION", errorCode(notifications.cancel(0, 1)));
        assertEquals("E_PERMISSION", errorCode(notifications.update(0, 1, update())));
    }

    @Test
    public void rejectsInvalidAccountAndNotificationId() {
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ, Permissions.NOTIFICATIONS_MANAGE),
                new RecordingStore());
        assertEquals("E_INVALID_ARGUMENT", errorCode(notifications.list(-1)));
        assertEquals("E_INVALID_ARGUMENT", errorCode(notifications.cancel(-1, 1)));
        assertEquals("E_INVALID_ARGUMENT", errorCode(notifications.cancel(0, 0)));
        assertEquals("E_INVALID_ARGUMENT", errorCode(notifications.update(0, 0, update())));
        assertEquals("E_INVALID_ARGUMENT", errorCode(notifications.update(0, 1, null)));
    }

    @Test
    public void delegatesToListAndCancel() throws Exception {
        RecordingStore store = new RecordingStore();
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ, Permissions.NOTIFICATIONS_MANAGE),
                store);
        List<NotificationSnapshot> listed = notifications.list(2).get(5, TimeUnit.SECONDS);
        assertEquals(1, listed.size());
        assertEquals("Chat title", listed.get(0).title());
        assertEquals(2, store.listedAccount);

        notifications.cancel(2, 7).get(5, TimeUnit.SECONDS);
        assertEquals(2, store.cancelledAccount);
        assertEquals(7, store.cancelledId);
    }

    @Test
    public void delegatesUpdate() throws Exception {
        RecordingStore store = new RecordingStore();
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_MANAGE), store);
        NotificationUpdate update = update();
        notifications.update(1, 9, update).get(5, TimeUnit.SECONDS);
        assertEquals(1, store.updatedAccount);
        assertEquals(9, store.updatedId);
        assertEquals(update, store.update);
    }

    @Test
    public void reportsUnsupportedWhenStoreIsMissing() {
        PluginNotificationsImpl nextgramUnsupported = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ, Permissions.NOTIFICATIONS_MANAGE),
                null);
        assertEquals("E_UNSUPPORTED", errorCode(nextgramUnsupported.list(0)));
        assertEquals("E_UNSUPPORTED", errorCode(nextgramUnsupported.cancel(0, 1)));
        assertEquals("E_UNSUPPORTED", errorCode(nextgramUnsupported.update(0, 1, update())));
    }

    @Test
    public void reportsUnsupportedWhenStoreThrows() {
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ, Permissions.NOTIFICATIONS_MANAGE),
                new PluginNotificationsImpl.NotificationStore() {
                    @Override
                    public List<NotificationSnapshot> list(int account) {
                        throw new IllegalStateException("store is closed");
                    }

                    @Override
                    public void cancel(int account, int id) {
                        throw new IllegalStateException("store is closed");
                    }

                    @Override
                    public void update(int account, int id, NotificationUpdate update) {
                        throw new IllegalStateException("store is closed");
                    }
                });
        assertEquals("E_UNSUPPORTED", errorCode(notifications.list(0)));
        assertEquals("E_UNSUPPORTED", errorCode(notifications.cancel(0, 1)));
        assertEquals("E_UNSUPPORTED", errorCode(notifications.update(0, 1, update())));
    }

    @Test
    public void snapshotsAreBoundedByTheStore() throws Exception {
        List<NotificationSnapshot> many = new ArrayList<>();
        for (int index = 0; index < 64; index++) {
            many.add(new NotificationSnapshot(index + 1, 0, -100L - index, "t" + index, "b", "channel", index));
        }
        PluginNotificationsImpl notifications = new PluginNotificationsImpl(
                permissions(Permissions.NOTIFICATIONS_READ),
                new PluginNotificationsImpl.NotificationStore() {
                    @Override
                    public List<NotificationSnapshot> list(int account) {
                        return many;
                    }

                    @Override
                    public void cancel(int account, int id) {
                    }

                    @Override
                    public void update(int account, int id, NotificationUpdate update) {
                    }
                });
        assertEquals(64, notifications.list(0).get(5, TimeUnit.SECONDS).size());
    }

    private static NotificationUpdate update() {
        return NotificationUpdate.builder().title("Updated").text("Body").build();
    }

    private static String errorCode(java.util.concurrent.CompletableFuture<?> future) {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            return null;
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            assertTrue(String.valueOf(cause), cause instanceof PluginFormatException);
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        } catch (java.util.concurrent.TimeoutException error) {
            throw new AssertionError(error);
        }
    }

    private static PluginPermissions permissions(String... granted) {
        return new FakePermissions(granted);
    }

    private static final class RecordingStore implements PluginNotificationsImpl.NotificationStore {

        int listedAccount = -1;
        int cancelledAccount = -1;
        int cancelledId = -1;
        int updatedAccount = -1;
        int updatedId = -1;
        NotificationUpdate update;

        @Override
        public List<NotificationSnapshot> list(int account) {
            listedAccount = account;
            return Collections.singletonList(
                    new NotificationSnapshot(3, account, -42L, "Chat title", "Preview", "channel", 1L));
        }

        @Override
        public void cancel(int account, int id) {
            cancelledAccount = account;
            cancelledId = id;
        }

        @Override
        public void update(int account, int id, NotificationUpdate update) {
            updatedAccount = account;
            updatedId = id;
            this.update = update;
        }
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted = new LinkedHashSet<>();

        private FakePermissions(String[] permissions) {
            Collections.addAll(granted, permissions);
        }

        @Override
        public boolean isGranted(String permission) {
            return granted.contains(permission);
        }

        @Override
        public void require(String permission) throws PermissionDeniedException {
            if (!granted.contains(permission)) {
                throw new PermissionDeniedException(permission);
            }
        }

        @Override
        public Set<String> granted() {
            return granted;
        }
    }
}
