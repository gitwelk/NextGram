package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.LocationRequest;
import dev.nextgram.plugin.v1.capabilities.LocationSnapshot;

public class PluginLocationPermissionTest {

    @Test
    public void requiresThePluginPermission() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginLocationImpl location = location(false, granted(), backend);
        assertEquals("E_PERMISSION", errorCode(location.lastKnown()));
        assertFalse(backend.accessed);
    }

    @Test
    public void requiresTheAndroidPermission() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginLocationImpl location = location(true, granted(), backend);
        assertEquals("E_PERMISSION", errorCode(location.lastKnown()));
        assertFalse(backend.accessed);
    }

    @Test
    public void returnsLastKnownAndSingleFixes() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginLocationImpl location = location(true, granted(Permissions.LOCATION), backend);
        LocationSnapshot lastKnown = get(location.lastKnown());
        assertEquals(1.0, lastKnown.latitude(), 0.0001);
        assertTrue(backend.accessed);

        get(location.requestCurrent(LocationRequest.builder()
                .highAccuracy(true)
                .timeoutMs(90_000)
                .build()));
        assertTrue(backend.highAccuracy.get());
        assertEquals(30_000, backend.timeout.get());
    }

    @Test
    public void clampsShortTimeouts() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginLocationImpl location = location(true, granted(Permissions.LOCATION), backend);
        get(location.requestCurrent(LocationRequest.builder().timeoutMs(10).build()));
        assertEquals(1_000, backend.timeout.get());
        assertFalse(backend.highAccuracy.get());
    }

    @Test
    public void forwardsBackendFailures() throws Exception {
        FakeBackend backend = new FakeBackend();
        backend.failure = "E_TIMEOUT";
        PluginLocationImpl location = location(true, granted(Permissions.LOCATION), backend);
        assertEquals("E_TIMEOUT", errorCode(location.requestCurrent(
                LocationRequest.builder().build())));
    }

    @Test
    public void rechecksThePluginPermissionAfterTheAndroidPrompt() throws Exception {
        FakeBackend backend = new FakeBackend();
        FakePermissions permissions = granted(Permissions.LOCATION);
        CompletableFuture<Boolean> prompt = new CompletableFuture<>();
        PluginLocationImpl location = new PluginLocationImpl(
                "test.location", permissions, new PluginAuditLog(), () -> prompt, backend);

        CompletableFuture<LocationSnapshot> result = location.lastKnown();
        permissions.revoke(Permissions.LOCATION);
        prompt.complete(true);

        assertEquals("E_PERMISSION", errorCode(result));
        assertFalse(backend.accessed);
    }

    @Test
    public void closeDuringThePermissionPromptCompletesTheFuture() throws Exception {
        FakeBackend backend = new FakeBackend();
        CompletableFuture<Boolean> prompt = new CompletableFuture<>();
        PluginLocationImpl location = new PluginLocationImpl(
                "test.location", granted(Permissions.LOCATION), new PluginAuditLog(),
                () -> prompt, backend);

        CompletableFuture<LocationSnapshot> result = location.lastKnown();
        location.close();
        prompt.complete(true);

        assertEquals("E_UNSUPPORTED", errorCode(result));
        assertFalse(backend.accessed);
    }

    @Test
    public void requestsAfterCloseFailImmediately() throws Exception {
        PluginLocationImpl location = location(true, granted(Permissions.LOCATION), new FakeBackend());
        location.close();
        assertEquals("E_UNSUPPORTED", errorCode(location.lastKnown()));
    }

    private static PluginLocationImpl location(
            boolean androidGranted,
            PluginPermissions permissions,
            FakeBackend backend
    ) {
        return new PluginLocationImpl(
                "test.location", permissions, new PluginAuditLog(),
                () -> CompletableFuture.completedFuture(androidGranted), backend);
    }

    private static FakePermissions granted(String... values) {
        return new FakePermissions(new LinkedHashSet<>(Arrays.asList(values)));
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    private static String errorCode(CompletableFuture<?> future) throws Exception {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            throw new AssertionError("unreachable");
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (!(cause instanceof PluginFormatException)) {
                throw new AssertionError(cause);
            }
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static final class FakeBackend implements PluginLocationImpl.Backend {

        private final AtomicBoolean highAccuracy = new AtomicBoolean();
        private final AtomicLong timeout = new AtomicLong();
        private volatile boolean accessed;
        private volatile String failure;

        @Override
        public LocationSnapshot lastKnown() throws PluginFormatException {
            accessed = true;
            if (failure != null) {
                throw new PluginFormatException(failure, "failed");
            }
            return new LocationSnapshot(1.0, 2.0, 3f, 10L, "gps");
        }

        @Override
        public LocationSnapshot current(boolean highAccuracy, long timeoutMs)
                throws PluginFormatException {
            accessed = true;
            if (failure != null) {
                throw new PluginFormatException(failure, "failed");
            }
            this.highAccuracy.set(highAccuracy);
            this.timeout.set(timeoutMs);
            return new LocationSnapshot(1.0, 2.0, 3f, 10L, "gps");
        }
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted;

        FakePermissions(Set<String> granted) {
            this.granted = granted;
        }

        void revoke(String permission) {
            granted.remove(permission);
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
            return Collections.unmodifiableSet(granted);
        }
    }
}
