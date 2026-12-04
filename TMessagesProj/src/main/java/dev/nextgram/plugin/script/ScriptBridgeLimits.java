package dev.nextgram.plugin.script;

import java.nio.charset.StandardCharsets;

final class ScriptBridgeLimits {

    static final int MAX_REQUEST_BYTES = 1024 * 1024;
    static final int MAX_RESPONSE_BYTES = 4 * 1024 * 1024;

    private ScriptBridgeLimits() {
    }

    static boolean requestTooLarge(String payload) {
        return utf8Length(payload) > MAX_REQUEST_BYTES;
    }

    static boolean responseTooLarge(String response) {
        return utf8Length(response) > MAX_RESPONSE_BYTES;
    }

    static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }
}
