package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.WebSockets;
import dev.nextgram.plugin.v1.capabilities.WebSocketConnection;
import dev.nextgram.plugin.v1.capabilities.WebSocketListener;
import dev.nextgram.plugin.v1.capabilities.WebSocketRequest;
import dev.nextgram.plugin.v1.capabilities.WebSocketState;

public class PluginWebSocketPolicyTest {

    private static final String URL = "wss://example.com/socket";

    @Test
    public void acceptsOnlyWssAndRequiresNetwork() throws Exception {
        PluginWebSocketImpl sockets = sockets(Permissions.NETWORK);
        assertEquals("E_INVALID_ARGUMENT", errorCode(sockets.connect(request("ws://example.com"))));
        assertEquals("E_INVALID_ARGUMENT", errorCode(sockets.connect(request("https://example.com"))));
        assertEquals("E_INVALID_ARGUMENT", errorCode(sockets.connect(request(""))));

        PluginWebSocketImpl denied = sockets();
        assertEquals("E_PERMISSION", errorCode(denied.connect(request(URL))));
    }

    @Test
    public void rejectsPrivateAddresses() throws Exception {
        PluginWebSocketImpl sockets = new PluginWebSocketImpl(
                "test.ws.private", permissions(Permissions.NETWORK), new PluginAuditLog(),
                new FakeTransport(), HttpPolicy::resolvePublic);
        assertEquals("E_NETWORK_POLICY", errorCode(sockets.connect(request("wss://127.0.0.1/socket"))));
        assertEquals("E_NETWORK_POLICY", errorCode(sockets.connect(request("wss://[::1]/socket"))));
    }

    @Test
    public void rejectsHeaderInjectionBeforeConnecting() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        for (Map.Entry<String, String> header : Arrays.asList(
                entry("X-Test\r\nInjected", "value"),
                entry("X Test", "value"),
                entry("X:Test", "value"),
                entry("X-Test", "value\r\nInjected"),
                entry("X-Test", "value\u0000"),
                entry("X-Test", "value\u0001"),
                entry(repeat('a', 257), "value")
        )) {
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put(header.getKey(), header.getValue());
            assertEquals("E_INVALID_ARGUMENT",
                    errorCode(sockets.connect(request(URL, headers))));
        }
        assertFalse(transport.callbacks != null);

