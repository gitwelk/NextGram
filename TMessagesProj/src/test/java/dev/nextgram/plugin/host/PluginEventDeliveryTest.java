package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.EventPriority;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.events.NotificationEvent;

public class PluginEventDeliveryTest {

    @Test
    public void eventBusDeliversOnTheSuppliedExecutor() {
        EventBus bus = new EventBus();
        AtomicInteger delivered = new AtomicInteger();
        bus.subscribe(
                "dev.example.plugin",
                NotificationEvent.class,
                EventPriority.NORMAL,
                event -> delivered.incrementAndGet(),
                Runnable::run);

        bus.publish(new NotificationEvent(1, 100L, "title", "text", 0L));

        assertEquals(1, delivered.get());
    }

    @Test
    public void revokedPermissionStopsDeliveryAfterSubscription() {
        FakePermissions permissions = new FakePermissions(Permissions.NOTIFICATIONS_READ);
        EventBus bus = new EventBus();
        AtomicInteger delivered = new AtomicInteger();
        bus.subscribe(
                "dev.example.plugin",
                NotificationEvent.class,
                EventPriority.NORMAL,
                PluginEventPermissions.guard(
                        permissions,
                        Permissions.NOTIFICATIONS_READ,
                        event -> delivered.incrementAndGet()),
                Runnable::run);

        bus.publish(new NotificationEvent(1, 100L, "title", "text", 0L));
        permissions.revoke(Permissions.NOTIFICATIONS_READ);
        bus.publish(new NotificationEvent(1, 100L, "title", "text", 0L));

        assertEquals(1, delivered.get());
    }

    @Test
    public void absentPermissionNeverDelivers() {
        FakePermissions permissions = new FakePermissions();
        EventBus bus = new EventBus();
        AtomicInteger delivered = new AtomicInteger();
        bus.subscribe(
                "dev.example.plugin",
                NotificationEvent.class,
                EventPriority.NORMAL,
                PluginEventPermissions.guard(
                        permissions,
                        Permissions.NOTIFICATIONS_READ,
                        event -> delivered.incrementAndGet()),
                Runnable::run);

        bus.publish(new NotificationEvent(1, 100L, "title", "text", 0L));

        assertEquals(0, delivered.get());
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted = new LinkedHashSet<>();

        private FakePermissions(String... permissions) {
            for (String permission : permissions) {
                granted.add(permission);
            }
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

        private void revoke(String permission) {
            granted.remove(permission);
        }
    }
}
