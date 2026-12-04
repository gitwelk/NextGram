package dev.nextgram.plugin.host;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.resources.ResourceApplier;
import dev.nextgram.plugin.resources.ResourceStateMachine;
import dev.nextgram.plugin.resources.ResourceValidator;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;
import dev.nextgram.plugin.v1.host.AppResources;
import dev.nextgram.plugin.v1.host.ResourceState;

public class PluginHostLifetimeTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void httpCloseFailsPendingAndStopsExecutor() throws Exception {
        String pluginId = "test.http.lifetime";
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        PluginHttpImpl http = new PluginHttpImpl(
                pluginId,
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    started.countDown();
                    release.await(5, TimeUnit.SECONDS);
                    return new HttpResponse(200, Collections.emptyMap(), new byte[0], "text/plain");
                });
        CompletableFuture<HttpResponse> pending = http.request(request());
        assertTrue(started.await(5, TimeUnit.SECONDS));

        http.close();
        http.close();

        assertEquals("E_UNSUPPORTED", errorCode(pending));
        assertEquals("E_UNSUPPORTED", errorCode(http.request(request())));
        release.countDown();
        awaitNoThread("nextgram-http-" + pluginId);
    }

    @Test
    public void mediaCloseFailsNewRequestsAndStopsExecutor() throws Exception {
        String pluginId = "test.media.lifetime";
        File payload = folder.newFolder("payload");
        File assets = new File(payload, "assets");
        assertTrue(assets.mkdirs());
        byte[] content = new byte[]{1, 2, 3};
        Files.write(new File(assets, "sample.bin").toPath(), content);
        PluginMediaImpl media = new PluginMediaImpl(
                payload, null, pluginId, permissions(Permissions.MEDIA_READ), new PluginAuditLog());

        assertArrayEquals(content, media.readAsset("assets/sample.bin").get(5, TimeUnit.SECONDS));

        media.close();
        media.close();

        assertEquals("E_UNSUPPORTED", errorCode(media.readAsset("assets/sample.bin")));
        awaitNoThread("nextgram-media-" + pluginId);
    }

    @Test
    public void resourcesCloseFailsNewRequestsAndStopsExecutor() throws Exception {
        String pluginId = "test.resources.lifetime";
        ResourceValidator validator = new ResourceValidator(new MissingAssets());
        ResourceApplier applier = new NoOpApplier();
        PluginResourcesImpl resources = new PluginResourcesImpl(
                pluginId,
                permissions(Permissions.UI_RESOURCES),
                new ResourceStateMachine(validator),
                validator,
                applier,
                new PluginAuditLog());

        resources.apply(AppResources.builder().build()).get(5, TimeUnit.SECONDS);

        resources.close();
        resources.close();

        assertEquals("E_UNSUPPORTED", errorCode(resources.apply(AppResources.builder().build())));
        awaitNoThread("nextgram-resources-" + pluginId);
    }

    private static HttpRequest request() {
        return HttpRequest.builder().method("GET").url("https://1.1.1.1/test").build();
    }

    private static String errorCode(CompletableFuture<?> future) {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            throw new AssertionError("unreachable");
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            assertTrue(cause instanceof PluginFormatException);
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        } catch (java.util.concurrent.TimeoutException error) {
            throw new AssertionError(error);
        }
    }

    private static void awaitNoThread(String name) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline && hasThread(name)) {
            Thread.sleep(10);
        }
        assertFalse("Thread is still alive: " + name, hasThread(name));
    }

    private static boolean hasThread(String name) {
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            if (thread.isAlive() && name.equals(thread.getName())) {
                return true;
            }
        }
        return false;
    }

    private static PluginPermissions permissions(String... granted) {
        return new FakePermissions(granted);
    }

    private static final class MissingAssets implements ResourceValidator.AssetSource {

        @Override
        public long size(String path) throws IOException {
            throw new IOException("No assets");
        }

        @Override
        public byte[] read(String path, int maxBytes) throws IOException {
            throw new IOException("No assets");
        }
    }

    private static final class NoOpApplier implements ResourceApplier {

        @Override
        public void apply(AppResources resources, ResourceState state) {
        }

        @Override
        public void reset() {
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
