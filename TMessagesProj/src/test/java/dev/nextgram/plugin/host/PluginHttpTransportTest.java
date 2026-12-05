package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Assume;
import org.junit.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;

/**
 * The production transport against a public HTTPS endpoint. The test is skipped when the
 * build machine has no outbound network access, so the rest of the suite stays hermetic.
 */
public class PluginHttpTransportTest {

    private static final String URL = "https://example.com/";

    @Test
    public void performsRealHttpsRequest() throws Exception {
        Assume.assumeTrue(reachable());

        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog());
        HttpResponse response = http.request(
                HttpRequest.builder().method("GET").url(URL).timeoutMs(15_000).build())
                .get(20, java.util.concurrent.TimeUnit.SECONDS);

        assertEquals(200, response.status());
        String body = new String(response.body(), StandardCharsets.UTF_8);
        assertTrue(body.contains("Example Domain"));
        assertTrue(response.contentType().contains("text/html"));
        http.close();
    }

    @Test
    public void rejectsRealPublicAddressWithoutPermission() throws Exception {
        Assume.assumeTrue(reachable());

        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(),
                new PluginRateLimiter(),
                new PluginAuditLog());
        try {
            http.request(HttpRequest.builder().method("GET").url(URL).build())
                    .get(5, java.util.concurrent.TimeUnit.SECONDS);
            throw new AssertionError("Expected a permission failure");
        } catch (java.util.concurrent.ExecutionException error) {
            Throwable cause = error.getCause();
            assertTrue(cause instanceof PluginFormatException);
            assertEquals("E_PERMISSION", ((PluginFormatException) cause).code());
        } finally {
            http.close();
        }
    }

    private static boolean reachable() {
        try {
            InetAddress address = InetAddress.getByName("example.com");
            return HttpPolicy.isPublic(address);
        } catch (UnknownHostException error) {
            return false;
        }
    }

    private static PluginPermissions permissions(String... granted) {
        return new FakePermissions(granted);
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
