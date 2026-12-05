package dev.nextgram.plugin.host;

import com.neovisionaries.ws.client.WebSocket;
import com.neovisionaries.ws.client.WebSocketAdapter;
import com.neovisionaries.ws.client.WebSocketError;
import com.neovisionaries.ws.client.WebSocketException;
import com.neovisionaries.ws.client.WebSocketFactory;
import com.neovisionaries.ws.client.WebSocketFrame;

import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.WebSockets;
import dev.nextgram.plugin.v1.capabilities.WebSocketConnection;
import dev.nextgram.plugin.v1.capabilities.WebSocketListener;
import dev.nextgram.plugin.v1.capabilities.WebSocketRequest;
import dev.nextgram.plugin.v1.capabilities.WebSocketState;

public final class PluginWebSocketImpl implements WebSockets {

    interface Transport {

        Handle connect(TransportRequest request, Callbacks callbacks) throws Exception;
    }

    interface Handle {

        void sendText(String text) throws Exception;

        void sendBinary(byte[] data) throws Exception;

        void close(int code, String reason);
    }

    interface Callbacks {

        void open();

        void text(String text);

        void binary(byte[] data);

        void tooLarge();

        void closed(int code, String reason);

        void failed(String code, String message);
    }

    interface Resolver {

        InetAddress resolve(URI uri) throws PluginFormatException;
    }

    static final class TransportRequest {

        private final URI uri;
        private final Map<String, String> headers;
        private final List<String> protocols;
        private final InetAddress address;

        TransportRequest(
                URI uri,
                Map<String, String> headers,
                List<String> protocols,
                InetAddress address
        ) {
            this.uri = uri;
            this.headers = headers;
            this.protocols = protocols;
            this.address = address;
        }

        URI uri() {
            return uri;
        }

        Map<String, String> headers() {
            return headers;
        }

        List<String> protocols() {
            return protocols;
        }

        InetAddress address() {
            return address;
        }
    }

