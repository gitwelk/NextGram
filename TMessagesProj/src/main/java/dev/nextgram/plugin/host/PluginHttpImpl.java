package dev.nextgram.plugin.host;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Http;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.HttpRequest;
import dev.nextgram.plugin.v1.capabilities.HttpResponse;

public final class PluginHttpImpl implements Http {

    interface Transport {

        HttpResponse execute(HttpRequest request) throws Exception;
    }

    private static final Set<String> METHODS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "GET", "POST", "PUT", "PATCH", "DELETE", "HEAD"
    )));
    private static final Set<Integer> REDIRECT_STATUSES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            301, 302, 303, 307, 308
    )));
    private static final PluginRateLimiter.Limit MINUTE_LIMIT =
            new PluginRateLimiter.Limit(60, 60_000L);
    private static final PluginRateLimiter.Limit DAY_LIMIT =
            new PluginRateLimiter.Limit(1000, 86_400_000L);
    private static final int MIN_TIMEOUT_MS = 1000;

    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginRateLimiter limiter;
    private final PluginAuditLog audit;
    private final Transport transport;
    private final ExecutorService executor;
    private final Set<CompletableFuture<HttpResponse>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginHttpImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginRateLimiter limiter,
            PluginAuditLog audit
    ) {
        this(pluginId, permissions, limiter, audit, new UrlConnectionTransport());
    }

    PluginHttpImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginRateLimiter limiter,
            PluginAuditLog audit,
            Transport transport
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.limiter = limiter;
        this.audit = audit;
        this.transport = transport;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-http-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<HttpResponse> request(HttpRequest request) {
        if (closed.get()) {
            return failed(shutdownFailure());
        }
        if (!permissions.isGranted(Permissions.NETWORK)) {
            audit("http_request", "E_PERMISSION");
            return failed(new PluginFormatException(
                    "E_PERMISSION", "Permission is required: network"));
        }
        HttpRequest prepared;
        try {
            prepared = prepare(request);
        } catch (PluginFormatException error) {
            audit("http_request", error.code());
            return failed(error);
        }
        if (!acquireRateLimit()) {
            audit("http_request", "E_RATE_LIMIT");
            return failed(new PluginFormatException(
                    "E_RATE_LIMIT", "HTTP request rate limit exceeded"));
        }
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();
        pending.add(future);
        if (closed.get()) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
            return future;
        }
        try {
            executor.execute(() -> run(prepared, future));
        } catch (RejectedExecutionException error) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
        }
        return future;
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<HttpResponse> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    private static HttpRequest prepare(HttpRequest request) throws PluginFormatException {
        if (request == null) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Request is required");
        }
        String method = request.method();
        method = method == null || method.isBlank() ? "GET" : method.trim().toUpperCase(Locale.US);
        if (!METHODS.contains(method)) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Unsupported HTTP method");
        }
        HttpPolicy.validateUrl(request.url());
        if (request.body().length > HttpPolicy.MAX_REQUEST_BYTES) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Request body exceeds 1 MB");
        }
        Map<String, String> headers = request.headers();
        if (headers.size() > HttpPolicy.MAX_HEADERS) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Too many request headers");
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (!isValidHeader(entry.getKey(), entry.getValue())) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid request header");
            }
        }
        return HttpRequest.builder()
                .method(method)
                .url(request.url())
                .headers(headers)
                .body(request.body())
                .timeoutMs(clampTimeout(request.timeoutMs()))
                .followRedirects(request.followRedirects())
                .build();
    }

    private static boolean isValidHeader(String name, String value) {
        if (name == null || name.isBlank() || value == null
                || value.length() > HttpPolicy.MAX_HEADER_VALUE) {
            return false;
        }
        if (containsControl(name) || containsControl(value)) {
            return false;
        }
        for (int index = 0; index < name.length(); index++) {
            char symbol = name.charAt(index);
            if (symbol <= 0x20 || symbol >= 0x7f || symbol == ':') {
                return false;
            }
        }
        return true;
    }

    private static boolean containsControl(String value) {
        return value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\0') >= 0;
    }

    private static int clampTimeout(int timeoutMs) {
        if (timeoutMs <= 0) {
            return HttpPolicy.READ_TIMEOUT_MS;
        }
        return Math.min(Math.max(timeoutMs, MIN_TIMEOUT_MS), HttpPolicy.TOTAL_TIMEOUT_MS);
    }

    private boolean acquireRateLimit() {
        long now = System.currentTimeMillis();
        if (!limiter.tryAcquire(pluginId + ":minute", MINUTE_LIMIT, now)) {
            return false;
        }
        return limiter.tryAcquire(pluginId + ":day", DAY_LIMIT, now);
    }

    private void run(HttpRequest request, CompletableFuture<HttpResponse> future) {
        try {
            HttpResponse response = execute(request);
            audit("http_request", String.valueOf(response.status()));
            future.complete(response);
        } catch (PluginFormatException error) {
            audit("http_request", error.code());
            future.completeExceptionally(error);
        } catch (Exception error) {
            audit("http_request", "E_NETWORK");
            future.completeExceptionally(new PluginFormatException("E_NETWORK", "HTTP request failed", error));
        } finally {
            pending.remove(future);
        }
    }

    private HttpResponse execute(HttpRequest request) throws Exception {
        HttpRequest current = request;
        for (int redirects = 0; ; redirects++) {
            URI uri = HttpPolicy.validateUrl(current.url());
            HttpPolicy.resolvePublic(uri);
            HttpResponse response = transport.execute(current);
            if (!REDIRECT_STATUSES.contains(response.status()) || !request.followRedirects()) {
                return capped(response);
            }
            if (redirects >= HttpPolicy.MAX_REDIRECTS) {
                throw new PluginFormatException("E_NETWORK_POLICY", "Too many redirects");
            }
            String location = location(response.headers());
            if (location == null || location.isEmpty()) {
                return capped(response);
            }
            String target = resolveRedirect(current.url(), location);
            HttpPolicy.validateUrl(target);
            current = HttpRequest.builder()
                    .method(current.method())
                    .url(target)
                    .headers(current.headers())
                    .body(current.body())
                    .timeoutMs(current.timeoutMs())
                    .followRedirects(true)
                    .build();
        }
    }

    private static HttpResponse capped(HttpResponse response) throws PluginFormatException {
        if (response.body().length > HttpPolicy.MAX_RESPONSE_BYTES) {
            throw new PluginFormatException("E_NETWORK_POLICY", "Response exceeds 5 MB");
        }
        return response;
    }

    private static String resolveRedirect(String base, String location) throws PluginFormatException {
        try {
            URI resolved = new URI(base).resolve(location);
            return resolved.toString();
        } catch (URISyntaxException | IllegalArgumentException error) {
            throw new PluginFormatException("E_NETWORK_POLICY", "Invalid redirect location", error);
        }
    }

    private static String location(Map<String, List<String>> headers) {
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey() != null && "location".equalsIgnoreCase(entry.getKey())) {
                List<String> values = entry.getValue();
                if (values != null && !values.isEmpty()) {
                    return values.get(0);
                }
            }
        }
        return null;
    }

    private static CompletableFuture<HttpResponse> failed(PluginFormatException error) {
        CompletableFuture<HttpResponse> future = new CompletableFuture<>();
        future.completeExceptionally(error);
        return future;
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static final class UrlConnectionTransport implements Transport {

        @Override
        public HttpResponse execute(HttpRequest request) throws Exception {
            URI uri = HttpPolicy.validateUrl(request.url());
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
            try {
                connection.setInstanceFollowRedirects(false);
                connection.setUseCaches(false);
                connection.setConnectTimeout(Math.min(request.timeoutMs(), HttpPolicy.CONNECT_TIMEOUT_MS));
                connection.setReadTimeout(Math.min(request.timeoutMs(), HttpPolicy.READ_TIMEOUT_MS));
                connection.setRequestMethod(request.method());
                connection.setRequestProperty("Cookie", "");
                for (Map.Entry<String, String> entry : request.headers().entrySet()) {
                    connection.setRequestProperty(entry.getKey(), entry.getValue());
                }
                byte[] body = request.body();
                if (body.length > 0 && !"GET".equals(request.method()) && !"HEAD".equals(request.method())) {
                    connection.setDoOutput(true);
                    connection.setFixedLengthStreamingMode(body.length);
                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(body);
                    }
                }
                int status = connection.getResponseCode();
                long length = connection.getContentLengthLong();
                if (length > HttpPolicy.MAX_RESPONSE_BYTES) {
                    throw new PluginFormatException("E_NETWORK_POLICY", "Response exceeds 5 MB");
                }
                Map<String, List<String>> headers = new LinkedHashMap<>();
                for (Map.Entry<String, List<String>> entry : connection.getHeaderFields().entrySet()) {
                    if (entry.getKey() == null) {
                        continue;
                    }
                    headers.put(entry.getKey(), entry.getValue() != null
                            ? new ArrayList<>(entry.getValue())
                            : Collections.emptyList());
                }
                InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
                byte[] responseBody = stream != null ? readCapped(stream) : new byte[0];
                return new HttpResponse(status, headers, responseBody, connection.getContentType());
            } finally {
                connection.disconnect();
            }
        }

        private static byte[] readCapped(InputStream stream) throws Exception {
            try (InputStream input = stream) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int total = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > HttpPolicy.MAX_RESPONSE_BYTES) {
                        throw new PluginFormatException("E_NETWORK_POLICY", "Response exceeds 5 MB");
                    }
                    output.write(buffer, 0, read);
                }
                return output.toByteArray();
            }
        }
    }
}