        Map<String, String> valid = new LinkedHashMap<>();
        valid.put("X-Test", "value");
        get(sockets.connect(request(URL, valid)));
        assertEquals("value", transport.lastRequest.headers().get("X-Test"));
    }

    @Test
    public void resolvesOnThePluginExecutor() throws Exception {
        FakeTransport transport = new FakeTransport();
        AtomicReference<String> threadName = new AtomicReference<>();
        CountDownLatch entered = new CountDownLatch(1);
        PluginWebSocketImpl sockets = new PluginWebSocketImpl(
                "test.ws.resolve", permissions(Permissions.NETWORK), new PluginAuditLog(),
                transport, uri -> {
                    threadName.set(Thread.currentThread().getName());
                    entered.countDown();
                    return address();
                });
        CompletableFuture<WebSocketConnection> future = sockets.connect(request(URL));
        assertTrue(entered.await(2, TimeUnit.SECONDS));
        assertTrue(threadName.get().startsWith("nextgram-ws-"));
        get(future);
    }

    @Test
    public void resolutionFailureCompletesTheFuture() throws Exception {
        PluginWebSocketImpl sockets = new PluginWebSocketImpl(
                "test.ws.failure", permissions(Permissions.NETWORK), new PluginAuditLog(),
                new FakeTransport(), uri -> {
                    throw new PluginFormatException("E_NETWORK_POLICY", "blocked");
                });
        assertEquals("E_NETWORK_POLICY", errorCode(sockets.connect(request(URL))));
    }

    @Test
    public void opensSendsReceivesAndCloses() throws Exception {
        FakeTransport transport = new FakeTransport();
        Recorder listener = new Recorder();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL, listener)));
        transport.await();
        transport.open();

        assertEquals(WebSocketState.OPEN, connection.state());
        get(connection.sendText("ping"));
        assertEquals("ping", transport.handle.texts.get(0));

        transport.text("pong");
        assertEquals("pong", listener.texts.get(0));

        get(connection.close(1000, "done"));
        assertEquals(1000, transport.handle.closeCode);

        transport.closed(1000, "done");
        assertEquals(WebSocketState.CLOSED, connection.state());
        assertEquals(1, listener.closed.get());
    }

    @Test
    public void enforcesTheMessageCap() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL)));
        transport.await();
        StringBuilder text = new StringBuilder();
        for (int index = 0; index <= WebSockets.MAX_MESSAGE_BYTES; index++) {
            text.append('a');
        }
        assertEquals("E_INVALID_ARGUMENT", errorCode(connection.sendText(text.toString())));
        assertEquals("E_INVALID_ARGUMENT",
                errorCode(connection.sendBinary(new byte[WebSockets.MAX_MESSAGE_BYTES + 1])));
    }

    @Test
    public void boundsTheSendQueueBeforeOpen() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL)));
        transport.await();
        for (int index = 0; index < WebSockets.MAX_QUEUED_MESSAGES; index++) {
            connection.sendText("m" + index);
        }
        assertEquals("E_RATE_LIMIT", errorCode(connection.sendText("overflow")));
    }

    @Test
    public void boundsTheSendQueueWhileOpen() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL)));
        transport.await();
        transport.handle.block();
        transport.open();
        connection.sendText("warm-up");
        assertTrue(transport.handle.awaitStarted());
        for (int index = 0; index < WebSockets.MAX_QUEUED_MESSAGES; index++) {
            connection.sendText("m" + index);
        }
        assertEquals("E_RATE_LIMIT", errorCode(connection.sendText("overflow")));
        transport.handle.release();
    }

    @Test
    public void limitsConnectionsToTwo() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        get(sockets.connect(request(URL)));
        get(sockets.connect(request(URL)));
        assertEquals("E_LIMIT", errorCode(sockets.connect(request(URL))));
    }

    @Test
    public void revocationClosesSocketsAndBlocksSends() throws Exception {
        FakeTransport transport = new FakeTransport();
        MutablePermissions permissions = permissions(Permissions.NETWORK);
        Recorder listener = new Recorder();
        PluginWebSocketImpl sockets = sockets(transport, permissions);
        WebSocketConnection connection = get(sockets.connect(request(URL, listener)));
        transport.await();
        transport.open();

        permissions.revoke(Permissions.NETWORK);
        sockets.onPermissionRevoked(Permissions.NETWORK);
        transport.closed(1000, "Network permission revoked");

        assertEquals(WebSocketState.CLOSED, connection.state());
        assertEquals(1, listener.closed.get());
        assertEquals("E_PERMISSION", errorCode(connection.sendText("blocked")));
    }

    @Test
    public void oversizedInboundMessagesFailTheSocket() throws Exception {
        FakeTransport transport = new FakeTransport();
        Recorder listener = new Recorder();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        get(sockets.connect(request(URL, listener)));
        transport.await();
        transport.open();

        StringBuilder text = new StringBuilder();
        for (int index = 0; index <= WebSockets.MAX_MESSAGE_BYTES; index++) {
            text.append('a');
        }
        transport.text(text.toString());

        assertEquals(1, listener.failures.get());
        assertEquals(1009, transport.handle.closeCode);
        assertEquals(WebSocketState.FAILED, socketsConnectionState(listener));
    }

    @Test
    public void transportPayloadErrorsBecomeLimitFailures() throws Exception {
        FakeTransport transport = new FakeTransport();
        Recorder listener = new Recorder();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        get(sockets.connect(request(URL, listener)));
        transport.await();
        transport.open();

        transport.tooLarge();

        assertEquals(1, listener.failures.get());
        assertEquals(1009, transport.handle.closeCode);
        assertEquals(WebSocketState.FAILED, socketsConnectionState(listener));
    }

    @Test
    public void frameLimiterRejectsOversizedFramesBeforePayload() throws Exception {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(handshake());
        stream.write(0x81);
        stream.write(127);
        long length = (long) WebSockets.MAX_MESSAGE_BYTES + 1;
        for (int shift = 56; shift >= 0; shift -= 8) {
            stream.write((int) (length >> shift) & 0xff);
        }
        WebSocketFrameLimiter limiter = new WebSocketFrameLimiter(
                new ByteArrayInputStream(stream.toByteArray()), WebSockets.MAX_MESSAGE_BYTES);
        try {
            readAll(limiter);
            fail("Expected an oversized payload failure");
        } catch (WebSocketPayloadTooLargeException expected) {
            assertTrue(expected.getMessage().contains("size limit"));
        }
    }

    @Test
    public void frameLimiterRejectsOversizedFragmentedMessages() throws Exception {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(handshake());
        stream.write(0x01);
        stream.write(6);
        stream.write(new byte[]{1, 2, 3, 4, 5, 6});
        stream.write(0x80);
        stream.write(6);
        stream.write(new byte[]{7, 8, 9, 10, 11, 12});
        WebSocketFrameLimiter limiter = new WebSocketFrameLimiter(
                new ByteArrayInputStream(stream.toByteArray()), 10);
        try {
            readAll(limiter);
            fail("Expected an oversized payload failure");
        } catch (WebSocketPayloadTooLargeException expected) {
            assertTrue(expected.getMessage().contains("size limit"));
        }
    }

    @Test
    public void frameLimiterPassesValidFramesThrough() throws Exception {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(handshake());
        stream.write(0x81);
        stream.write(5);
        stream.write("hello".getBytes(StandardCharsets.US_ASCII));
        byte[] expected = stream.toByteArray();
        WebSocketFrameLimiter limiter = new WebSocketFrameLimiter(
                new ByteArrayInputStream(expected), 1024);
        assertArrayEquals(expected, readAll(limiter));
    }

    @Test
    public void closeRejectsInvalidCodesAndReasons() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL)));
        transport.await();
        transport.open();

        assertEquals("E_INVALID_ARGUMENT", errorCode(connection.close(1001, "bad")));
        assertEquals("E_INVALID_ARGUMENT", errorCode(connection.close(2999, "bad")));
        assertEquals("E_INVALID_ARGUMENT", errorCode(connection.close(5000, "bad")));
        assertEquals("E_INVALID_ARGUMENT", errorCode(connection.close(1000, repeat('r', 124))));
        assertEquals(WebSocketState.OPEN, connection.state());
    }

    @Test
    public void closeReleasesTheSlotWhenTheTransportThrows() throws Exception {
        FakeTransport transport = new FakeTransport();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        WebSocketConnection connection = get(sockets.connect(request(URL)));
        transport.await();
        transport.open();
        transport.handle.failClose = true;

        get(connection.close(1000, "done"));

        assertEquals(WebSocketState.CLOSED, connection.state());
        get(sockets.connect(request(URL)));
    }

    @Test
    public void closeAllClosesEveryConnection() throws Exception {
        FakeTransport transport = new FakeTransport();
        Recorder listener = new Recorder();
        PluginWebSocketImpl sockets = sockets(transport, permissions(Permissions.NETWORK));
        get(sockets.connect(request(URL, listener)));
        transport.await();
        transport.open();
        sockets.onAppBackgrounded();
        assertEquals(1000, transport.handle.closeCode);
        transport.closed(1000, "App moved to background");
        assertEquals(1, listener.closed.get());
    }

    private static WebSocketState socketsConnectionState(Recorder listener) {
        return listener.lastState;
    }

    private static PluginWebSocketImpl sockets(String... granted) {
        return sockets(new FakeTransport(), permissions(granted));
    }

    private static PluginWebSocketImpl sockets(FakeTransport transport, PluginPermissions permissions) {
        return new PluginWebSocketImpl(
                "test.ws", permissions, new PluginAuditLog(), transport, uri -> address());
    }

    private static WebSocketRequest request(String url) {
        return request(url, new Recorder());
    }

    private static WebSocketRequest request(String url, WebSocketListener listener) {
        return WebSocketRequest.builder().url(url).listener(listener).build();
    }

    private static WebSocketRequest request(String url, Map<String, String> headers) {
        return WebSocketRequest.builder()
                .url(url)
                .headers(headers)
                .listener(new Recorder())
                .build();
    }

    private static Map.Entry<String, String> entry(String name, String value) {
        return new java.util.AbstractMap.SimpleImmutableEntry<>(name, value);
    }

    private static String repeat(char value, int count) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < count; index++) {
            result.append(value);
        }
        return result.toString();
    }

    private static byte[] handshake() {
        return "HTTP/1.1 101 Switching Protocols\r\n\r\n".getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] readAll(WebSocketFrameLimiter limiter) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = limiter.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static InetAddress address() {
        try {
            return InetAddress.getByAddress(new byte[]{93, (byte) 184, (byte) 216, 34});
        } catch (UnknownHostException error) {
            throw new AssertionError(error);
        }
    }

    private static MutablePermissions permissions(String... granted) {
        return new MutablePermissions(new LinkedHashSet<>(Arrays.asList(granted)));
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

    private static final class Recorder implements WebSocketListener {

        private final List<String> texts = Collections.synchronizedList(new ArrayList<>());
        private final AtomicInteger closed = new AtomicInteger();
        private final AtomicInteger failures = new AtomicInteger();
        private volatile WebSocketState lastState = WebSocketState.CONNECTING;

        @Override
        public void onOpen(WebSocketConnection connection) {
            lastState = connection.state();
        }

        @Override
        public void onText(WebSocketConnection connection, String text) {
            texts.add(text);
        }

        @Override
        public void onClosed(WebSocketConnection connection, int code, String reason) {
            lastState = connection.state();
            closed.incrementAndGet();
        }

        @Override
        public void onFailure(WebSocketConnection connection, String code, String message) {
            lastState = connection.state();
            failures.incrementAndGet();
        }
    }

    private static final class FakeTransport implements PluginWebSocketImpl.Transport {

        private final Handle handle = new Handle();
        private volatile PluginWebSocketImpl.Callbacks callbacks;
        private volatile PluginWebSocketImpl.TransportRequest lastRequest;

        @Override
        public PluginWebSocketImpl.Handle connect(
                PluginWebSocketImpl.TransportRequest request,
                PluginWebSocketImpl.Callbacks callbacks
        ) {
            this.callbacks = callbacks;
            this.lastRequest = request;
            return handle;
        }

        void await() throws Exception {
            for (int attempt = 0; attempt < 400 && callbacks == null; attempt++) {
                Thread.sleep(5);
            }
            assertNotNull(callbacks);
        }

        void open() {
            callbacks.open();
        }

        void text(String text) {
            callbacks.text(text);
        }

        void tooLarge() {
            callbacks.tooLarge();
        }

        void closed(int code, String reason) {
            callbacks.closed(code, reason);
        }

        static final class Handle implements PluginWebSocketImpl.Handle {

            private final List<String> texts = Collections.synchronizedList(new ArrayList<>());
            private volatile int closeCode = -1;
            private volatile boolean failClose;
            private volatile CountDownLatch gate;
            private volatile CountDownLatch started;

            void block() {
                gate = new CountDownLatch(1);
                started = new CountDownLatch(1);
            }

            void release() {
                CountDownLatch current = gate;
                if (current != null) {
                    current.countDown();
                }
            }

            boolean awaitStarted() throws InterruptedException {
                CountDownLatch current = started;
                return current != null && current.await(2, TimeUnit.SECONDS);
            }

            @Override
            public void sendText(String text) throws Exception {
                CountDownLatch currentStarted = started;
                if (currentStarted != null) {
                    currentStarted.countDown();
                }
                CountDownLatch currentGate = gate;
                if (currentGate != null) {
                    currentGate.await(2, TimeUnit.SECONDS);
                }
                texts.add(text);
            }

            @Override
            public void sendBinary(byte[] data) {
            }

            @Override
            public void close(int code, String reason) {
                if (failClose) {
                    throw new IllegalStateException("close failed");
                }
                closeCode = code;
            }
        }
    }

    private static final class MutablePermissions implements PluginPermissions {

        private final Set<String> granted;

        MutablePermissions(Set<String> granted) {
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
