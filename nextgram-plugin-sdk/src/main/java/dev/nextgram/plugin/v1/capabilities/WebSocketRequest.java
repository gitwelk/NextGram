/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WebSocketRequest {

    private static final int MAX_HEADERS = 20;
    private static final int MAX_HEADER_LENGTH = 4096;
    private static final int MAX_PROTOCOLS = 8;
    private static final int MAX_PROTOCOL_LENGTH = 128;

    private final String url;
    private final WebSocketListener listener;
    private final Map<String, String> headers;
    private final List<String> protocols;

    private WebSocketRequest(Builder builder) {
        this.url = builder.url != null ? builder.url : "";
        this.listener = builder.listener;
        this.headers = immutableHeaders(builder.headers);
        this.protocols = immutableProtocols(builder.protocols);
    }

    public static Builder builder() {
        return new Builder();
    }

    public String url() {
        return url;
    }

    public WebSocketListener listener() {
        return listener;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public List<String> protocols() {
        return protocols;
    }

    private static Map<String, String> immutableHeaders(Map<String, String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            if (result.size() >= MAX_HEADERS) {
                break;
            }
            String name = entry.getKey();
            String value = entry.getValue();
            if (name == null || name.isEmpty() || value == null
                    || name.length() > MAX_HEADER_LENGTH || value.length() > MAX_HEADER_LENGTH) {
                continue;
            }
            result.put(name, value);
        }
        return Collections.unmodifiableMap(result);
    }

    private static List<String> immutableProtocols(List<String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (String protocol : source) {
            if (protocol == null || protocol.isEmpty() || protocol.length() > MAX_PROTOCOL_LENGTH) {
                continue;
            }
            result.add(protocol);
            if (result.size() >= MAX_PROTOCOLS) {
                break;
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static final class Builder {

        private String url;
        private WebSocketListener listener;
        private Map<String, String> headers;
        private List<String> protocols;

        private Builder() {
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder listener(WebSocketListener listener) {
            this.listener = listener;
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            this.headers = headers;
            return this;
        }

        public Builder protocols(List<String> protocols) {
            this.protocols = protocols;
            return this;
        }

        public WebSocketRequest build() {
            return new WebSocketRequest(this);
        }
    }
}
