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

public final class HttpResponse {

    private final int status;
    private final Map<String, List<String>> headers;
    private final byte[] body;
    private final String contentType;

    public HttpResponse(int status, Map<String, List<String>> headers, byte[] body, String contentType) {
        this.status = status;
        this.headers = immutableCopy(headers);
        this.body = body != null ? body.clone() : new byte[0];
        this.contentType = contentType != null ? contentType : "";
    }

    public int status() {
        return status;
    }

    public Map<String, List<String>> headers() {
        return headers;
    }

    public byte[] body() {
        return body.clone();
    }

    public String contentType() {
        return contentType;
    }

    private static Map<String, List<String>> immutableCopy(Map<String, List<String>> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : source.entrySet()) {
            List<String> values = entry.getValue() != null
                    ? Collections.unmodifiableList(new ArrayList<>(entry.getValue()))
                    : Collections.emptyList();
            copy.put(entry.getKey(), values);
        }
        return Collections.unmodifiableMap(copy);
    }
}
