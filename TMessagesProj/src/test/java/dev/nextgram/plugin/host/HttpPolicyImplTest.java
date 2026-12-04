package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;

public class HttpPolicyImplTest {

    @Test
    public void requiresNetworkPermission() {
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    throw new AssertionError("Transport must not run without permission");
                });
        assertEquals("E_PERMISSION", errorCode(http.request(request())));
    }

    @Test
    public void enforcesPerPluginRateLimit() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    calls.incrementAndGet();
                    return new HttpResponse(200, Collections.emptyMap(), new byte[]{1}, "text/plain");
                });
        for (int index = 0; index < 60; index++) {
            assertEquals(200, http.request(request()).get(5, TimeUnit.SECONDS).status());
        }
        assertEquals("E_RATE_LIMIT", errorCode(http.request(request())));
        assertEquals(60, calls.get());
    }

    @Test
    public void rejectsRedirectsToPrivateAddresses() {
        AtomicInteger calls = new AtomicInteger();
        Map<String, List<String>> headers = new LinkedHashMap<>();
        headers.put("Location", List.of("https://127.0.0.1/secret"));
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    calls.incrementAndGet();
                    return new HttpResponse(302, headers, new byte[0], "");
                });
        assertEquals("E_NETWORK_POLICY", errorCode(http.request(request())));
        assertEquals(1, calls.get());
    }

    @Test
    public void followsValidatedRedirects() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    if (calls.incrementAndGet() == 1) {
                        Map<String, List<String>> headers = new LinkedHashMap<>();
                        headers.put("Location", List.of("https://1.1.1.1/next"));
                        return new HttpResponse(302, headers, new byte[0], "");
                    }
                    return new HttpResponse(200, Collections.emptyMap(), new byte[]{7}, "text/plain");
                });
        assertEquals(200, http.request(request()).get(5, TimeUnit.SECONDS).status());
        assertEquals(2, calls.get());
    }

    @Test
    public void stopsAfterFiveRedirects() {
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    Map<String, List<String>> headers = new LinkedHashMap<>();
                    headers.put("Location", List.of("https://1.1.1.1/next"));
                    return new HttpResponse(302, headers, new byte[0], "");
                });
        assertEquals("E_NETWORK_POLICY", errorCode(http.request(request())));
    }

    @Test
    public void capsOversizedResponses() {
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> new HttpResponse(
                        200,
                        Collections.emptyMap(),
                        new byte[HttpPolicy.MAX_RESPONSE_BYTES + 1],
                        "application/octet-stream"));
        assertEquals("E_NETWORK_POLICY", errorCode(http.request(request())));
    }

    @Test
    public void honorsRedirectOptOut() throws Exception {
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    Map<String, List<String>> headers = new LinkedHashMap<>();
                    headers.put("Location", List.of("https://1.1.1.1/next"));
                    return new HttpResponse(302, headers, new byte[0], "");
                });
        HttpRequest request = HttpRequest.builder()
                .method("GET")
                .url("https://1.1.1.1/test")
                .followRedirects(false)
                .build();
        assertEquals(302, http.request(request).get(5, TimeUnit.SECONDS).status());
    }

    @Test
    public void rejectsInvalidRequestShape() {
        PluginHttpImpl http = new PluginHttpImpl(
                "test.plugin",
                permissions(Permissions.NETWORK),
                new PluginRateLimiter(),
                new PluginAuditLog(),
                request -> {
                    throw new AssertionError("Transport must not run for invalid requests");
                });
        assertEquals("E_INVALID_ARGUMENT", errorCode(http.request(
                HttpRequest.builder().method("TRACE").url("https://1.1.1.1/").build())));
        assertEquals("E_INVALID_ARGUMENT", errorCode(http.request(
                HttpRequest.builder().method("GET").url("http://1.1.1.1/").build())));

        Map<String, String> headers = new LinkedHashMap<>();
        for (int index = 0; index < 51; index++) {
            headers.put("X-" + index, "value");
        }
        assertEquals("E_INVALID_ARGUMENT", errorCode(http.request(
                HttpRequest.builder().method("GET").url("https://1.1.1.1/").headers(headers).build())));
        assertEquals("E_INVALID_ARGUMENT", errorCode(http.request(
                HttpRequest.builder()
                        .method("POST")
                        .url("https://1.1.1.1/")
                        .body(new byte[HttpPolicy.MAX_REQUEST_BYTES + 1])
                        .build())));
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
