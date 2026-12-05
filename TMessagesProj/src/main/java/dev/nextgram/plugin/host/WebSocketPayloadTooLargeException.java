package dev.nextgram.plugin.host;

import java.io.IOException;

final class WebSocketPayloadTooLargeException extends IOException {

    WebSocketPayloadTooLargeException() {
        super("WebSocket payload exceeds the size limit");
    }
}