    private static final int CLOSE_NORMAL = 1000;
    private static final int CLOSE_MESSAGE_TOO_BIG = 1009;
    private static final int MAX_HEADERS = 20;
    private static final int MAX_HEADER_NAME_BYTES = 256;
    private static final int MAX_HEADER_VALUE_BYTES = 4096;
    private static final int MAX_PROTOCOL_BYTES = 128;
    private static final int MAX_CLOSE_REASON_BYTES = 123;

    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final Transport transport;
    private final Resolver resolver;
    private final ExecutorService executor;
    private final Set<ConnectionImpl> connections = ConcurrentHashMap.newKeySet();
    private final AtomicInteger sequence = new AtomicInteger();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginWebSocketImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(pluginId, permissions, audit, new NvWebSocketTransport(), HttpPolicy::resolvePublic);
    }

    PluginWebSocketImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            Transport transport
    ) {
        this(pluginId, permissions, audit, transport, HttpPolicy::resolvePublic);
    }

    PluginWebSocketImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            Transport transport,
            Resolver resolver
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.transport = transport;
        this.resolver = resolver;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-ws-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<WebSocketConnection> connect(WebSocketRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.NETWORK)) {
            audit("websocket.connect", "E_PERMISSION");
            return PluginWebSocketImpl.failed("E_PERMISSION", "Permission is required: network");
        }
        if (request == null) {
            return failed("E_INVALID_ARGUMENT", "WebSocket request is required");
        }
        URI uri;
        try {
            uri = HttpPolicy.validateWebSocketUrl(request.url());
            validateHeaders(request.headers());
            validateProtocols(request.protocols());
        } catch (PluginFormatException error) {
            audit("websocket.connect", error.code());
            return failed(error.code(), error.getMessage());
        }
        ConnectionImpl connection = new ConnectionImpl(uri, request);
        synchronized (connections) {
            if (connections.size() >= MAX_CONNECTIONS) {
                audit("websocket.connect", "E_LIMIT");
                return failed("E_LIMIT", "At most two WebSocket connections are allowed");
            }
            connections.add(connection);
        }
        audit("websocket.connect", "started");
        if (!connection.start()) {
            connection.completeFailed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        return connection.opened;
    }

    public void closeAll() {
        closeAll(CLOSE_NORMAL, "Plugin unloaded");
    }

    public void onAppBackgrounded() {
        closeAll(CLOSE_NORMAL, "App moved to background");
    }

    public void onPermissionRevoked(String permission) {
        if (Permissions.NETWORK.equals(permission)) {
            closeAll(CLOSE_NORMAL, "Network permission revoked");
        }
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        closeAll(CLOSE_NORMAL, "Plugin unloaded");
        executor.shutdownNow();
    }

    private void closeAll(int code, String reason) {
        for (ConnectionImpl connection : new ArrayList<>(connections)) {
            connection.closeNow(code, reason);
        }
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }

    private static void validateHeaders(Map<String, String> headers) throws PluginFormatException {
        if (headers.size() > MAX_HEADERS) {
            throw new PluginFormatException("E_INVALID_ARGUMENT", "Too many WebSocket headers");
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            String name = entry.getKey();
            String value = entry.getValue();
            if (!isToken(name) || utf8Length(name) > MAX_HEADER_NAME_BYTES) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid WebSocket header name");
            }
            if (value == null || containsControl(value)
                    || utf8Length(value) > MAX_HEADER_VALUE_BYTES) {
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Invalid WebSocket header value");
            }
        }
    }

    private static void validateProtocols(List<String> protocols) throws PluginFormatException {
        for (String protocol : protocols) {
            if (!isToken(protocol) || utf8Length(protocol) > MAX_PROTOCOL_BYTES) {
                throw new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Invalid WebSocket protocol");
            }
        }
    }

    private static boolean isToken(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int index = 0; index < value.length(); index++) {
            if (!isTokenChar(value.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isTokenChar(char symbol) {
        if (symbol >= 'a' && symbol <= 'z' || symbol >= 'A' && symbol <= 'Z'
                || symbol >= '0' && symbol <= '9') {
            return true;
        }
        return "!#$%&'*+-.^_`|~".indexOf(symbol) >= 0;
    }

    private static boolean containsControl(String value) {
        for (int index = 0; index < value.length(); index++) {
            char symbol = value.charAt(index);
            if (symbol < 0x20 || symbol == 0x7f) {
                return true;
            }
        }
        return false;
    }

    private static boolean isValidCloseCode(int code) {
        return code == CLOSE_NORMAL || code >= 3000 && code <= 4999;
    }

    private final class ConnectionImpl implements WebSocketConnection, Callbacks {

        private final String id;
        private final URI uri;
        private final WebSocketListener listener;
        private final Map<String, String> headers;
        private final List<String> protocols;
        private final Object lock = new Object();
        private final ArrayDeque<Message> queue = new ArrayDeque<>();
        private final CompletableFuture<WebSocketConnection> opened = new CompletableFuture<>();
        private final AtomicBoolean terminal = new AtomicBoolean();
        private final AtomicBoolean drainScheduled = new AtomicBoolean();
        private Handle handle;
        private WebSocketState state = WebSocketState.CONNECTING;
        private long queuedBytes;

        ConnectionImpl(URI uri, WebSocketRequest request) {
            this.id = pluginId + "-" + sequence.incrementAndGet();
            this.uri = uri;
            this.listener = request.listener();
            this.headers = request.headers();
            this.protocols = request.protocols();
        }

        boolean start() {
            try {
                executor.execute(() -> {
                    if (closed.get()) {
                        completeFailed("E_UNSUPPORTED", "Plugin is unloaded");
                        return;
                    }
                    InetAddress address;
                    try {
                        address = resolver.resolve(uri);
                    } catch (PluginFormatException error) {
                        completeFailed(error.code(), error.getMessage());
                        return;
                    } catch (RuntimeException error) {
                        completeFailed("E_NETWORK_POLICY", "Cannot resolve request host");
                        return;
                    }
                    if (closed.get()) {
                        completeFailed("E_UNSUPPORTED", "Plugin is unloaded");
                        return;
                    }
                    synchronized (lock) {
                        if (terminal.get() || state == WebSocketState.CLOSED
                                || state == WebSocketState.CLOSING
                                || state == WebSocketState.FAILED) {
                            return;
                        }
                    }
                    try {
                        Handle result = transport.connect(
                                new TransportRequest(uri, headers, protocols, address), this);
                        attach(result);
                    } catch (PluginFormatException error) {
                        completeFailed(error.code(), error.getMessage());
                    } catch (Exception error) {
                        completeFailed("E_NETWORK", "WebSocket connection failed");
                    }
                });
                return true;
            } catch (RejectedExecutionException error) {
                return false;
            }
        }

        private void attach(Handle value) {
            boolean close;
            synchronized (lock) {
                handle = value;
                close = state == WebSocketState.CLOSED || state == WebSocketState.CLOSING
                        || state == WebSocketState.FAILED;
            }
            if (close) {
                try {
                    value.close(CLOSE_NORMAL, "Closed");
                } catch (Exception ignored) {
                }
                completeClosed(CLOSE_NORMAL, "Closed");
            } else {
                opened.complete(this);
                scheduleDrain();
            }
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public WebSocketState state() {
            synchronized (lock) {
                return state;
            }
        }

        @Override
        public CompletableFuture<Void> sendText(String text) {
            String value = text != null ? text : "";
            int bytes = utf8Length(value);
            if (bytes > MAX_MESSAGE_BYTES) {
                return PluginWebSocketImpl.failed("E_INVALID_ARGUMENT", "WebSocket message exceeds 1 MB");
            }
            return enqueue(new Message(value, null, bytes));
        }

        @Override
        public CompletableFuture<Void> sendBinary(byte[] data) {
            byte[] value = data != null ? data.clone() : new byte[0];
            if (value.length > MAX_MESSAGE_BYTES) {
                return PluginWebSocketImpl.failed("E_INVALID_ARGUMENT", "WebSocket message exceeds 1 MB");
            }
            return enqueue(new Message(null, value, value.length));
        }

        @Override
        public CompletableFuture<Void> close(int code, String reason) {
            int effective = code == 0 ? CLOSE_NORMAL : code;
            String value = reason != null ? reason : "";
            if (!isValidCloseCode(effective)) {
                return PluginWebSocketImpl.failed("E_INVALID_ARGUMENT", "Invalid WebSocket close code");
            }
            if (utf8Length(value) > MAX_CLOSE_REASON_BYTES) {
                return PluginWebSocketImpl.failed("E_INVALID_ARGUMENT", "WebSocket close reason is too long");
            }
            closeNow(effective, value);
            return CompletableFuture.completedFuture(null);
        }

        void closeNow(int code, String reason) {
            Handle current;
            boolean direct;
            synchronized (lock) {
                if (terminal.get() || state == WebSocketState.CLOSED
                        || state == WebSocketState.FAILED) {
                    return;
                }
                state = WebSocketState.CLOSING;
                current = handle;
                direct = current == null;
                failQueue("WebSocket connection is closed");
            }
            if (direct) {
                completeClosed(code, reason);
                return;
            }
            try {
                current.close(code, reason);
            } catch (Exception error) {
                completeClosed(code, reason);
            }
        }

        private CompletableFuture<Void> enqueue(Message message) {
            if (!permissions.isGranted(Permissions.NETWORK)) {
                return PluginWebSocketImpl.failed("E_PERMISSION", "Permission is required: network");
            }
            CompletableFuture<Void> future = new CompletableFuture<>();
            Message queued = new Message(message.text, message.data, message.bytes, future);
            boolean overflow = false;
            synchronized (lock) {
                if (state != WebSocketState.CONNECTING && state != WebSocketState.OPEN) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_UNSUPPORTED", "WebSocket connection is not open"));
                    return future;
                }
                if (queue.size() >= MAX_QUEUED_MESSAGES
                        || queuedBytes + message.bytes > MAX_QUEUED_BYTES) {
                    overflow = true;
                } else {
                    queue.add(queued);
                    queuedBytes += message.bytes;
                }
            }
            if (overflow) {
                future.completeExceptionally(new PluginFormatException(
                        "E_RATE_LIMIT", "WebSocket send queue is full"));
                return future;
            }
            scheduleDrain(queued, future);
            return future;
        }

        private void scheduleDrain() {
            scheduleDrain(null, null);
        }

        private void scheduleDrain(Message queued, CompletableFuture<Void> future) {
            if (!drainScheduled.compareAndSet(false, true)) {
                return;
            }
            try {
                executor.execute(() -> {
                    drainScheduled.set(false);
                    drain();
                });
            } catch (RejectedExecutionException error) {
                drainScheduled.set(false);
                if (queued != null) {
                    synchronized (lock) {
                        if (queue.remove(queued)) {
                            queuedBytes -= queued.bytes;
                        }
                    }
                    future.completeExceptionally(new PluginFormatException(
                            "E_UNSUPPORTED", "Plugin is unloaded"));
                }
            }
        }

        private void drain() {
            while (true) {
                Message message;
                Handle current;
                synchronized (lock) {
                    if (state != WebSocketState.OPEN) {
                        return;
                    }
                    current = handle;
                    message = queue.poll();
                    if (message == null || current == null) {
                        return;
                    }
                    queuedBytes -= message.bytes;
                }
                write(current, message, message.future);
            }
        }

        private void write(Handle current, Message message, CompletableFuture<Void> future) {
            try {
                if (message.text != null) {
                    current.sendText(message.text);
                } else {
                    current.sendBinary(message.data);
                }
                if (future != null) {
                    future.complete(null);
                }
            } catch (Exception error) {
                if (future != null) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_NETWORK", "WebSocket message could not be sent"));
                }
            }
        }

        @Override
        public void open() {
            synchronized (lock) {
                if (state != WebSocketState.CONNECTING) {
                    return;
                }
                state = WebSocketState.OPEN;
            }
            safeOpen();
            scheduleDrain();
        }

        @Override
        public void text(String text) {
            String value = text != null ? text : "";
            if (utf8Length(value) > MAX_MESSAGE_BYTES) {
                tooLarge();
                return;
            }
            if (state() != WebSocketState.OPEN) {
                return;
            }
            safeText(value);
        }

        @Override
        public void binary(byte[] data) {
            byte[] value = data != null ? data : new byte[0];
            if (value.length > MAX_MESSAGE_BYTES) {
                tooLarge();
                return;
            }
            if (state() != WebSocketState.OPEN) {
                return;
            }
            safeBinary(value);
        }

        @Override
        public void tooLarge() {
            completeFailed("E_LIMIT", "WebSocket message exceeds 1 MB", CLOSE_MESSAGE_TOO_BIG);
        }

        @Override
        public void closed(int code, String reason) {
            completeClosed(code, reason);
        }

        @Override
        public void failed(String code, String message) {
            completeFailed(code, message);
        }

        private void completeClosed(int code, String reason) {
            if (!terminal.compareAndSet(false, true)) {
                return;
            }
            synchronized (lock) {
                state = WebSocketState.CLOSED;
                failQueue("WebSocket connection is closed");
            }
            connections.remove(this);
            if (!opened.isDone()) {
                opened.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "WebSocket connection was closed"));
            }
            audit("websocket.closed", String.valueOf(code));
            if (listener != null) {
                try {
                    listener.onClosed(this, code, reason != null ? reason : "");
                } catch (RuntimeException ignored) {
                }
            }
        }

        private void completeFailed(String code, String message) {
            completeFailed(code, message, CLOSE_NORMAL);
        }

        private void completeFailed(String code, String message, int closeCode) {
            if (!terminal.compareAndSet(false, true)) {
                return;
            }
            synchronized (lock) {
                state = WebSocketState.FAILED;
                failQueue(message);
            }
            connections.remove(this);
            if (!opened.isDone()) {
                opened.completeExceptionally(new PluginFormatException(code, message));
            }
            audit("websocket.failed", code);
            if (listener != null) {
                try {
                    listener.onFailure(this, code, message);
                } catch (RuntimeException ignored) {
                }
            }
            closeTransport(closeCode);
        }

        private void closeTransport(int code) {
            Handle current;
            synchronized (lock) {
                current = handle;
            }
            if (current != null) {
                try {
                    current.close(code, "Closed");
                } catch (Exception ignored) {
                }
            }
        }

        private void failQueue(String message) {
            Message queued;
            while ((queued = queue.poll()) != null) {
                if (queued.future != null) {
                    queued.future.completeExceptionally(
                            new PluginFormatException("E_UNSUPPORTED", message));
                }
            }
            queuedBytes = 0;
        }

        private void safeOpen() {
            if (listener == null) {
                return;
            }
            try {
                listener.onOpen(this);
            } catch (RuntimeException error) {
                audit("websocket.listener", "E_RUNTIME");
            }
        }

        private void safeText(String text) {
            try {
                listener.onText(this, text);
            } catch (RuntimeException error) {
                audit("websocket.listener", "E_RUNTIME");
            }
        }

        private void safeBinary(byte[] data) {
            try {
                listener.onBinary(this, data);
            } catch (RuntimeException error) {
                audit("websocket.listener", "E_RUNTIME");
            }
        }
    }

    private static int utf8Length(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    private static final class Message {

        private final String text;
        private final byte[] data;
        private final int bytes;
        private final CompletableFuture<Void> future;

        Message(String text, byte[] data, int bytes) {
            this(text, data, bytes, null);
        }

        Message(String text, byte[] data, int bytes, CompletableFuture<Void> future) {
            this.text = text;
            this.data = data;
            this.bytes = bytes;
            this.future = future;
        }
    }

    private static final class NvWebSocketTransport implements Transport {

        private static final int CONNECT_TIMEOUT_MS = 10_000;
        private static final int READ_TIMEOUT_MS = 60_000;
        private static final long PING_INTERVAL_MS = 30_000L;

        @Override
        public Handle connect(TransportRequest request, Callbacks callbacks) throws Exception {
            WebSocketFactory factory = new WebSocketFactory()
                    .setConnectionTimeout(CONNECT_TIMEOUT_MS)
                    .setSocketTimeout(READ_TIMEOUT_MS);
            if (request.address() != null) {
                factory.setSSLSocketFactory(new PinnedSslSocketFactory(request.address()));
            }
            WebSocket socket = factory.createSocket(request.uri());
            socket.setMaxPayloadSize(MAX_MESSAGE_BYTES);
            socket.setPingInterval(PING_INTERVAL_MS);
            for (Map.Entry<String, String> header : request.headers().entrySet()) {
                socket.addHeader(header.getKey(), header.getValue());
            }
            for (String protocol : request.protocols()) {
                socket.addProtocol(protocol);
            }
            socket.addListener(new WebSocketAdapter() {
                @Override
                public void onConnected(WebSocket webSocket, Map<String, List<String>> headers) {
                    callbacks.open();
                }

                @Override
                public void onTextMessage(WebSocket webSocket, String text) {
                    callbacks.text(text);
                }

                @Override
                public void onBinaryMessage(WebSocket webSocket, byte[] binary) {
                    callbacks.binary(binary);
                }

                @Override
                public void onDisconnected(
                        WebSocket webSocket,
                        WebSocketFrame serverCloseFrame,
                        WebSocketFrame clientCloseFrame,
                        boolean closedByServer
                ) {
                    WebSocketFrame frame = serverCloseFrame != null
                            ? serverCloseFrame
                            : clientCloseFrame;
                    int code = frame != null ? frame.getCloseCode() : CLOSE_NORMAL;
                    String reason = frame != null ? frame.getCloseReason() : "";
                    callbacks.closed(code, reason);
                }

                @Override
                public void onConnectError(WebSocket webSocket, WebSocketException exception) {
                    callbacks.failed("E_NETWORK", "WebSocket connection failed");
                }

                @Override
                public void onError(WebSocket webSocket, WebSocketException exception) {
                    handleError(exception, callbacks);
                }

                @Override
                public void onFrameError(
                        WebSocket webSocket,
                        WebSocketException exception,
                        WebSocketFrame frame
                ) {
                    handleError(exception, callbacks);
                }

                @Override
                public void onMessageError(
                        WebSocket webSocket,
                        WebSocketException exception,
                        List<WebSocketFrame> frames
                ) {
                    handleError(exception, callbacks);
                }

                @Override
                public void onTextMessageError(
                        WebSocket webSocket,
                        WebSocketException exception,
                        byte[] data
                ) {
                    handleError(exception, callbacks);
                }

                @Override
                public void onUnexpectedError(WebSocket webSocket, WebSocketException exception) {
                    handleError(exception, callbacks);
                }
            });
            socket.connectAsynchronously();
            return new Handle() {
                @Override
                public void sendText(String text) {
                    socket.sendText(text);
                }

                @Override
                public void sendBinary(byte[] data) {
                    socket.sendBinary(data);
                }

                @Override
                public void close(int code, String reason) {
                    socket.disconnect(code, reason);
                }
            };
        }

        private static void handleError(WebSocketException exception, Callbacks callbacks) {
            if (isPayloadError(exception)) {
                callbacks.tooLarge();
            } else {
                callbacks.failed("E_NETWORK", "WebSocket transport error");
            }
        }

        private static boolean isPayloadError(WebSocketException exception) {
            if (exception == null) {
                return false;
            }
            WebSocketError error = exception.getError();
            if (error == WebSocketError.TOO_LONG_PAYLOAD
                    || error == WebSocketError.INSUFFICIENT_MEMORY_FOR_PAYLOAD) {
                return true;
            }
            for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof WebSocketPayloadTooLargeException) {
                    return true;
                }
            }
            return false;
        }
    }
}
