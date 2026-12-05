package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;

public class PluginClipboardBoundsTest {

    @Test
    public void roundTripsTextThroughTheMainExecutor() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginClipboardImpl clipboard = clipboard(backend, true, permissions(
                Permissions.CLIPBOARD_READ, Permissions.CLIPBOARD_WRITE));
        get(clipboard.write("hello"));
        assertEquals("hello", backend.text);
        assertEquals("hello", get(clipboard.read()));
    }

    @Test
    public void rejectsMissingPermissions() throws Exception {
        PluginClipboardImpl clipboard = clipboard(new FakeBackend(), true, permissions());
        assertEquals("E_PERMISSION", errorCode(clipboard.read()));
        assertEquals("E_PERMISSION", errorCode(clipboard.write("x")));
    }

    @Test
    public void enforcesTheTextCap() throws Exception {
        FakeBackend backend = new FakeBackend();
        PluginClipboardImpl clipboard = clipboard(backend, true, permissions(
                Permissions.CLIPBOARD_READ, Permissions.CLIPBOARD_WRITE));
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < 64 * 1024 + 1; index++) {
            text.append('a');
        }
        assertEquals("E_INVALID_ARGUMENT", errorCode(clipboard.write(text.toString())));
        backend.text = text.toString();
        assertEquals("E_INVALID_ARGUMENT", errorCode(clipboard.read()));
        assertEquals(64 * 1024 + 1, backend.text.length());
    }

    @Test
    public void blocksReadsWithoutForegroundFocus() throws Exception {
        FakeBackend backend = new FakeBackend();
        backend.text = "secret";
        PluginClipboardImpl clipboard = clipboard(backend, false, permissions(
                Permissions.CLIPBOARD_READ, Permissions.CLIPBOARD_WRITE));
        assertEquals("E_UNSUPPORTED", errorCode(clipboard.read()));
        assertEquals("E_UNSUPPORTED", errorCode(clipboard.write("x")));
    }

    private static PluginClipboardImpl clipboard(
            FakeBackend backend,
            boolean focus,
            PluginPermissions permissions
    ) {
        return new PluginClipboardImpl(
                "test.clipboard",
                permissions,
                new PluginAuditLog(),
                backend,
                () -> focus,
                Runnable::run);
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

    private static PluginPermissions permissions(String... values) {
        return new FakePermissions(new LinkedHashSet<>(Arrays.asList(values)));
    }

    private static final class FakeBackend implements PluginClipboardImpl.Backend {

        private String text = "";

        @Override
        public String readText() {
            return text;
        }

        @Override
        public void writeText(String value) {
            text = value;
        }
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted;

        FakePermissions(Set<String> granted) {
            this.granted = granted;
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
